using System;
using System.Collections.Generic;
using System.Data.Common;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface IPhonesRepository
{
    /// <summary>
    /// Runs <paramref name="action"/> while no other request can work on the same phone. If the action throws, what it
    /// had already saved is kept, because the emails that go with it have been sent.
    /// </summary>
    Task<T> WithLock<T>(string tokenHash, Func<Task<T>> action);

    Task<Phone?> GetByTokenHash(string tokenHash);

    /// <summary>For reading only. To change the phone, get it by its token hash inside a lock.</summary>
    Task<Phone?> GetByLinkToken(string linkToken);

    /// <summary>
    /// Token hashes of confirmed phones not seen since <paramref name="silentSince"/> whose partner hasn't been told,
    /// and of all phones not seen since <paramref name="forgetSince"/>.
    /// </summary>
    Task<IReadOnlyList<string>> GetSilentTokenHashes(DateTimeOffset silentSince, DateTimeOffset forgetSince);

    Task<Phone> Create(Phone record);
    Task<Phone> Update(Phone record);
    Task Delete(Phone record);
}

public class PhonesRepository : IPhonesRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public PhonesRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<T> WithLock<T>(string tokenHash, Func<Task<T>> action)
    {
        _applicationDbContext.ChangeTracker.Clear();
        await using var transaction = await _applicationDbContext.Database.BeginTransactionAsync();

        // Released when the transaction ends, so it also works through a transaction-mode connection pooler.
        await _applicationDbContext.Database.ExecuteSqlAsync(
            $"SELECT pg_advisory_xact_lock(hashtextextended({tokenHash}, 0))");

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

    public async Task<Phone?> GetByTokenHash(string tokenHash)
    {
        return await _applicationDbContext.Phones.FirstOrDefaultAsync(x => x.TokenHash == tokenHash);
    }

    public async Task<Phone?> GetByLinkToken(string linkToken)
    {
        return await _applicationDbContext.Phones.AsNoTracking().FirstOrDefaultAsync(x => x.LinkToken == linkToken);
    }

    public async Task<IReadOnlyList<string>> GetSilentTokenHashes(DateTimeOffset silentSince, DateTimeOffset forgetSince)
    {
        return await _applicationDbContext.Phones
            .Where(x => x.LastSeenAt <= forgetSince ||
                        (x.LastSeenAt <= silentSince && x.Status == Phone.PartnerStatus.Confirmed && !x.SilenceReported))
            .OrderBy(x => x.LastSeenAt)
            .Select(x => x.TokenHash)
            .ToListAsync();
    }

    public async Task<Phone> Create(Phone record)
    {
        var now = _timeProvider.GetUtcNow();
        record.CreatedAt = now;
        record.UpdatedAt = now;
        _applicationDbContext.Phones.Add(record);
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task<Phone> Update(Phone record)
    {
        record.UpdatedAt = _timeProvider.GetUtcNow();
        await _applicationDbContext.SaveChangesAsync();
        return record;
    }

    public async Task Delete(Phone record)
    {
        _applicationDbContext.Phones.Remove(record);
        await _applicationDbContext.SaveChangesAsync();
    }
}
