using System;

namespace KeepItBlocked.Api.Models;

/// <summary>Lets a device's encrypted activity be viewed on the website with the app password.</summary>
public class ActivityHistory
{
    public required string DeviceId { get; set; }
    public Device? Device { get; set; }

    public required int Iterations { get; set; }

    /// <summary>Who is emailed the link.</summary>
    public required string PartnerEmail { get; set; }

    /// <summary>In the token of links that work. Replaced with the partner.</summary>
    public required string LinkId { get; set; }

    public DateTimeOffset CreatedAt { get; set; }
    public DateTimeOffset UpdatedAt { get; set; }
}
