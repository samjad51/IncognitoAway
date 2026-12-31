using System;
using System.Collections.Generic;

namespace KeepItBlocked.Api.Models;

/// <summary>A phone that has an accountability partner.</summary>
public class Phone : BaseRecord
{
    /// <summary>SHA-256 of the phone's token. The token itself is never stored.</summary>
    public required string TokenHash { get; set; }

    /// <summary>The secret in the partner's links. Replaced with the partner, so the old partner's links stop working.</summary>
    public required string LinkToken { get; set; }

    public required string PartnerEmail { get; set; }

    /// <summary>The phone user's name, shown to the partner.</summary>
    public required string Name { get; set; }

    public PartnerStatus Status { get; set; }
    public bool ConfirmationSent { get; set; }
    public DateTimeOffset LastSeenAt { get; set; }

    /// <summary>Whether the partner has been told about the current silence.</summary>
    public bool SilenceReported { get; set; }

    /// <summary>Events already emailed, newest last.</summary>
    public List<string> SentEventIds { get; set; } = [];

    public enum PartnerStatus
    {
        Pending,
        Confirmed,
        Stopped
    }
}
