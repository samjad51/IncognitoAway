using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class DeviceConfiguration : IEntityTypeConfiguration<Device>
{
    public void Configure(EntityTypeBuilder<Device> builder)
    {
        builder
            .ToTable("Devices")
            .Property(e => e.Id)
            .ValueGeneratedOnAdd();

        builder.Property(e => e.LinkToken).HasMaxLength(43);
        builder.Property(e => e.PartnerEmail).HasMaxLength(254);
        builder.Property(e => e.Name).HasMaxLength(40);

        builder.Property(e => e.Status)
            .IsRequired()
            .HasConversion<string>();

        builder.HasOne(e => e.PartnerUser)
            .WithMany()
            .HasForeignKey(e => e.PartnerUserId)
            .OnDelete(DeleteBehavior.SetNull);

        builder.HasIndex(e => e.PartnerUserId);
        builder.HasIndex(e => e.LinkToken).IsUnique();
        builder.HasIndex(e => e.LastSeenAt);
    }
}
