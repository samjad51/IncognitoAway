using System;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

/// <summary>To change a device's partner, lock the device first with <see cref="IDevicesRepository.WithLock{T}"/>.</summary>
public interface IPartnersRepository
{
    /// <summary>The partner and their device, for reading only.</summary>
    Task<Partner?> GetById(string id);

    Task<Partner> Create(Partner record);
    Task<Partner> Update(Partner record);
    Task Delete(Partner record);
}

public class PartnersRepository : IPartnersRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public PartnersRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<Partner?> GetById(string id)
    {
        return await _applicationDbContext.Partners
            .AsNoTracking()
            .Include(x => x.Device)
            .FirstOrDefaultAsync(x => x.Id == id);
    }

    public async Task<Partner> Create(Partner record)
    {
        var now = _timeProvider.GetUtcNow();
        record.CreatedAt = now;
        record.UpdatedAt = now;
        _applicationDbContext.Partners.Add(record);
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task<Partner> Update(Partner record)
    {
        record.UpdatedAt = _timeProvider.GetUtcNow();
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task Delete(Partner record)
    {
        _applicationDbContext.Partners.Remove(record);
        await _applicationDbContext.SaveChangesAsync();
    }
}
