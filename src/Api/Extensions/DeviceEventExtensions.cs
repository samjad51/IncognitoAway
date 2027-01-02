using System;
using System.Collections.Generic;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.Devices;
using static KeepItBlocked.Api.Models.DeviceEvent;

namespace KeepItBlocked.Api.Extensions;

public static class DeviceEventExtensions
{
    // A fixed list, so the emails can't be used to send someone's own text. Reddit and X are named because the app has a setting for each.
    // Sites and apps that the user chose are never named.
    private static readonly IReadOnlyDictionary<(EventCategory Category, EventDetail Detail), string> Descriptions =
        new Dictionary<(EventCategory, EventDetail), string>
        {
            [(EventCategory.ProtectionStopped, EventDetail.NotificationAccess)] = "Tab blocking stopped working, because notification access is off.",
            [(EventCategory.ProtectionStopped, EventDetail.BrowserSilenced)] = "Tab blocking stopped working in a browser, because its notifications are off.",
            [(EventCategory.ProtectionStopped, EventDetail.WebFilterStopped)] = "The web filter stopped.",
            [(EventCategory.ProtectionStopped, EventDetail.AppBlockingStopped)] = "App blocking stopped, because accessibility access is off.",
            [(EventCategory.ProtectionStopped, EventDetail.StrictIncomplete)] = "Some Strict protections are off.",
            [(EventCategory.ProtectionStopped, EventDetail.UninstallProtection)] = "Uninstall protection stopped, because its access was turned off in Android's settings. The app may be about to be uninstalled.",
            // TabBlocking, WebFilter, FilterType, AppBlocking and ActivityHistory are sent by older versions of the app.
            [(EventCategory.ProtectionReduced, EventDetail.TabBlocking)] = "Tab blocking was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.WebFilter)] = "The web filter was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterType)] = "The web filter was changed to a different type.",
            [(EventCategory.ProtectionReduced, EventDetail.AppBlocking)] = "App blocking was turned off or reduced in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.Strict)] = "Strict protection was removed.",
            [(EventCategory.ProtectionReduced, EventDetail.UninstallProtection)] = "Uninstall protection was turned off in the app, so it can be uninstalled.",
            [(EventCategory.ProtectionReduced, EventDetail.ActivityHistory)] = "Activity history was set to record less.",
            [(EventCategory.ProtectionReduced, EventDetail.WebFilterOff)] = "The web filter was turned off in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.SiteUnblocked)] = "A website was removed from the blocked sites.",
            [(EventCategory.ProtectionReduced, EventDetail.RedditMediaShown)] = "Pictures and videos on Reddit are no longer hidden.",
            [(EventCategory.ProtectionReduced, EventDetail.XMediaShown)] = "Pictures and videos on X are no longer hidden.",
            [(EventCategory.ProtectionReduced, EventDetail.SafeSearchOff)] = "SafeSearch is no longer locked on.",
            [(EventCategory.ProtectionReduced, EventDetail.YouTubeRestrictedOff)] = "YouTube's Restricted Mode is no longer locked on.",
            [(EventCategory.ProtectionReduced, EventDetail.BrowserDnsUnblocked)] = "DNS settings in browsers are no longer blocked, so a browser can be set to skip the web filter.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterAdult)] = "The web filter's type was changed to: Adult content only.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterAdultAds)] = "The web filter's type was changed to: Adult + ads.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterAdultAdsDrugs)] = "The web filter's type was changed to: Adult + ads + drugs.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterAdultMixed)] = "The web filter's type was changed to: Adult + sites with some adult content.",
            [(EventCategory.ProtectionReduced, EventDetail.FilterAdultBackup)] = "The web filter's type was changed to: Adult content only (backup).",
            [(EventCategory.ProtectionReduced, EventDetail.FilterCustom)] = "The web filter was changed to a custom server, which may not block adult sites.",
            [(EventCategory.ProtectionReduced, EventDetail.TabBlockingOff)] = "Tab blocking was turned off in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.TabBlockingHours)] = "Tab blocking was set to fewer hours.",
            [(EventCategory.ProtectionReduced, EventDetail.ChromeIncognitoAllowed)] = "Incognito tabs were allowed in Chrome.",
            [(EventCategory.ProtectionReduced, EventDetail.AppUnblocked)] = "An app was unblocked.",
            [(EventCategory.ProtectionReduced, EventDetail.BrowsersUnblocked)] = "Unsupported browsers are no longer blocked, so incognito tabs in them stay open.",
            [(EventCategory.ProtectionReduced, EventDetail.AppBlockingOff)] = "App blocking had stopped, and was left off in the app.",
            [(EventCategory.ProtectionReduced, EventDetail.BlockHours)] = "A blocked app or website was set to be blocked for fewer hours.",
            [(EventCategory.ProtectionReduced, EventDetail.ActivityHistoryScheduled)] = "Activity history was set to record only during scheduled hours.",
            [(EventCategory.ProtectionReduced, EventDetail.ActivityHistoryOff)] = "Activity history was turned off.",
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
