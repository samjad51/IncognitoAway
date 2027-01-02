using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface IActivityEntriesRepository
{
    Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids);

    /// <summary>In order of ID, starting after <paramref name="afterId"/> if there is one.</summary>
    Task<IReadOnlyList<ActivityEntry>> GetPage(string deviceId, string? afterId, int count);

    Task Create(IReadOnlyCollection<ActivityEntry> records);
    Task Delete(string deviceId, IReadOnlyCollection<string> ids);

    /// <summary>Deletes the device's oldest entries, if it has more than <paramref name="count"/>.</summary>
    Task KeepNewest(string deviceId, int count);

    Task DeleteOlderThan(DateTimeOffset cutoff);
}

public class ActivityEntriesRepository : IActivityEntriesRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public ActivityEntriesRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids)
    {
        return await _applicationDbContext.ActivityEntries
            .Where(x => x.DeviceId == deviceId && ids.Contains(x.Id))
            .Select(x => x.Id)
            .ToListAsync();
    }

    public async Task<IReadOnlyList<ActivityEntry>> GetPage(string deviceId, string? afterId, int count)
    {
        return await _applicationDbContext.ActivityEntries
            .AsNoTracking()
            .Where(x => x.DeviceId == deviceId && (afterId == null || string.Compare(x.Id, afterId) > 0))
            .OrderBy(x => x.Id)
            .Take(count)
            .ToListAsync();
    }

    public async Task Create(IReadOnlyCollection<ActivityEntry> records)
    {
        var now = _timeProvider.GetUtcNow();

        foreach (var record in records)
        {
            record.CreatedAt = now;
        }

        _applicationDbContext.ActivityEntries.AddRange(records);
        await _applicationDbContext.SaveChangesAsync();
    }

    public async Task Delete(string deviceId, IReadOnlyCollection<string> ids)
    {
        await _applicationDbContext.ActivityEntries
            .Where(x => x.DeviceId == deviceId && ids.Contains(x.Id))
            .ExecuteDeleteAsync();
    }

    public async Task KeepNewest(string deviceId, int count)
    {
        var extraIds = _applicationDbContext.ActivityEntries
            .Where(x => x.DeviceId == deviceId)
            .OrderByDescending(x => x.CreatedAt)
            .ThenBy(x => x.Id)
            .Skip(count)
            .Select(x => x.Id);

        await _applicationDbContext.ActivityEntries
            .Where(x => x.DeviceId == deviceId && extraIds.Contains(x.Id))
            .ExecuteDeleteAsync();
    }

    public async Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        await _applicationDbContext.ActivityEntries.Where(x => x.CreatedAt < cutoff).ExecuteDeleteAsync();
    }
}
