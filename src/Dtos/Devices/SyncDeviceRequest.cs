using System;
using System.Collections.Generic;

namespace KeepItBlocked.Dtos.Devices;

public class SyncDeviceRequest
{
    public IReadOnlyList<Event> Events { get; set; } = [];

    public class Event
    {
        /// <summary>Made by the device, so that an event sent twice is only emailed once.</summary>
        public required Guid Id { get; set; }

        public required EventCategory Category { get; set; }
        public required EventDetail Detail { get; set; }

        /// <summary>When it happened, in the device's time zone.</summary>
        public required DateTimeOffset At { get; set; }
    }

    /// <summary>Must match PartnerEvent.kt in the app, and have the same order as DeviceEvent.EventCategory.</summary>
    public enum EventCategory
    {
        ProtectionStopped,
        ProtectionReduced,
        UnlockMethodChanged,
        UnlockCodeCreated
    }

    /// <summary>Must match PartnerEvent.kt in the app, and have the same order as DeviceEvent.EventDetail.</summary>
    public enum EventDetail
    {
        NotificationAccess,
        BrowserSilenced,
        WebFilterStopped,
        AppBlockingStopped,
        StrictIncomplete,
        TabBlocking,
        WebFilter,
        FilterType,
        AppBlocking,
        Strict,
        ActivityHistory,
        Alerts,
        Password,
        Delay,
        Partner,
        PasswordRemoved,
        WebFilterOff,
        SiteUnblocked,
        RedditMediaShown,
        XMediaShown,
        SafeSearchOff,
        FilterAdult,
        FilterAdultAds,
        FilterAdultAdsDrugs,
        FilterAdultMixed,
        FilterAdultBackup,
        FilterCustom,
        TabBlockingOff,
        TabBlockingHours,
        ChromeIncognitoAllowed,
        AppUnblocked,
        AppBlockingOff,
        ActivityHistoryScheduled,
        ActivityHistoryOff,
        UninstallProtection,
        YouTubeRestrictedOff,
        BrowserDnsUnblocked,
        BlockHours,
        BrowsersUnblocked
    }
}
