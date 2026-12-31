namespace KeepItBlocked.Dtos.PartnerAlerts;

public enum PartnerAlertStatus
{
    /// <summary>The phone has no accountability partner.</summary>
    None,

    /// <summary>The partner hasn't answered yet.</summary>
    Pending,
    Confirmed,

    /// <summary>The partner declined, or stopped the alerts later.</summary>
    Stopped
}
