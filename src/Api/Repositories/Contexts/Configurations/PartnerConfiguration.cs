using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class PartnerConfiguration : IEntityTypeConfiguration<Partner>
{
    public void Configure(EntityTypeBuilder<Partner> builder)
    {
        builder
            .ToTable("Partners")
            .Property(e => e.Id)
            .ValueGeneratedOnAdd();

        builder.Property(e => e.Email).HasMaxLength(254);

        builder.Property(e => e.Status)
            .IsRequired()
            .HasConversion<string>();

        builder.HasOne(e => e.Device)
            .WithOne(e => e.Partner)
            .HasForeignKey<Partner>(e => e.DeviceId)
            .OnDelete(DeleteBehavior.Cascade);

        builder.HasOne(e => e.User)
            .WithMany()
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.SetNull);
    }
}
