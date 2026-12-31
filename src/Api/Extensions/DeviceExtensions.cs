using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;

namespace KeepItBlocked.Api.Extensions;

public static class DeviceExtensions
{
    /// <summary>For devices that have a partner.</summary>
    public static PartnerRecipient ToRecipient(this Device device, string webClientBaseUrl)
    {
        return new PartnerRecipient(
            device.PartnerEmail!,
            device.Name!,
            $"{webClientBaseUrl}/partner-alerts?token={device.LinkToken}");
    }
}
