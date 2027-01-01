using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.PartnerAlerts;

public class PartnerInvitationResponse
{
    /// <summary>The device user's name.</summary>
    public required string Name { get; set; }
    public required PartnerAlertStatus Status { get; set; }
}

public class RespondToInvitationRequest
{
    [Required]
    public required PartnerAnswer? Answer { get; set; }
}

public enum PartnerAnswer
{
    Confirmed,
    Stopped
}
