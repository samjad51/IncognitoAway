using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories.Contexts.Configurations;
using Microsoft.EntityFrameworkCore;

namespace KeepItBlocked.Api.Repositories.Contexts;

public class ApplicationDbContext(DbContextOptions<ApplicationDbContext> options) : DbContext(options)
{
    public DbSet<Phone> Phones { get; set; }

    public DbSet<RateLimitUse> RateLimitUses { get; set; }

    public DbSet<SilenceCheck> SilenceChecks { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.ApplyConfiguration(new PhoneConfiguration());
        modelBuilder.ApplyConfiguration(new RateLimitUseConfiguration());
        modelBuilder.ApplyConfiguration(new SilenceCheckConfiguration());
    }
}
