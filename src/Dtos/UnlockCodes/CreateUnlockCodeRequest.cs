using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.UnlockCodes;

public class CreateUnlockCodeRequest
{
    [Required]
    [MaxLength(EmailFormat.MaxLength)]
    [RegularExpression(EmailFormat.Pattern)]
    public required string PartnerEmail { get; set; }
}
