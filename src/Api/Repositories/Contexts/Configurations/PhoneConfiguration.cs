using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class PhoneConfiguration : IEntityTypeConfiguration<Phone>
{
    public void Configure(EntityTypeBuilder<Phone> builder)
    {
        builder
            .ToTable("Phones")
            .Property(e => e.Id)
            .ValueGeneratedOnAdd();

        builder.Property(e => e.TokenHash).HasMaxLength(64);
        builder.Property(e => e.LinkToken).HasMaxLength(43);
        builder.Property(e => e.PartnerEmail).HasMaxLength(254);
        builder.Property(e => e.Name).HasMaxLength(40);

        builder.Property(e => e.Status)
            .IsRequired()
            .HasConversion<string>();

        builder.HasIndex(e => e.TokenHash).IsUnique();
        builder.HasIndex(e => e.LinkToken).IsUnique();
        builder.HasIndex(e => e.LastSeenAt);
    }
}
