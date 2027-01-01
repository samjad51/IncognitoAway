using System;
using System.Collections.Generic;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.Devices;
using static KeepItBlocked.Api.Models.DeviceEvent;

namespace KeepItBlocked.Api.Extensions;

public static class DeviceEventExtensions
{
    // A fixed list, so the emails can't be used to send someone's own text, and no site or app names are shared.
    private static readonly IReadOnlyDictionary<(EventCategory Category, EventDetail Detail), string> Descriptions =
        new Dictionary<(EventCategory, EventDetail), string>
        {
            [(EventCategory.ProtectionStopped, EventDetail.NotificationAccess)] = "Tab blocking stopped working, because notification access is off.",
            [(EventCategory.ProtectionStopped, EventDetail.BrowserSilenced)] = "Tab blocking stopped working in a browser, because its notifications are off.",
            [(EventCategory.ProtectionStopped, EventDetail.WebFilterStopped)] = "The web filter stopped.",
            [(EventCategory.ProtectionStopped, EventDetail.AppBlockingStopped)] = "App blocking stopped, because accessibility access is off.",
            [(EventCategory.ProtectionStopped, EventDetail.StrictIncomplete)] = "Some Strict protections are off.",
            [(EventCategory.ProtectionReduced, EventDetail.TabBlocking)] = "Tab blocking was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.WebFilter)] = "The web filter was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterType)] = "The web filter was changed to a different type.",
            [(EventCategory.ProtectionReduced, EventDetail.AppBlocking)] = "App blocking was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.Strict)] = "Strict protection was removed.",
            [(EventCategory.ProtectionReduced, EventDetail.ActivityHistory)] = "Activity history was set to record less.",
            [(EventCategory.ProtectionReduced, EventDetail.Alerts)] = "Protection alerts on the phone were turned off. You'll still get these emails.",
            [(EventCategory.UnlockMethodChanged, EventDetail.Password)] = "Turning off protection now needs the app password, if one is set.",
            [(EventCategory.UnlockMethodChanged, EventDetail.Delay)] = "Turning off protection now needs an unlock code: one made 3 days earlier, or one sent to you.",
            [(EventCategory.UnlockMethodChanged, EventDetail.Partner)] = "Turning off protection now needs an unlock code sent to you.",
            [(EventCategory.UnlockMethodChanged, EventDetail.PasswordRemoved)] = "The app password was removed.",
            [(EventCategory.UnlockCodeCreated, EventDetail.Delay)] = "An unlock code was created on the phone. It can be used to turn off protection in 3 days."
        };

    public static DeviceEvent ToDeviceEvent(this SyncDeviceRequest.Event deviceEvent, string deviceId)
    {
        return new DeviceEvent
        {
            DeviceId = deviceId,
            Id = deviceEvent.Id.ToString(),
            Category = (EventCategory)deviceEvent.Category,
            Detail = (EventDetail)deviceEvent.Detail,
            OccurredAt = deviceEvent.At,
            UtcOffsetMinutes = (int)deviceEvent.At.Offset.TotalMinutes
        };
    }

    /// <returns>Null if there's nothing to tell a partner about this category and detail.</returns>
    public static PartnerNotification? ToPartnerNotification(this DeviceEvent deviceEvent)
    {
        return deviceEvent.Detail is { } detail && Descriptions.TryGetValue((deviceEvent.Category, detail), out var description)
            ? new PartnerNotification(description, deviceEvent.OccurredAt.ToOffset(TimeSpan.FromMinutes(deviceEvent.UtcOffsetMinutes)))
            : null;
    }
}
