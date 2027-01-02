using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class ActivityHistoryConfiguration : IEntityTypeConfiguration<ActivityHistory>
{
    public void Configure(EntityTypeBuilder<ActivityHistory> builder)
    {
        builder
            .ToTable("ActivityHistories")
            .HasKey(e => e.DeviceId);

        builder.Property(e => e.PartnerEmail).HasMaxLength(EmailFormat.MaxLength);
        builder.Property(e => e.LinkId).HasMaxLength(36);

        builder.HasOne(e => e.Device)
            .WithOne()
            .HasForeignKey<ActivityHistory>(e => e.DeviceId)
            .OnDelete(DeleteBehavior.Cascade);
    }
}
