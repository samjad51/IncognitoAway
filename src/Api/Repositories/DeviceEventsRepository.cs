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
    /// <summary>Which of <paramref name="ids"/> the device already has.</summary>
    Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids);

    Task Create(IReadOnlyCollection<DeviceEvent> records);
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

    public async Task Create(IReadOnlyCollection<DeviceEvent> records)
    {
        var now = _timeProvider.GetUtcNow();

        foreach (var record in records)
        {
            record.CreatedAt = now;
        }

        _applicationDbContext.DeviceEvents.AddRange(records);
        await _applicationDbContext.SaveChangesAsync();
    }

    public async Task DeleteByDevice(string deviceId)
    {
        await _applicationDbContext.DeviceEvents.Where(x => x.DeviceId == deviceId).ExecuteDeleteAsync();
    }

    public async Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        await _applicationDbContext.DeviceEvents.Where(x => x.OccurredAt < cutoff).ExecuteDeleteAsync();
    }
}
