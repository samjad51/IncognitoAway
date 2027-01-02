using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts.Configurations;
using Microsoft.AspNetCore.Identity.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories.Contexts;

public class ApplicationDbContext(DbContextOptions<ApplicationDbContext> options) : IdentityUserContext<User>(options)
{
    public DbSet<Device> Devices { get; set; }

    public DbSet<Partner> Partners { get; set; }

    public DbSet<DeviceEvent> DeviceEvents { get; set; }

    public DbSet<ActivityHistory> ActivityHistories { get; set; }

    public DbSet<ActivityEntry> ActivityEntries { get; set; }

    public DbSet<RateLimitUse> RateLimitUses { get; set; }

    public DbSet<SilenceCheck> SilenceChecks { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.ApplyConfiguration(new DeviceConfiguration());
        modelBuilder.ApplyConfiguration(new PartnerConfiguration());
        modelBuilder.ApplyConfiguration(new DeviceEventConfiguration());
        modelBuilder.ApplyConfiguration(new ActivityHistoryConfiguration());
        modelBuilder.ApplyConfiguration(new ActivityEntryConfiguration());
        modelBuilder.ApplyConfiguration(new RateLimitUseConfiguration());
        modelBuilder.ApplyConfiguration(new SilenceCheckConfiguration());
    }
}
