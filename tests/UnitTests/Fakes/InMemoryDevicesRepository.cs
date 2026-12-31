using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;

namespace KeepItBlocked.UnitTests.Fakes;

/// <summary>
/// Keeps devices between calls, because partner alerts depend on what earlier calls saved. Changes only count once they're
/// saved, as with the database.
/// </summary>
public class InMemoryDevicesRepository : IDevicesRepository
{
    private readonly Dictionary<string, Device> _devices = [];

    public Task<T> WithLock<T>(string id, Func<Task<T>> action) => action();

    public Task<Device?> GetById(string id) =>
        Task.FromResult(_devices.TryGetValue(id, out var device) ? Copy(device) : null);

    public Task<Device?> GetByLinkToken(string linkToken) =>
        Task.FromResult(_devices.Values.Where(x => x.LinkToken == linkToken).Select(Copy).SingleOrDefault());

    public Task<IReadOnlyList<string>> GetSilentIds(DateTimeOffset silentSince, DateTimeOffset forgetSince) =>
        Task.FromResult<IReadOnlyList<string>>(_devices.Values
            .Where(x => x.LastSeenAt <= forgetSince ||
                        (x.LastSeenAt <= silentSince && x.Status == Device.PartnerStatus.Confirmed && !x.SilenceReported))
            .Select(x => x.Id!)
            .ToList());

    public Task<Device> Create(Device record)
    {
        record.Id = Guid.NewGuid().ToString();
        return Update(record);
    }

    public Task<Device> Update(Device record)
    {
        _devices[record.Id!] = Copy(record);
        return Task.FromResult(record);
    }

    public Task Delete(Device record)
    {
        _devices.Remove(record.Id!);
        return Task.CompletedTask;
    }

    private static Device Copy(Device device) => new()
    {
        Id = device.Id,
        LinkToken = device.LinkToken,
        PartnerEmail = device.PartnerEmail,
        PartnerUserId = device.PartnerUserId,
        Name = device.Name,
        Status = device.Status,
        ConfirmationSent = device.ConfirmationSent,
        LastSeenAt = device.LastSeenAt,
        SilenceReported = device.SilenceReported
    };
}
