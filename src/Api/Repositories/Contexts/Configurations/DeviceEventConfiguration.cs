using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class DeviceEventConfiguration : IEntityTypeConfiguration<DeviceEvent>
{
    public void Configure(EntityTypeBuilder<DeviceEvent> builder)
    {
        builder
            .ToTable("DeviceEvents")
            .HasKey(e => new { e.DeviceId, e.Id });

        builder.Property(e => e.Id).HasMaxLength(64);
        builder.Property(e => e.Category).HasMaxLength(40).HasConversion<string>();
        builder.Property(e => e.Detail).HasMaxLength(40).HasConversion<string>();

        builder.HasOne(e => e.Device)
            .WithMany()
            .HasForeignKey(e => e.DeviceId)
            .OnDelete(DeleteBehavior.Cascade);

        builder.HasIndex(e => new { e.DeviceId, e.OccurredAt });
        builder.HasIndex(e => e.CreatedAt);
    }
}
