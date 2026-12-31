using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.UnlockCodes;

public class CreateUnlockCodeRequest
{
    /// <summary>The accountability partner's address, which the code is emailed to.</summary>
    [Required]
    [MaxLength(EmailFormat.MaxLength)]
    [RegularExpression(EmailFormat.Pattern)]
    public required string PartnerEmail { get; set; }
}
