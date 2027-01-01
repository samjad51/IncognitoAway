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

        builder.Property(e => e.Name).HasMaxLength(40);
        builder.HasIndex(e => e.LastSeenAt);
    }
}
