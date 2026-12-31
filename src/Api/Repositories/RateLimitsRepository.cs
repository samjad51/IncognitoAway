using System;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface IRateLimitsRepository
{
    /// <summary>
    /// Counts one use of <paramref name="key"/>. False, and not counted, if it has already been used
    /// <paramref name="limit"/> times in the window.
    /// </summary>
    Task<bool> TryUse(string key, int limit, TimeSpan window);

    Task DeleteOlderThan(DateTimeOffset cutoff);
}

public class RateLimitsRepository : IRateLimitsRepository
{
    private readonly ApplicationDbContext _applicationDbContext;
    private readonly TimeProvider _timeProvider;

    public RateLimitsRepository(ApplicationDbContext applicationDbContext, TimeProvider timeProvider)
    {
        _applicationDbContext = applicationDbContext;
        _timeProvider = timeProvider;
    }

    public async Task<bool> TryUse(string key, int limit, TimeSpan window)
    {
        var hash = key.Sha256();
        var now = _timeProvider.GetUtcNow();
        var windowStart = now - window;

        var inserted = await _applicationDbContext.Database.ExecuteSqlAsync(
            $"""
             INSERT INTO "RateLimitUses" ("Key", "UsedAt")
             SELECT {hash}, {now}
             WHERE (SELECT count(*) FROM "RateLimitUses" WHERE "Key" = {hash} AND "UsedAt" > {windowStart}) < {limit}
             """);

        return inserted == 1;
    }

    public async Task DeleteOlderThan(DateTimeOffset cutoff)
    {
        await _applicationDbContext.RateLimitUses.Where(x => x.UsedAt < cutoff).ExecuteDeleteAsync();
    }
}
