using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using static KeepItBlocked.Api.EmailTemplates.Email;

namespace KeepItBlocked.Api.EmailTemplates;

/// <param name="To">The partner's address.</param>
/// <param name="Name">The phone user's name.</param>
/// <param name="Link">The partner's page for accepting or stopping alerts.</param>
public record PartnerRecipient(string To, string Name, string Link);

/// <param name="Description">What happened on the device.</param>
/// <param name="At">When it happened, in the device's time zone.</param>
public record PartnerNotification(string Description, DateTimeOffset At);

public static class PartnerAlertEmails
{
    private const string StopLabel = "Stop these emails";

    public static Email Confirmation(PartnerRecipient recipient)
    {
        var name = recipient.Name;
        return Build(recipient.To, $"Get alerts about {name}'s phone?",
        [
            $"Keep It Blocked is set up on {name}'s phone to block adult content, and your address was added to get alerts about it.",
            "If you agree, we'll email you when protection on the phone stops working or is turned off, or when the app stops checking in.",
            "If you don't know them or don't want this, ignore this email. You won't get alerts unless you accept.",
            Part.Link("Accept or decline", recipient.Link)
        ]);
    }

    public static Email Events(PartnerRecipient recipient, IEnumerable<PartnerNotification> notifications)
    {
        var lines = notifications
            .OrderBy(x => x.At)
            .Select(x => $"{x.At.ToString("d MMM yyyy, h:mm tt", CultureInfo.InvariantCulture)}: {x.Description}")
            .ToList();

        return Build(recipient.To, $"Protection update for {recipient.Name}'s phone",
        [
            $"This happened on {recipient.Name}'s phone:",
            Part.List(lines),
            "Times are from the phone's time zone.",
            Part.Link(StopLabel, recipient.Link)
        ]);
    }

    public static Email Silence(PartnerRecipient recipient, int silentHours)
    {
        var duration = silentHours == 1 ? "an hour" : $"{silentHours} hours";
        return Build(recipient.To, $"{recipient.Name}'s phone has stopped checking in",
        [
            $"Keep It Blocked on {recipient.Name}'s phone hasn't checked in for {duration}.",
            "The app may have been uninstalled or stopped. The phone could also be switched off, offline or saving battery, so ask them before assuming anything.",
            "We won't email you about this again unless the phone checks in and then stops.",
            Part.Link(StopLabel, recipient.Link)
        ]);
    }

    /// <summary>For a partner who has been removed or replaced.</summary>
    public static Email Removed(string to, string name)
    {
        return Build(to, $"You won't get any more alerts about {name}'s phone",
        [
            $"Your address was removed or replaced in Keep It Blocked on {name}'s phone."
        ]);
    }
}
