using System;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.Api.Extensions;

public static class DeviceExtensions
{
    /// <summary>For devices that have a partner.</summary>
    public static PartnerRecipient ToRecipient(this Device device, string webClientBaseUrl, string linkToken)
    {
        return new PartnerRecipient(
            device.Partner!.Email,
            device.Name!,
            $"{webClientBaseUrl}/partner-alerts?token={linkToken}");
    }

    public static PartnerAlertStatus GetPartnerStatus(this Device device)
    {
        return device.Partner?.Status switch
        {
            null => PartnerAlertStatus.None,
            Partner.PartnerStatus.Pending => PartnerAlertStatus.Pending,
            Partner.PartnerStatus.Confirmed => PartnerAlertStatus.Confirmed,
            Partner.PartnerStatus.Stopped => PartnerAlertStatus.Stopped,
            _ => throw new ArgumentOutOfRangeException(nameof(device), device.Partner.Status, null)
        };
    }
}
