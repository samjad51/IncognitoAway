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
    private const int RememberedEvents = 200;
    private const int MaxUtcOffsetMinutes = 14 * 60;
    private static readonly TimeSpan OldestEvent = TimeSpan.FromDays(30);

    private readonly IPhonesRepository _phonesRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;

    public PartnerAlertsService(
        IPhonesRepository phonesRepository,
        IRateLimitsRepository rateLimitsRepository,
        IMailProxy mailProxy,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider)
    {
        _phonesRepository = phonesRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _mailProxy = mailProxy;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
    }

    /// <summary>Must match PartnerAlerts.normaliseName in the app. No full stops or slashes, so a name can't be a link.</summary>
    [GeneratedRegex(@"^[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}\z")]
    private static partial Regex NamePattern();

    /// <summary>
    /// A phone checking in. If this throws, the phone keeps its events and tries again, so each step is saved as soon as
    /// its email is sent.
    /// </summary>
    public async Task<SyncPhoneResponse> Sync(string token, SyncPhoneRequest request, string ipAddress)
    {
        var isRemoved = request.PartnerEmail.Length == 0;
        var partnerEmail = isRemoved ? null : request.PartnerEmail.NormaliseEmail();
        var name = request.Name?.Trim() ?? "";

        if (!isRemoved && (partnerEmail == null || !NamePattern().IsMatch(name)))
        {
            throw new BadRequestException();
        }

        var tokenHash = token.Sha256();
        var status = await _phonesRepository.WithLock(tokenHash, async () =>
        {
            var phone = await _phonesRepository.GetByTokenHash(tokenHash);

            if (phone != null)
            {
                phone.LastSeenAt = _timeProvider.GetUtcNow();
                phone.SilenceReported = false;
                await _phonesRepository.Update(phone);

                // Before any change of partner, so the one on record hears what happened.
                await ReportEvents(phone, request);
            }

            if (partnerEmail == null)
            {
                await RemovePartner(phone);
                return PartnerAlertStatus.None;
            }

            phone = await SavePartner(phone, tokenHash, partnerEmail, name, ipAddress);
            await AskToConfirm(phone);
            return ToDto(phone.Status);
        });

        return new SyncPhoneResponse { Status = status };
    }

    public async Task<PartnerInvitationResponse> GetInvitation(string linkToken)
    {
        var phone = await _phonesRepository.GetByLinkToken(linkToken);

        if (phone == null)
        {
            throw new NotFoundException();
        }

        return ToInvitation(phone);
    }

    public async Task<PartnerInvitationResponse> Respond(string linkToken, PartnerAnswer answer)
    {
        var found = await _phonesRepository.GetByLinkToken(linkToken);

        if (found == null)
        {
            throw new NotFoundException();
        }

        return await _phonesRepository.WithLock(found.TokenHash, async () =>
        {
            var phone = await _phonesRepository.GetByTokenHash(found.TokenHash);

            // The partner may have been changed in the meantime.
            if (phone?.LinkToken != linkToken)
            {
                throw new NotFoundException();
            }

            phone.Status = answer == PartnerAnswer.Confirmed ? Phone.PartnerStatus.Confirmed : Phone.PartnerStatus.Stopped;
            phone = await _phonesRepository.Update(phone);
            return ToInvitation(phone);
        });
    }

    private async Task ReportEvents(Phone phone, SyncPhoneRequest request)
    {
        if (phone.Status != Phone.PartnerStatus.Confirmed)
        {
            return;
        }

        var now = _timeProvider.GetUtcNow();
        var events = PartnerEvent.Parse(request.Events, now - OldestEvent, now)
            .DistinctBy(x => x.Id)
            .ExceptBy(phone.SentEventIds, x => x.Id)
            .ToList();

        if (events.Count == 0)
        {
            return;
        }

        var offset = Math.Abs((long)request.UtcOffsetMinutes) <= MaxUtcOffsetMinutes ? request.UtcOffsetMinutes : 0;
        await _mailProxy.SendEmail(PartnerAlertEmails.Events(GetRecipient(phone), events, TimeSpan.FromMinutes(offset)));

        phone.SentEventIds = phone.SentEventIds.Concat(events.Select(x => x.Id)).TakeLast(RememberedEvents).ToList();
        await _phonesRepository.Update(phone);
    }

    private async Task RemovePartner(Phone? phone)
    {
        if (phone == null)
        {
            return;
        }

        await SayGoodbye(phone);
        await _phonesRepository.Delete(phone);
    }

    private async Task<Phone> SavePartner(Phone? phone, string tokenHash, string partnerEmail, string name, string ipAddress)
    {
        if (phone != null && phone.PartnerEmail == partnerEmail)
        {
            phone.Name = name;
            return await _phonesRepository.Update(phone);
        }

        if (!await _rateLimitsRepository.TryUse($"new-partner-ip:{ipAddress}", NewPartnersPerIpPerHour, TimeSpan.FromHours(1)))
        {
            throw new TooManyRequestsException();
        }

        if (phone == null)
        {
            return await _phonesRepository.Create(new Phone
            {
                TokenHash = tokenHash,
                LinkToken = CreateLinkToken(),
                PartnerEmail = partnerEmail,
                Name = name,
                LastSeenAt = _timeProvider.GetUtcNow()
            });
        }

        await SayGoodbye(phone);
        phone.LinkToken = CreateLinkToken();
        phone.PartnerEmail = partnerEmail;
        phone.Name = name;
        phone.Status = Phone.PartnerStatus.Pending;
        phone.ConfirmationSent = false;
        return await _phonesRepository.Update(phone);
    }

    /// <summary>Only for partners who accepted, because the others were never getting alerts.</summary>
    private async Task SayGoodbye(Phone phone)
    {
        if (phone.Status == Phone.PartnerStatus.Confirmed)
        {
            await _mailProxy.SendEmail(PartnerAlertEmails.Removed(phone.PartnerEmail, phone.Name));
        }
    }

    /// <summary>If the address has had too many of these today, a later check-in tries again.</summary>
    private async Task AskToConfirm(Phone phone)
    {
        if (phone.Status != Phone.PartnerStatus.Pending || phone.ConfirmationSent)
        {
            return;
        }

        if (!await _rateLimitsRepository.TryUse($"confirmation:{phone.PartnerEmail}", ConfirmationsPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            return;
        }

        await _mailProxy.SendEmail(PartnerAlertEmails.Confirmation(GetRecipient(phone)));
        phone.ConfirmationSent = true;
        await _phonesRepository.Update(phone);
    }

    private PartnerRecipient GetRecipient(Phone phone)
    {
        return phone.ToRecipient(_webClientOptions.Value.BaseUrl);
    }

    private static string CreateLinkToken()
    {
        return Base64UrlEncoder.Encode(RandomNumberGenerator.GetBytes(32));
    }

    private static PartnerInvitationResponse ToInvitation(Phone phone)
    {
        return new PartnerInvitationResponse { Name = phone.Name, Status = ToDto(phone.Status) };
    }

    private static PartnerAlertStatus ToDto(Phone.PartnerStatus status)
    {
        return status switch
        {
            Phone.PartnerStatus.Pending => PartnerAlertStatus.Pending,
            Phone.PartnerStatus.Confirmed => PartnerAlertStatus.Confirmed,
            Phone.PartnerStatus.Stopped => PartnerAlertStatus.Stopped,
            _ => throw new ArgumentOutOfRangeException(nameof(status), status, null)
        };
    }
}
