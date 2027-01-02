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

public class UninstalledDevicesService
{
    /// <summary>Checks run every 6 hours, so a longer gap means that something was down.</summary>
    private static readonly TimeSpan LongestNormalGap = TimeSpan.FromHours(7);
    private static readonly TimeSpan ForgetAfter = TimeSpan.FromDays(30);
    private static readonly TimeSpan KeepEventsFor = TimeSpan.FromDays(90);
    private static readonly TimeSpan KeepActivityFor = TimeSpan.FromDays(30);
    private static readonly TimeSpan LongestRateLimitWindow = TimeSpan.FromDays(1);

    private readonly IDevicesRepository _devicesRepository;
    private readonly IDeviceEventsRepository _deviceEventsRepository;
    private readonly IActivityEntriesRepository _activityEntriesRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly ISilenceChecksRepository _silenceChecksRepository;
    private readonly PartnerAlertsService _partnerAlertsService;
    private readonly AccessTokensService _accessTokensService;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;
    private readonly ILogger<UninstalledDevicesService> _logger;

    public UninstalledDevicesService(
        IDevicesRepository devicesRepository,
        IDeviceEventsRepository deviceEventsRepository,
        IActivityEntriesRepository activityEntriesRepository,
        IRateLimitsRepository rateLimitsRepository,
        ISilenceChecksRepository silenceChecksRepository,
        PartnerAlertsService partnerAlertsService,
        AccessTokensService accessTokensService,
        IMailProxy mailProxy,
        IOptions<PartnerAlertsOptions> options,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider,
        ILogger<UninstalledDevicesService> logger)
    {
        _devicesRepository = devicesRepository;
        _deviceEventsRepository = deviceEventsRepository;
        _activityEntriesRepository = activityEntriesRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _silenceChecksRepository = silenceChecksRepository;
        _partnerAlertsService = partnerAlertsService;
        _accessTokensService = accessTokensService;
        _mailProxy = mailProxy;
        _options = options;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
        _logger = logger;
    }

    /// <summary>
    /// Emails partners about events they weren't told about and devices that have gone quiet, and deletes data that's too
    /// old to keep. After a gap in the checks, devices get the full time to check in again.
    /// </summary>
    public async Task Check()
    {
        var now = _timeProvider.GetUtcNow();
        var runningSince = await RecordRun(now);
        var silence = TimeSpan.FromMinutes(_options.Value.SilenceMinutes);

        await _rateLimitsRepository.DeleteOlderThan(now - LongestRateLimitWindow);
        await _deviceEventsRepository.DeleteOlderThan(now - KeepEventsFor);
        await _activityEntriesRepository.DeleteOlderThan(now - KeepActivityFor);

        await SendUnsentEvents();

        if (now - runningSince < silence)
        {
            return;
        }

        var deviceIds = await _devicesRepository.GetSilentIds(now - silence, now - ForgetAfter);

        foreach (var deviceId in deviceIds)
        {
            try
            {
                await _devicesRepository.WithLock(deviceId, () => CheckDevice(deviceId, silence));
            }
            catch (Exception exception)
            {
                _logger.LogError(exception, "Couldn't report a silent device");
            }
        }
    }

    private async Task SendUnsentEvents()
    {
        var deviceIds = await _deviceEventsRepository.GetDeviceIdsWithUnsent();

        foreach (var deviceId in deviceIds)
        {
            try
            {
                await _devicesRepository.WithLock(deviceId, () => SendUnsentEvents(deviceId));
            }
            catch (Exception exception)
            {
                _logger.LogError(exception, "Couldn't email a device's events");
            }
        }
    }

    private async Task<Device?> SendUnsentEvents(string deviceId)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device != null)
        {
            await _partnerAlertsService.NotifyEvents(device);
        }

        return device;
    }

    private async Task<DateTimeOffset> RecordRun(DateTimeOffset now)
    {
        var last = await _silenceChecksRepository.Get();
        var runningSince = last == null || now - last.LastRunAt > LongestNormalGap ? now : last.RunningSince;
        await _silenceChecksRepository.Save(new SilenceCheck { LastRunAt = now, RunningSince = runningSince });
        return runningSince;
    }

    private async Task<bool> CheckDevice(string deviceId, TimeSpan silence)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            return false;
        }

        var now = _timeProvider.GetUtcNow();
        var silentFor = now - device.LastSeenAt;

        if (silentFor >= silence &&
            device.Partner?.Status == Partner.PartnerStatus.Confirmed &&
            !await _deviceEventsRepository.HasReportedSilence(device.Id!, device.LastSeenAt))
        {
            var hours = Math.Max(1, (int)silentFor.TotalHours);
            var linkToken = _accessTokensService.CreatePartnerLinkToken(device.Partner.Id!);
            var recipient = device.ToRecipient(_webClientOptions.Value.BaseUrl, linkToken);
            await _mailProxy.SendEmail(PartnerAlertEmails.Silence(recipient, hours));
            await _deviceEventsRepository.Create(
            [
                new DeviceEvent
                {
                    DeviceId = device.Id!,
                    Id = Guid.NewGuid().ToString(),
                    Category = DeviceEvent.EventCategory.DeviceSilent,
                    OccurredAt = now,
                    NotifiedAt = now
                }
            ]);
            return true;
        }

        if (silentFor >= ForgetAfter)
        {
            await _devicesRepository.Delete(device);
        }

        return false;
    }
}
