namespace KeepItBlocked.Api.Configuration.Options;

public class PartnerAlertsOptions
{
    /// <summary>How long a device can go without checking in before its partner is emailed. The app checks in every 6 hours.</summary>
    public int SilenceMinutes { get; set; } = 1440;
}
