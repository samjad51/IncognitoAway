using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class RateLimitUseConfiguration : IEntityTypeConfiguration<RateLimitUse>
{
    public void Configure(EntityTypeBuilder<RateLimitUse> builder)
    {
        builder.ToTable("RateLimitUses");
        builder.Property(e => e.Key).HasMaxLength(64);
        builder.HasIndex(e => new { e.Key, e.UsedAt });
        builder.HasIndex(e => e.UsedAt);
    }
}
