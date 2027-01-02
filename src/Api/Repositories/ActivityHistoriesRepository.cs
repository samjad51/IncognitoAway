using System;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

/// <summary>To change a device's history settings, lock the device first with <see cref="IDevicesRepository.WithLock{T}"/>.</summary>
public interface IActivityHistoriesRepository
{
    Task<ActivityHistory?> GetByDevice(string deviceId);
    Task<ActivityHistory> Create(ActivityHistory record);
    Task<ActivityHistory> Update(ActivityHistory record);

    /// <summary>Also deletes the device's entries.</summary>
    Task DeleteByDevice(string deviceId);
}

public class ActivityHistoriesRepository : IActivityHistoriesRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public ActivityHistoriesRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<ActivityHistory?> GetByDevice(string deviceId)
    {
        return await _applicationDbContext.ActivityHistories.FirstOrDefaultAsync(x => x.DeviceId == deviceId);
    }

    public async Task<ActivityHistory> Create(ActivityHistory record)
    {
        var now = _timeProvider.GetUtcNow();
        record.CreatedAt = now;
        record.UpdatedAt = now;
        _applicationDbContext.ActivityHistories.Add(record);
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task<ActivityHistory> Update(ActivityHistory record)
    {
        record.UpdatedAt = _timeProvider.GetUtcNow();
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task DeleteByDevice(string deviceId)
    {
        await _applicationDbContext.ActivityHistories.Where(x => x.DeviceId == deviceId).ExecuteDeleteAsync();
    }
}
