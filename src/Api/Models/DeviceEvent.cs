using System;

namespace KeepItBlocked.Api.Models;

public class DeviceEvent
{
    public required string Id { get; set; }

    public required EventCategory Category { get; set; }

    public EventDetail? Detail { get; set; }
    
    public required string DeviceId { get; set; }
    public Device? Device { get; set; }

    public DateTimeOffset OccurredAt { get; set; }

    public int UtcOffsetMinutes { get; set; }

    public DateTimeOffset? NotifiedAt { get; set; }

    public DateTimeOffset CreatedAt { get; set; }

    public enum EventCategory
    {
        ProtectionStopped,
        ProtectionReduced,
        UnlockMethodChanged,
        UnlockCodeCreated,
        DeviceSilent
    }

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
