using System;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Dtos.ActivityHistory;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Services;

/// <summary>Stores activity that devices have encrypted, for the website to decrypt in the browser.</summary>
public class ActivityHistoryService
{
    private const int MaxEntriesPerDevice = 5000;
    private const int PageSize = 500;
    private const int LinksPerAddressPerDay = 5;

    private readonly IActivityHistoriesRepository _activityHistoriesRepository;
    private readonly IActivityEntriesRepository _activityEntriesRepository;
    private readonly IDevicesRepository _devicesRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly AccessTokensService _accessTokensService;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<WebClientOptions> _webClientOptions;
    private readonly TimeProvider _timeProvider;

    public ActivityHistoryService(
        IActivityHistoriesRepository activityHistoriesRepository,
        IActivityEntriesRepository activityEntriesRepository,
        IDevicesRepository devicesRepository,
        IRateLimitsRepository rateLimitsRepository,
        AccessTokensService accessTokensService,
        IMailProxy mailProxy,
        IOptions<WebClientOptions> webClientOptions,
        TimeProvider timeProvider)
    {
        _activityHistoriesRepository = activityHistoriesRepository;
        _activityEntriesRepository = activityEntriesRepository;
        _devicesRepository = devicesRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _accessTokensService = accessTokensService;
        _mailProxy = mailProxy;
        _webClientOptions = webClientOptions;
        _timeProvider = timeProvider;
    }

    /// <summary>Emails the partner a link to the device's activity, and saves the settings. If the email can't be sent, nothing is saved.</summary>
    /// <exception cref="TooManyRequestsException">The address has had too many links today.</exception>
    public async Task Save(string deviceId, ConfigureActivityHistoryRequest request)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await CheckIn(deviceId);
            var history = await _activityHistoriesRepository.GetByDevice(deviceId);

            if (history == null)
            {
                history = request.ToActivityHistory(deviceId);
                await SendLink(device, history);
                return await _activityHistoriesRepository.Create(history);
            }

            history.ApplyUpdate(request);
            await SendLink(device, history);
            return await _activityHistoriesRepository.Update(history);
        });
    }

    /// <summary>Emails the partner a link to the device's activity. Links sent to them earlier still work.</summary>
    /// <exception cref="NotFoundException">The device's history isn't set up, so it has to save it first.</exception>
    /// <exception cref="TooManyRequestsException">The address has had too many of these today.</exception>
    public async Task SendLink(string deviceId)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            throw new UnauthorizedException();
        }

        var history = await GetHistory(deviceId);
        await SendLink(device, history);
    }

    public async Task Delete(string deviceId)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            await CheckIn(deviceId);
            await _activityHistoriesRepository.DeleteByDevice(deviceId);
            return true;
        });
    }

    /// <exception cref="NotFoundException">The device's history isn't set up, so it has to save it first.</exception>
    public async Task Sync(string deviceId, SyncActivityRequest request)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            await CheckIn(deviceId);
            await GetHistory(deviceId);
            await SaveEntries(deviceId, request);

            if (request.DeletedIds.Count > 0)
            {
                await _activityEntriesRepository.Delete(deviceId, [.. request.DeletedIds.Select(x => x.ToString())]);
            }

            return true;
        });
    }

    /// <exception cref="NotFoundException">The link was replaced, or web viewing was turned off.</exception>
    public async Task<GetActivityHistoryResponse> Get(ActivityLink link)
    {
        var history = await GetHistory(link);
        return new GetActivityHistoryResponse { DeviceId = history.DeviceId, Iterations = history.Iterations };
    }

    /// <param name="after">The last page's <see cref="GetActivityEntriesResponse.NextAfter"/>, or null for the first page.</param>
    /// <exception cref="NotFoundException">The link was replaced, or web viewing was turned off.</exception>
    public async Task<GetActivityEntriesResponse> GetEntries(ActivityLink link, Guid? after)
    {
        var history = await GetHistory(link);
        var entries = await _activityEntriesRepository.GetPage(history.DeviceId, after?.ToString(), PageSize + 1);
        var page = entries.Take(PageSize).Select(x => x.ToDto()).ToList();

        return new GetActivityEntriesResponse
        {
            Entries = page,
            NextAfter = entries.Count > PageSize ? page[^1].Id : null
        };
    }

    private async Task SendLink(Device device, ActivityHistory history)
    {
        if (!await _rateLimitsRepository.TryUse($"activity-link:{history.PartnerEmail}", LinksPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            throw new TooManyRequestsException();
        }

        var token = _accessTokensService.CreateActivityLinkToken(history.DeviceId, history.LinkId);
        var link = $"{_webClientOptions.Value.BaseUrl}/activity?token={token}";
        await _mailProxy.SendEmail(ActivityLinkEmails.Link(history.PartnerEmail, device.Name, link));
    }

    /// <exception cref="UnauthorizedException">The device was deleted, so it has to register again.</exception>
    private async Task<Device> CheckIn(string deviceId)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            throw new UnauthorizedException();
        }

        device.LastSeenAt = _timeProvider.GetUtcNow();
        await _devicesRepository.Update(device);
        return device;
    }

    private async Task<ActivityHistory> GetHistory(string deviceId)
    {
        var history = await _activityHistoriesRepository.GetByDevice(deviceId);

        if (history == null)
        {
            throw new NotFoundException();
        }

        return history;
    }

    private async Task<ActivityHistory> GetHistory(ActivityLink link)
    {
        var history = await GetHistory(link.DeviceId);

        if (history.LinkId != link.LinkId)
        {
            throw new NotFoundException();
        }

        return history;
    }

    private async Task SaveEntries(string deviceId, SyncActivityRequest request)
    {
        var received = request.Entries
            .Select(x => x.ToActivityEntry(deviceId))
            .DistinctBy(x => x.Id)
            .ToList();

        if (received.Count == 0)
        {
            return;
        }

        var existingIds = await _activityEntriesRepository.GetExistingIds(deviceId, [.. received.Select(x => x.Id)]);
        var entries = received.ExceptBy(existingIds, x => x.Id).ToList();

        if (entries.Count == 0)
        {
            return;
        }

        await _activityEntriesRepository.Create(entries);
        await _activityEntriesRepository.KeepNewest(deviceId, MaxEntriesPerDevice);
    }
}
