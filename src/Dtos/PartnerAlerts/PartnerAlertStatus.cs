namespace KeepItBlocked.Dtos.PartnerAlerts;

public enum PartnerAlertStatus
{
    None,

    Pending,
    Confirmed,

    /// <summary>The partner declined, or stopped the alerts later.</summary>
    Stopped
}
