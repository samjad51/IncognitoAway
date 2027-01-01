using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.Dtos.Devices;

public class GetPartnerResponse
{
    public required PartnerAlertStatus Status { get; set; }
}
