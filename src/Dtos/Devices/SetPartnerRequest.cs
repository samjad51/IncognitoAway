using System.ComponentModel.DataAnnotations;
using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.Dtos.Devices;

public class SetPartnerRequest
{
    /// <summary>
    /// Must match PartnerAlerts.normaliseName in the app. No full stops or slashes, so a name can't be a link. Allows spaces
    /// around the name.
    /// </summary>
    private const string NamePattern = @"\s*[\p{L}\p{M}][\p{L}\p{M} '’-]{0,39}\s*";

    [Required]
    [MaxLength(EmailFormat.MaxLength)]
    [RegularExpression(EmailFormat.Pattern)]
    public required string PartnerEmail { get; set; }

    /// <summary>The device user's name, shown to the partner.</summary>
    [Required]
    [RegularExpression(NamePattern)]
    public required string Name { get; set; }
}

public class SetPartnerResponse
{
    public required PartnerAlertStatus Status { get; set; }
}
