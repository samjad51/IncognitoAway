using System;
using System.Collections.Generic;
using System.Linq;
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

namespace KeepItBlocked.Api.Services;

public class PartnerAlertsService
{
    private const int ConfirmationsPerAddressPerDay = 3;

    /// <summary>Keeps a difference between two servers' clocks from making events look too recent when their message arrives.</summary>
    private static readonly TimeSpan QueueMargin = TimeSpan.FromSeconds(5);

    private readonly IDevicesRepository _devicesRepository;
    private readonly IPartnersRepository _partnersRepository;
    private readonly IDeviceEventsRepository _deviceEventsRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly AccessTokensService _accessTokensService;
    private readonly IMailProxy _mailProxy;
    private readonly IPartnerEventsQueueProxy _partnerEventsQueueProxy;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;

    public PartnerAlertsService(
        IDevicesRepository devicesRepository,
        IPartnersRepository partnersRepository,
        IDeviceEventsRepository deviceEventsRepository,
        IRateLimitsRepository rateLimitsRepository,
        AccessTokensService accessTokensService,
        IMailProxy mailProxy,
        IPartnerEventsQueueProxy partnerEventsQueueProxy,
        IOptions<PartnerAlertsOptions> options,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider)
    {
        _devicesRepository = devicesRepository;
        _partnersRepository = partnersRepository;
        _deviceEventsRepository = deviceEventsRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _accessTokensService = accessTokensService;
        _mailProxy = mailProxy;
        _partnerEventsQueueProxy = partnerEventsQueueProxy;
        _options = options;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
    }

    private TimeSpan GroupEventsFor => TimeSpan.FromMinutes(_options.Value.GroupEventsMinutes);

    public async Task QueueEvents(Device device)
    {
        var events = await GetUnsentEvents(device);

        if (events.Count > 0)
        {
            await _partnerEventsQueueProxy.Queue(device.Id!, GroupEventsFor + QueueMargin);
        }
    }

    /// <summary>Emails all of the device's unsent events together, if the oldest has waited long enough.</summary>
    public async Task NotifyDueEvents(string deviceId)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await _devicesRepository.GetById(deviceId);

            if (device == null)
            {
                return false;
            }

            var events = await GetUnsentEvents(device);

            if (events.Count == 0 || events.Min(x => x.CreatedAt) > _timeProvider.GetUtcNow() - GroupEventsFor)
            {
                return false;
            }

            await SendEvents(device, events);
            return true;
        });
    }

    /// <summary>Also emails any events that are still waiting, because they're deleted with the partner.</summary>
    public async Task NotifyRemoved(Device device)
    {
        if (device.Partner?.Status != Partner.PartnerStatus.Confirmed)
        {
            return;
        }

        var events = await GetUnsentEvents(device);

        if (events.Count > 0)
        {
            await SendEvents(device, events);
        }

        await _mailProxy.SendEmail(PartnerAlertEmails.Removed(device.Partner.Email, device.Name!));
    }

    public async Task NotifyInvitation(Device device)
    {
        if (device.Partner is { Status: Partner.PartnerStatus.Pending, InvitationLastSentAt: null })
        {
            await SendInvitation(device, device.Partner);
        }
    }

    public async Task<ResendPartnerInvitationResponse> ResendPartnerInvitation(string deviceId)
    {
        var status = await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);

            if (device.Partner is { Status: Partner.PartnerStatus.Pending })
            {
                await SendInvitation(device, device.Partner);
            }

            return device.GetPartnerStatus();
        });

        return new ResendPartnerInvitationResponse { Status = status };
    }

    public async Task<PartnerInvitationResponse> GetInvitation(string partnerId)
    {
        var partner = await _partnersRepository.GetById(partnerId);

        if (partner == null)
        {
            throw new NotFoundException();
        }

        return ToInvitation(partner.Device!);
    }

    public async Task<PartnerInvitationResponse> Respond(string partnerId, PartnerAnswer answer)
    {
        var found = await _partnersRepository.GetById(partnerId);

        if (found == null)
        {
            throw new NotFoundException();
        }

        return await _devicesRepository.WithLock(found.DeviceId, async () =>
        {
            var device = await _devicesRepository.GetById(found.DeviceId);

            // The partner may have been changed in the meantime.
            if (device?.Partner?.Id != partnerId)
            {
                throw new NotFoundException();
            }

            if (answer == PartnerAnswer.Confirmed && device.Partner.Status != Partner.PartnerStatus.Confirmed)
            {
                device.Partner.ConfirmedAt = _timeProvider.GetUtcNow();
            }

            device.Partner.Status = answer == PartnerAnswer.Confirmed ? Partner.PartnerStatus.Confirmed : Partner.PartnerStatus.Stopped;
            await _partnersRepository.Update(device.Partner);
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

    /// <exception cref="TooManyRequestsException">The address has had too many of these today.</exception>
    private async Task SendInvitation(Device device, Partner partner)
    {
        if (!await _rateLimitsRepository.TryUse($"confirmation:{partner.Email}", ConfirmationsPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            throw new TooManyRequestsException();
        }

        await _mailProxy.SendEmail(PartnerAlertEmails.Confirmation(GetRecipient(device)));
        partner.InvitationLastSentAt = _timeProvider.GetUtcNow();
        await _partnersRepository.Update(partner);
    }

    /// <returns>Nothing if the partner hasn't accepted.</returns>
    private async Task<IReadOnlyList<DeviceEvent>> GetUnsentEvents(Device device)
    {
        if (device.Partner is not { Status: Partner.PartnerStatus.Confirmed, ConfirmedAt: { } confirmedAt })
        {
            return [];
        }

        var unsent = await _deviceEventsRepository.GetUnsent(device.Id!, confirmedAt);
        return [.. unsent.Where(x => x.ToPartnerNotification() != null)];
    }

    private async Task SendEvents(Device device, IReadOnlyCollection<DeviceEvent> events)
    {
        var notifications = events.Select(x => x.ToPartnerNotification()!);
        await _mailProxy.SendEmail(PartnerAlertEmails.Events(GetRecipient(device), notifications));
        await _deviceEventsRepository.MarkAsSent(events);
    }

    private PartnerRecipient GetRecipient(Device device)
    {
        return device.ToRecipient(_webClientOptions.Value.BaseUrl, _accessTokensService.CreatePartnerLinkToken(device.Partner!.Id!));
    }

    private static PartnerInvitationResponse ToInvitation(Device device)
    {
        return new PartnerInvitationResponse { Name = device.Name!, Status = device.GetPartnerStatus() };
    }
}
