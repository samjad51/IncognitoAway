using System;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Services;

public class SilentPhonesService
{
    /// <summary>Checks run every 15 minutes, so a longer gap means that something was down.</summary>
    private static readonly TimeSpan LongestNormalGap = TimeSpan.FromHours(1);
    private static readonly TimeSpan ForgetAfter = TimeSpan.FromDays(30);
    private static readonly TimeSpan LongestRateLimitWindow = TimeSpan.FromDays(1);

    private readonly IPhonesRepository _phonesRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly ISilenceChecksRepository _silenceChecksRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;
    private readonly ILogger<SilentPhonesService> _logger;

    public SilentPhonesService(
        IPhonesRepository phonesRepository,
        IRateLimitsRepository rateLimitsRepository,
        ISilenceChecksRepository silenceChecksRepository,
        IMailProxy mailProxy,
        IOptions<PartnerAlertsOptions> options,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider,
        ILogger<SilentPhonesService> logger)
    {
        _phonesRepository = phonesRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _silenceChecksRepository = silenceChecksRepository;
        _mailProxy = mailProxy;
        _options = options;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
        _logger = logger;
    }

    /// <summary>
    /// Emails the partners of phones that have gone quiet, and forgets phones that have been quiet for a month. After a gap
    /// in the checks, phones get the full time to check in again, so our own downtime isn't reported as theirs.
    /// </summary>
    public async Task Check()
    {
        var now = _timeProvider.GetUtcNow();
        var runningSince = await RecordRun(now);
        var silence = TimeSpan.FromMinutes(_options.Value.SilenceMinutes);

        await _rateLimitsRepository.DeleteOlderThan(now - LongestRateLimitWindow);

        if (now - runningSince < silence)
        {
            return;
        }

        var tokenHashes = await _phonesRepository.GetSilentTokenHashes(now - silence, now - ForgetAfter);

        foreach (var tokenHash in tokenHashes)
        {
            try
            {
                await _phonesRepository.WithLock(tokenHash, () => CheckPhone(tokenHash, silence));
            }
            catch (Exception exception)
            {
                // Tried again at the next check. One bad address mustn't stop the others.
                _logger.LogError(exception, "Couldn't report a silent phone");
            }
        }
    }

    private async Task<DateTimeOffset> RecordRun(DateTimeOffset now)
    {
        var last = await _silenceChecksRepository.Get();
        var runningSince = last == null || now - last.LastRunAt > LongestNormalGap ? now : last.RunningSince;
        await _silenceChecksRepository.Save(new SilenceCheck { LastRunAt = now, RunningSince = runningSince });
        return runningSince;
    }

    private async Task<bool> CheckPhone(string tokenHash, TimeSpan silence)
    {
        var phone = await _phonesRepository.GetByTokenHash(tokenHash);

        if (phone == null)
        {
            return false;
        }

        var silentFor = _timeProvider.GetUtcNow() - phone.LastSeenAt;

        if (silentFor >= silence && phone is { Status: Phone.PartnerStatus.Confirmed, SilenceReported: false })
        {
            var hours = Math.Max(1, (int)silentFor.TotalHours);
            await _mailProxy.SendEmail(PartnerAlertEmails.Silence(phone.ToRecipient(_webClientOptions.Value.BaseUrl), hours));
            phone.SilenceReported = true;
            await _phonesRepository.Update(phone);
            return true;
        }

        if (silentFor >= ForgetAfter)
        {
            await _phonesRepository.Delete(phone);
        }

        return false;
    }
}
