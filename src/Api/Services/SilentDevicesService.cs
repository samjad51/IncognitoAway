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

public class SilentDevicesService
{
    /// <summary>Checks run every 6 hours, so a longer gap means that something was down.</summary>
    private static readonly TimeSpan LongestNormalGap = TimeSpan.FromHours(7);
    private static readonly TimeSpan ForgetAfter = TimeSpan.FromDays(30);
    private static readonly TimeSpan KeepEventsFor = TimeSpan.FromDays(90);
    private static readonly TimeSpan LongestRateLimitWindow = TimeSpan.FromDays(1);

    private readonly IDevicesRepository _devicesRepository;
    private readonly IDeviceEventsRepository _deviceEventsRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly ISilenceChecksRepository _silenceChecksRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;
    private readonly ILogger<SilentDevicesService> _logger;

    public SilentDevicesService(
        IDevicesRepository devicesRepository,
        IDeviceEventsRepository deviceEventsRepository,
        IRateLimitsRepository rateLimitsRepository,
        ISilenceChecksRepository silenceChecksRepository,
        IMailProxy mailProxy,
        IOptions<PartnerAlertsOptions> options,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider,
        ILogger<SilentDevicesService> logger)
    {
        _devicesRepository = devicesRepository;
        _deviceEventsRepository = deviceEventsRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _silenceChecksRepository = silenceChecksRepository;
        _mailProxy = mailProxy;
        _options = options;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
        _logger = logger;
    }

    /// <summary>
    /// Emails the partners of devices that have gone quiet, and deletes data that's too old to keep. After a gap
    /// in the checks, devices get the full time to check in again, so our own downtime isn't reported as theirs.
    /// </summary>
    public async Task Check()
    {
        var now = _timeProvider.GetUtcNow();
        var runningSince = await RecordRun(now);
        var silence = TimeSpan.FromMinutes(_options.Value.SilenceMinutes);

        await _rateLimitsRepository.DeleteOlderThan(now - LongestRateLimitWindow);
        await _deviceEventsRepository.DeleteOlderThan(now - KeepEventsFor);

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
                // Tried again at the next check. One bad address mustn't stop the others.
                _logger.LogError(exception, "Couldn't report a silent device");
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

    private async Task<bool> CheckDevice(string deviceId, TimeSpan silence)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            return false;
        }

        var now = _timeProvider.GetUtcNow();
        var silentFor = now - device.LastSeenAt;

        if (silentFor >= silence && device is { Status: Device.PartnerStatus.Confirmed, SilenceReported: false })
        {
            var hours = Math.Max(1, (int)silentFor.TotalHours);
            await _mailProxy.SendEmail(PartnerAlertEmails.Silence(device.ToRecipient(_webClientOptions.Value.BaseUrl), hours));
            device.SilenceReported = true;
            await _devicesRepository.Update(device);
            await _deviceEventsRepository.Create(
            [
                new DeviceEvent
                {
                    DeviceId = device.Id!,
                    Id = Guid.NewGuid().ToString(),
                    Type = DeviceEvent.DeviceSilentType,
                    OccurredAt = now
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
