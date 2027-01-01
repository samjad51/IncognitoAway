using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;

namespace KeepItBlocked.UnitTests.Fakes;

/// <summary>
/// Keeps devices and partners between calls, because partner alerts depend on what earlier calls saved. Changes only count
/// once they're saved, as with the database.
/// </summary>
public class InMemoryDevicesRepository : IDevicesRepository, IPartnersRepository
{
    private readonly Dictionary<string, Device> _devices = [];
    private readonly Dictionary<string, Partner> _partners = [];

    public Task<T> WithLock<T>(string id, Func<Task<T>> action) => action();

    public Task<Device?> GetById(string id)
    {
        if (!_devices.TryGetValue(id, out var saved))
        {
            return Task.FromResult<Device?>(null);
        }

        var device = Copy(saved);
        device.Partner = _partners.Values.Where(x => x.DeviceId == id).Select(Copy).SingleOrDefault();
        return Task.FromResult<Device?>(device);
    }

    Task<Partner?> IPartnersRepository.GetById(string id)
    {
        var partner = _partners.Values.Where(x => x.Id == id).Select(Copy).SingleOrDefault();

        if (partner != null)
        {
            partner.Device = Copy(_devices[partner.DeviceId]);
            partner.Device.Partner = partner;
        }

        return Task.FromResult(partner);
    }

    /// <summary>Includes devices whose partner has been told, because it can't see their events.</summary>
    public Task<IReadOnlyList<string>> GetSilentIds(DateTimeOffset silentSince, DateTimeOffset forgetSince) =>
        Task.FromResult<IReadOnlyList<string>>(_devices.Values.Where(x => x.LastSeenAt <= silentSince).Select(x => x.Id!).ToList());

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

    public Task<Partner> Create(Partner record)
    {
        record.Id = Guid.NewGuid().ToString();
        return Update(record);
    }

    public Task<Partner> Update(Partner record)
    {
        _partners[record.Id!] = Copy(record);
        return Task.FromResult(record);
    }

    public Task Delete(Partner record)
    {
        _partners.Remove(record.Id!);
        return Task.CompletedTask;
    }

    private static Device Copy(Device device) => new()
    {
        Id = device.Id,
        Name = device.Name,
        LastSeenAt = device.LastSeenAt
    };

    private static Partner Copy(Partner partner) => new()
    {
        Id = partner.Id,
        DeviceId = partner.DeviceId,
        Email = partner.Email,
        UserId = partner.UserId,
        Status = partner.Status,
        InvitationLastSentAt = partner.InvitationLastSentAt
    };
}
