using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.ActivityHistory;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class ActivityEntryConfiguration : IEntityTypeConfiguration<ActivityEntry>
{
    public void Configure(EntityTypeBuilder<ActivityEntry> builder)
    {
        builder
            .ToTable("ActivityEntries")
            .HasKey(e => new { e.DeviceId, e.Id });

        builder.Property(e => e.Id).HasMaxLength(36);
        builder.Property(e => e.Ciphertext).HasMaxLength(ActivityHistoryFormat.MaxCiphertextLength);

        builder.HasOne(e => e.ActivityHistory)
            .WithMany()
            .HasForeignKey(e => e.DeviceId)
            .OnDelete(DeleteBehavior.Cascade);

        builder.HasIndex(e => e.CreatedAt);
    }
}
