using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface IDeviceEventsRepository
{
    Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids);

    /// <summary>Whether the partner has been told that the device went silent after <paramref name="lastSeenAt"/>.</summary>
    Task<bool> HasReportedSilence(string deviceId, DateTimeOffset lastSeenAt);

    /// <summary>The device's events received since <paramref name="since"/> that the partner hasn't been emailed about.</summary>
    Task<IReadOnlyList<DeviceEvent>> GetUnsent(string deviceId, DateTimeOffset since);

    Task<IReadOnlyList<string>> GetDeviceIdsWithUnsent();

    Task Create(IReadOnlyCollection<DeviceEvent> records);
    Task MarkAsSent(IReadOnlyCollection<DeviceEvent> records);
    Task DeleteByDevice(string deviceId);
    Task DeleteOlderThan(DateTimeOffset cutoff);
}

public class DeviceEventsRepository : IDeviceEventsRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public DeviceEventsRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids)
    {
        return await _applicationDbContext.DeviceEvents
            .Where(x => x.DeviceId == deviceId && ids.Contains(x.Id))
            .Select(x => x.Id)
            .ToListAsync();
    }

    public async Task<bool> HasReportedSilence(string deviceId, DateTimeOffset lastSeenAt)
    {
        return await _applicationDbContext.DeviceEvents
            .AnyAsync(x => x.DeviceId == deviceId && x.Category == DeviceEvent.EventCategory.DeviceSilent && x.OccurredAt > lastSeenAt);
    }

    public async Task<IReadOnlyList<DeviceEvent>> GetUnsent(string deviceId, DateTimeOffset since)
    {
        return await _applicationDbContext.DeviceEvents
            .Where(x => x.DeviceId == deviceId && x.NotifiedAt == null && x.CreatedAt >= since)
            .ToListAsync();
    }

    public async Task<IReadOnlyList<string>> GetDeviceIdsWithUnsent()
    {
        return await _applicationDbContext.DeviceEvents
            .Where(x => x.NotifiedAt == null &&
                        x.Device!.Partner!.Status == Partner.PartnerStatus.Confirmed &&
                        x.CreatedAt >= x.Device.Partner.ConfirmedAt)
            .Select(x => x.DeviceId)
            .Distinct()
            .ToListAsync();
    }

    public async Task Create(IReadOnlyCollection<DeviceEvent> records)
    {
        var now = _timeProvider.GetUtcNow();

        foreach (var record in records)
        {
            record.OccurredAt = record.OccurredAt.ToUniversalTime();
            record.CreatedAt = now;
        }

        _applicationDbContext.DeviceEvents.AddRange(records);
        await _applicationDbContext.SaveChangesAsync();
    }

    public async Task MarkAsSent(IReadOnlyCollection<DeviceEvent> records)
    {
        var now = _timeProvider.GetUtcNow();

        foreach (var record in records)
        {
            record.NotifiedAt = now;
        }

        await _applicationDbContext.SaveChangesAsync();
    }

    public async Task DeleteByDevice(string deviceId)
    {
        await _applicationDbContext.DeviceEvents.Where(x => x.DeviceId == deviceId).ExecuteDeleteAsync();
    }

    public async Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        await _applicationDbContext.DeviceEvents.Where(x => x.CreatedAt < cutoff).ExecuteDeleteAsync();
    }
}
