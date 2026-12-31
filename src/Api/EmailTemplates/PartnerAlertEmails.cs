using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using KeepItBlocked.Api.Services;
using static KeepItBlocked.Api.EmailTemplates.Email;

namespace KeepItBlocked.Api.EmailTemplates;

/// <param name="To">The partner's address.</param>
/// <param name="Name">The phone user's name.</param>
/// <param name="Link">The partner's page for accepting or stopping alerts.</param>
public record PartnerRecipient(string To, string Name, string Link);

public static class PartnerAlertEmails
{
    private const string StopLabel = "Stop these emails";

    public static Email Confirmation(PartnerRecipient recipient)
    {
        var name = recipient.Name;
        return Build(recipient.To, $"{name} wants you as their accountability partner",
        [
            $"{name} uses Keep It Blocked to block adult content on a phone, and entered your address as their accountability partner.",
            "If you agree, we'll email you when protection on the phone stops working or is turned off, or when the app stops checking in.",
            "If you don't know them or don't want this, ignore this email. You won't get alerts unless you accept.",
            Part.Link("Accept or decline", recipient.Link)
        ]);
    }

    public static Email Events(PartnerRecipient recipient, IEnumerable<PartnerEvent> events, TimeSpan utcOffset)
    {
        var lines = events
            .OrderBy(x => x.At)
            .Select(x => $"{x.At.ToOffset(utcOffset).ToString("d MMM yyyy, h:mm tt", CultureInfo.InvariantCulture)}: {x.Description}")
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
        return Build(to, $"You're no longer {name}'s accountability partner",
        [
            $"Your address was removed or replaced in Keep It Blocked on {name}'s phone.",
            "You won't get any more alerts about it."
        ]);
    }
}
