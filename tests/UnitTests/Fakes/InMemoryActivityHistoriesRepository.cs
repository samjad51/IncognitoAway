using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;

namespace KeepItBlocked.UnitTests.Fakes;

public class InMemoryActivityHistoriesRepository(TimeProvider timeProvider) : IActivityHistoriesRepository, IActivityEntriesRepository
{
    public List<ActivityHistory> Histories { get; } = [];
    public List<ActivityEntry> Entries { get; } = [];

    public Task<ActivityHistory?> GetByDevice(string deviceId) => Task.FromResult(Histories.SingleOrDefault(x => x.DeviceId == deviceId));

    public Task<ActivityHistory> Create(ActivityHistory record)
    {
        record.CreatedAt = timeProvider.GetUtcNow();
        Histories.Add(record);
        return Update(record);
    }

    public Task<ActivityHistory> Update(ActivityHistory record)
    {
        record.UpdatedAt = timeProvider.GetUtcNow();
        return Task.FromResult(record);
    }

    public Task DeleteByDevice(string deviceId)
    {
        Histories.RemoveAll(x => x.DeviceId == deviceId);
        Entries.RemoveAll(x => x.DeviceId == deviceId);
        return Task.CompletedTask;
    }

    public Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids) =>
        Task.FromResult<IReadOnlyList<string>>(Entries.Where(x => x.DeviceId == deviceId && ids.Contains(x.Id)).Select(x => x.Id).ToList());

    public Task<IReadOnlyList<ActivityEntry>> GetPage(string deviceId, string? afterId, int count) =>
        Task.FromResult<IReadOnlyList<ActivityEntry>>(Entries
            .Where(x => x.DeviceId == deviceId && (afterId == null || string.CompareOrdinal(x.Id, afterId) > 0))
            .OrderBy(x => x.Id, StringComparer.Ordinal)
            .Take(count)
            .ToList());

    public Task Create(IReadOnlyCollection<ActivityEntry> records)
    {
        foreach (var record in records)
        {
            record.CreatedAt = timeProvider.GetUtcNow();
        }

        Entries.AddRange(records);
        return Task.CompletedTask;
    }

    public Task Delete(string deviceId, IReadOnlyCollection<string> ids)
    {
        Entries.RemoveAll(x => x.DeviceId == deviceId && ids.Contains(x.Id));
        return Task.CompletedTask;
    }

    public Task KeepNewest(string deviceId, int count)
    {
        var extra = Entries.Where(x => x.DeviceId == deviceId).OrderByDescending(x => x.CreatedAt).Skip(count).ToHashSet();
        Entries.RemoveAll(extra.Contains);
        return Task.CompletedTask;
    }

    public Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        Entries.RemoveAll(x => x.CreatedAt < cutoff);
        return Task.CompletedTask;
    }
}
