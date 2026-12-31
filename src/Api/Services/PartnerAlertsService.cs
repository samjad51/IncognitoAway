using System;
using System.Linq;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Dtos.PartnerAlerts;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

public partial class PartnerAlertsService
{
    private const int ConfirmationsPerAddressPerDay = 3;
    private const int NewPartnersPerIpPerHour = 30;
    private const int MaxUtcOffsetMinutes = 14 * 60;
    private static readonly TimeSpan OldestEvent = TimeSpan.FromDays(30);

    private readonly IDevicesRepository _devicesRepository;
    private readonly IDeviceEventsRepository _deviceEventsRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;

    public PartnerAlertsService(
        IDevicesRepository devicesRepository,
        IDeviceEventsRepository deviceEventsRepository,
        IRateLimitsRepository rateLimitsRepository,
        IMailProxy mailProxy,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider)
    {
        _devicesRepository = devicesRepository;
        _deviceEventsRepository = deviceEventsRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _mailProxy = mailProxy;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
    }

    /// <summary>Must match PartnerAlerts.normaliseName in the app. No full stops or slashes, so a name can't be a link.</summary>
    [GeneratedRegex(@"^[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}\z")]
    private static partial Regex NamePattern();

    /// <summary>
    /// A device checking in. If this throws, the device keeps its events and tries again, so each step is saved as soon as
    /// its email is sent.
    /// </summary>
    public async Task<SyncDeviceResponse> Sync(string deviceId, SyncDeviceRequest request, string ipAddress)
    {
        var isRemoved = request.PartnerEmail.Length == 0;
        var partnerEmail = isRemoved ? null : request.PartnerEmail.NormaliseEmail();
        var name = request.Name?.Trim() ?? "";

        if (!isRemoved && !NamePattern().IsMatch(name))
        {
            throw new BadRequestException();
        }

        var status = await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);
            device.LastSeenAt = _timeProvider.GetUtcNow();
            device.SilenceReported = false;
            await _devicesRepository.Update(device);

            // Before any change of partner, so the one on record hears what happened.
            await ReportEvents(device, request);

            if (partnerEmail == null)
            {
                await RemovePartner(device);
                return PartnerAlertStatus.None;
            }

            device = await SavePartner(device, partnerEmail, name, ipAddress);
            await AskToConfirm(device);
            return ToDto(device.Status);
        });

        return new SyncDeviceResponse { Status = status };
    }

    /// <summary>Emails the partner the invitation again. Does nothing if they've already answered.</summary>
    public async Task<SyncDeviceResponse> ResendInvitation(string deviceId)
    {
        var status = await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);

            if (device.Status == Device.PartnerStatus.Pending && !await TrySendInvitation(device))
            {
                throw new TooManyRequestsException();
            }

            return ToDto(device.Status);
        });

        return new SyncDeviceResponse { Status = status };
    }

    public async Task<PartnerInvitationResponse> GetInvitation(string linkToken)
    {
        var device = await _devicesRepository.GetByLinkToken(linkToken);

        if (device == null)
        {
            throw new NotFoundException();
        }

        return ToInvitation(device);
    }

    public async Task<PartnerInvitationResponse> Respond(string linkToken, PartnerAnswer answer)
    {
        var found = await _devicesRepository.GetByLinkToken(linkToken);

        if (found == null)
        {
            throw new NotFoundException();
        }

        return await _devicesRepository.WithLock(found.Id!, async () =>
        {
            var device = await _devicesRepository.GetById(found.Id!);

            // The partner may have been changed in the meantime.
            if (device?.LinkToken != linkToken)
            {
                throw new NotFoundException();
            }

            device.Status = answer == PartnerAnswer.Confirmed ? Device.PartnerStatus.Confirmed : Device.PartnerStatus.Stopped;
            device = await _devicesRepository.Update(device);
            return ToInvitation(device);
        });
    }

    /// <exception cref="UnauthorizedException">The device was deleted, so it has to register again.</exception>
    private async Task<Device> GetDevice(string deviceId)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            throw new UnauthorizedException();
        }

        return device;
    }

    private async Task ReportEvents(Device device, SyncDeviceRequest request)
    {
        if (device.Status != Device.PartnerStatus.Confirmed)
        {
            return;
        }

        var now = _timeProvider.GetUtcNow();
        var received = PartnerEvent.Parse(request.Events, now - OldestEvent, now).DistinctBy(x => x.Id).ToList();

        if (received.Count == 0)
        {
            return;
        }

        var existingIds = await _deviceEventsRepository.GetExistingIds(device.Id!, received.Select(x => x.Id).ToList());
        var events = received.ExceptBy(existingIds, x => x.Id).ToList();

        if (events.Count == 0)
        {
            return;
        }

        var offset = Math.Abs((long)request.UtcOffsetMinutes) <= MaxUtcOffsetMinutes ? request.UtcOffsetMinutes : 0;
        await _mailProxy.SendEmail(PartnerAlertEmails.Events(GetRecipient(device), events, TimeSpan.FromMinutes(offset)));

        await _deviceEventsRepository.Create(events
            .Select(x => new DeviceEvent
            {
                DeviceId = device.Id!,
                Id = x.Id,
                Type = x.Type,
                Detail = x.Detail,
                OccurredAt = x.At
            })
            .ToList());
    }

    private async Task RemovePartner(Device device)
    {
        if (device.Status == Device.PartnerStatus.None)
        {
            return;
        }

        await SayGoodbye(device);
        await _deviceEventsRepository.DeleteByDevice(device.Id!);
        device.LinkToken = null;
        device.PartnerEmail = null;
        device.PartnerUserId = null;
        device.Name = null;
        device.Status = Device.PartnerStatus.None;
        device.ConfirmationSent = false;
        await _devicesRepository.Update(device);
    }

    private async Task<Device> SavePartner(Device device, string partnerEmail, string name, string ipAddress)
    {
        if (device.PartnerEmail == partnerEmail)
        {
            device.Name = name;
            return await _devicesRepository.Update(device);
        }

        if (!await _rateLimitsRepository.TryUse($"new-partner-ip:{ipAddress}", NewPartnersPerIpPerHour, TimeSpan.FromHours(1)))
        {
            throw new TooManyRequestsException();
        }

        await SayGoodbye(device);

        // The new partner mustn't see what the old one was told.
        await _deviceEventsRepository.DeleteByDevice(device.Id!);
        device.LinkToken = CreateLinkToken();
        device.PartnerEmail = partnerEmail;
        device.PartnerUserId = null;
        device.Name = name;
        device.Status = Device.PartnerStatus.Pending;
        device.ConfirmationSent = false;
        return await _devicesRepository.Update(device);
    }

    /// <summary>Only for partners who accepted, because the others were never getting alerts.</summary>
    private async Task SayGoodbye(Device device)
    {
        if (device.Status == Device.PartnerStatus.Confirmed)
        {
            await _mailProxy.SendEmail(PartnerAlertEmails.Removed(device.PartnerEmail!, device.Name!));
        }
    }

    /// <summary>If the address has had too many of these today, a later check-in tries again.</summary>
    private async Task AskToConfirm(Device device)
    {
        if (device.Status != Device.PartnerStatus.Pending || device.ConfirmationSent)
        {
            return;
        }

        await TrySendInvitation(device);
    }

    /// <returns>False if the address has had too many of these today.</returns>
    private async Task<bool> TrySendInvitation(Device device)
    {
        if (!await _rateLimitsRepository.TryUse($"confirmation:{device.PartnerEmail}", ConfirmationsPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            return false;
        }

        await _mailProxy.SendEmail(PartnerAlertEmails.Confirmation(GetRecipient(device)));
        device.ConfirmationSent = true;
        await _devicesRepository.Update(device);
        return true;
    }

    private PartnerRecipient GetRecipient(Device device)
    {
        return device.ToRecipient(_webClientOptions.Value.BaseUrl);
    }

    private static string CreateLinkToken()
    {
        return Base64UrlEncoder.Encode(RandomNumberGenerator.GetBytes(32));
    }

    private static PartnerInvitationResponse ToInvitation(Device device)
    {
        return new PartnerInvitationResponse { Name = device.Name!, Status = ToDto(device.Status) };
    }

    private static PartnerAlertStatus ToDto(Device.PartnerStatus status)
    {
        return status switch
        {
            Device.PartnerStatus.None => PartnerAlertStatus.None,
            Device.PartnerStatus.Pending => PartnerAlertStatus.Pending,
            Device.PartnerStatus.Confirmed => PartnerAlertStatus.Confirmed,
            Device.PartnerStatus.Stopped => PartnerAlertStatus.Stopped,
            _ => throw new ArgumentOutOfRangeException(nameof(status), status, null)
        };
    }
}
