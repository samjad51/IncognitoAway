using KeepItBlocked.Api.Models;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace KeepItBlocked.Api.Repositories.Contexts.Configurations;

public class SilenceCheckConfiguration : IEntityTypeConfiguration<SilenceCheck>
{
    public void Configure(EntityTypeBuilder<SilenceCheck> builder)
    {
        builder
            .ToTable("SilenceChecks")
            .Property(e => e.Id)
            .ValueGeneratedNever();
    }
}
