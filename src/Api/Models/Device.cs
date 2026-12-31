using System;

namespace KeepItBlocked.Api.Models;

/// <summary>A device that has registered. The partner's details are empty until it adds an accountability partner.</summary>
public class Device : BaseRecord
{
    /// <summary>The secret in the partner's links. Replaced with the partner, so the old partner's links stop working.</summary>
    public string? LinkToken { get; set; }

    public string? PartnerEmail { get; set; }

    /// <summary>The partner's account, if they have one.</summary>
    public string? PartnerUserId { get; set; }
    public User? PartnerUser { get; set; }

    /// <summary>The device user's name, shown to the partner.</summary>
    public string? Name { get; set; }

    public PartnerStatus Status { get; set; }
    public bool ConfirmationSent { get; set; }
    public DateTimeOffset LastSeenAt { get; set; }

    /// <summary>Whether the partner has been told about the current silence.</summary>
    public bool SilenceReported { get; set; }

    public enum PartnerStatus
    {
        /// <summary>The device has no partner.</summary>
        None,
        Pending,
        Confirmed,
        Stopped
    }
}
