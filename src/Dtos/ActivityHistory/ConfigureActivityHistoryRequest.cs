using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.ActivityHistory;

public class ConfigureActivityHistoryRequest
{
    /// <summary>PBKDF2 iterations.</summary>
    [Range(600_000, 10_000_000)]
    public required int Iterations { get; set; }

    [Required]
    [MaxLength(EmailFormat.MaxLength)]
    [RegularExpression(EmailFormat.Pattern)]
    public required string PartnerEmail { get; set; }
}
