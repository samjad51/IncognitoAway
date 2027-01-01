using System;

namespace KeepItBlocked.Api.Models;

public class Partner : BaseRecord
{
    public required string DeviceId { get; set; }
    public Device? Device { get; set; }

    public required string Email { get; set; }

    public string? UserId { get; set; }
    public User? User { get; set; }

    public PartnerStatus Status { get; set; }
    public DateTimeOffset? InvitationLastSentAt { get; set; }

    /// <summary>When they last accepted. They're only emailed about events received since.</summary>
    public DateTimeOffset? ConfirmedAt { get; set; }

    public enum PartnerStatus
    {
        Pending,
        Confirmed,
        Stopped
    }
}
