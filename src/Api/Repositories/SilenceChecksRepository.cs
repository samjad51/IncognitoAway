using System.Threading.Tasks;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories;

public interface ISilenceChecksRepository
{
    /// <summary>The last check, or null if there hasn't been one.</summary>
    Task<SilenceCheck?> Get();

    Task Save(SilenceCheck record);
}

public class SilenceChecksRepository : ISilenceChecksRepository
{
    private readonly ApplicationDbContext _applicationDbContext;

    public SilenceChecksRepository(ApplicationDbContext applicationDbContext)
    {
        _applicationDbContext = applicationDbContext;
    }

    public async Task<SilenceCheck?> Get()
    {
        return await _applicationDbContext.SilenceChecks.AsNoTracking().SingleOrDefaultAsync();
    }

    public async Task Save(SilenceCheck record)
    {
        await _applicationDbContext.Database.ExecuteSqlAsync(
            $"""
             INSERT INTO "SilenceChecks" ("Id", "LastRunAt", "RunningSince")
             VALUES ({SilenceCheck.SingleId}, {record.LastRunAt}, {record.RunningSince})
             ON CONFLICT ("Id") DO UPDATE SET "LastRunAt" = excluded."LastRunAt", "RunningSince" = excluded."RunningSince"
             """);
    }
}
