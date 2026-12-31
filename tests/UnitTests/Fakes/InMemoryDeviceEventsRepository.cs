using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;

namespace KeepItBlocked.UnitTests.Fakes;

/// <summary>Keeps events between calls, because an event that was already saved isn't emailed again.</summary>
public class InMemoryDeviceEventsRepository : IDeviceEventsRepository
{
    public List<DeviceEvent> Events { get; } = [];

    public Task<IReadOnlyList<string>> GetExistingIds(string deviceId, IReadOnlyCollection<string> ids) =>
        Task.FromResult<IReadOnlyList<string>>(Events.Where(x => x.DeviceId == deviceId && ids.Contains(x.Id)).Select(x => x.Id).ToList());

    public Task Create(IReadOnlyCollection<DeviceEvent> records)
    {
        Events.AddRange(records);
        return Task.CompletedTask;
    }

    public Task DeleteByDevice(string deviceId)
    {
        Events.RemoveAll(x => x.DeviceId == deviceId);
        return Task.CompletedTask;
    }

    public Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        Events.RemoveAll(x => x.OccurredAt < cutoff);
        return Task.CompletedTask;
    }
}
