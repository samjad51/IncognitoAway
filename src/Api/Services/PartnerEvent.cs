using System;
using System.Collections.Generic;
using System.Linq;
using System.Text.RegularExpressions;
using KeepItBlocked.Dtos.PartnerAlerts;

namespace KeepItBlocked.Api.Services;

/// <summary>Something that happened on a device, described for its partner.</summary>
public partial record PartnerEvent(string Id, string Type, string Detail, string Description, DateTimeOffset At)
{
    private const int MaxEvents = 50;

    // The Android app sends these names (PartnerEvent.kt), so change them together. They're a fixed list, so the emails
    // can't be used to send someone's own text, and no site or app names are shared.
    private static readonly IReadOnlyDictionary<(string Type, string Detail), string> Descriptions =
        new Dictionary<(string, string), string>
        {
            [("PROTECTION_STOPPED", "NOTIFICATION_ACCESS")] = "Tab blocking stopped working, because notification access is off.",
            [("PROTECTION_STOPPED", "BROWSER_SILENCED")] = "Tab blocking stopped working in a browser, because its notifications are off.",
            [("PROTECTION_STOPPED", "WEB_FILTER_STOPPED")] = "The web filter stopped.",
            [("PROTECTION_STOPPED", "APP_BLOCKING_STOPPED")] = "App blocking stopped, because accessibility access is off.",
            [("PROTECTION_STOPPED", "STRICT_INCOMPLETE")] = "Some Strict protections are off.",
            [("PROTECTION_REDUCED", "TAB_BLOCKING")] = "Tab blocking was turned off or reduced in the app.",
            [("PROTECTION_REDUCED", "WEB_FILTER")] = "The web filter was turned off or reduced in the app.",
            [("PROTECTION_REDUCED", "FILTER_TYPE")] = "The web filter was changed to a different type.",
            [("PROTECTION_REDUCED", "APP_BLOCKING")] = "App blocking was turned off or reduced in the app.",
            [("PROTECTION_REDUCED", "STRICT")] = "Strict protection was removed.",
            [("PROTECTION_REDUCED", "ACTIVITY_HISTORY")] = "Activity history was set to record less.",
            [("PROTECTION_REDUCED", "ALERTS")] = "Protection alerts on the phone were turned off. You'll still get these emails.",
            [("UNLOCK_METHOD_CHANGED", "PASSWORD")] = "Turning off protection now needs the app password, if one is set.",
            [("UNLOCK_METHOD_CHANGED", "DELAY")] = "Turning off protection now needs an unlock code: one made 3 days earlier, or one from the accountability partner.",
            [("UNLOCK_METHOD_CHANGED", "PARTNER")] = "Turning off protection now needs an unlock code from the accountability partner.",
            [("UNLOCK_METHOD_CHANGED", "PASSWORD_REMOVED")] = "The app password was removed.",
            [("UNLOCK_CODE_CREATED", "DELAY")] = "An unlock code was created on the phone. It can be used to turn off protection in 3 days."
        };

    [GeneratedRegex(@"^[A-Za-z0-9-]{8,64}\z")]
    private static partial Regex IdPattern();

    /// <summary>
    /// The events in a request. Unknown ones are skipped, because the device would keep sending them if they were refused.
    /// Times are kept between <paramref name="earliest"/> and <paramref name="latest"/>, as a device's clock can be wrong.
    /// </summary>
    public static IReadOnlyList<PartnerEvent> Parse(
        IEnumerable<SyncDeviceRequest.Event> events,
        DateTimeOffset earliest,
        DateTimeOffset latest)
    {
        return events
            .Take(MaxEvents)
            .Where(x => IdPattern().IsMatch(x.Id) && Descriptions.ContainsKey((x.Type, x.Detail)))
            .Select(x => new PartnerEvent(
                x.Id,
                x.Type,
                x.Detail,
                Descriptions[(x.Type, x.Detail)],
                DateTimeOffset.FromUnixTimeMilliseconds(
                    Math.Clamp(x.At, earliest.ToUnixTimeMilliseconds(), latest.ToUnixTimeMilliseconds()))))
            .ToList();
    }
}
