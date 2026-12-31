using System;
using System.Collections.Generic;
using System.Data.Common;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface IDevicesRepository
{
    /// <summary>
    /// Runs <paramref name="action"/> while no other request can work on the same device. If the action throws, what it
    /// had already saved is kept, because the emails that go with it have been sent.
    /// </summary>
    Task<T> WithLock<T>(string id, Func<Task<T>> action);

    Task<Device?> GetById(string id);

    /// <summary>For reading only. To change the device, get it by its ID inside a lock.</summary>
    Task<Device?> GetByLinkToken(string linkToken);

    /// <summary>
    /// IDs of confirmed devices not seen since <paramref name="silentSince"/> whose partner hasn't been told,
    /// and of all devices not seen since <paramref name="forgetSince"/>.
    /// </summary>
    Task<IReadOnlyList<string>> GetSilentIds(DateTimeOffset silentSince, DateTimeOffset forgetSince);

    Task<Device> Create(Device record);
    Task<Device> Update(Device record);
    Task Delete(Device record);
}

public class DevicesRepository : IDevicesRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public DevicesRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<T> WithLock<T>(string id, Func<Task<T>> action)
    {
        _applicationDbContext.ChangeTracker.Clear();
        await using var transaction = await _applicationDbContext.Database.BeginTransactionAsync();

        // Released when the transaction ends, so it also works through a transaction-mode connection pooler.
        await _applicationDbContext.Database.ExecuteSqlAsync(
            $"SELECT pg_advisory_xact_lock(hashtextextended({id}, 0))");

        T result;
        try
        {
            result = await action();
        }
        catch (Exception exception) when (exception is not (DbException or DbUpdateException))
        {
            await transaction.CommitAsync();
            throw;
        }

        await transaction.CommitAsync();
        return result;
    }

    public async Task<Device?> GetById(string id)
    {
        return await _applicationDbContext.Devices.FirstOrDefaultAsync(x => x.Id == id);
    }

    public async Task<Device?> GetByLinkToken(string linkToken)
    {
        return await _applicationDbContext.Devices.AsNoTracking().FirstOrDefaultAsync(x => x.LinkToken == linkToken);
    }

    public async Task<IReadOnlyList<string>> GetSilentIds(DateTimeOffset silentSince, DateTimeOffset forgetSince)
    {
        return await _applicationDbContext.Devices
            .Where(x => x.LastSeenAt <= forgetSince ||
                        (x.LastSeenAt <= silentSince && x.Status == Device.PartnerStatus.Confirmed && !x.SilenceReported))
            .OrderBy(x => x.LastSeenAt)
            .Select(x => x.Id!)
            .ToListAsync();
    }

    public async Task<Device> Create(Device record)
    {
        var now = _timeProvider.GetUtcNow();
        record.CreatedAt = now;
        record.UpdatedAt = now;
        _applicationDbContext.Devices.Add(record);
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task<Device> Update(Device record)
    {
        record.UpdatedAt = _timeProvider.GetUtcNow();
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task Delete(Device record)
    {
        _applicationDbContext.Devices.Remove(record);
        await _applicationDbContext.SaveChangesAsync();
    }
}
