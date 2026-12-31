using System;

namespace KeepItBlocked.Api.Models;

/// <summary>One use of something that's limited, such as confirmation emails to an address.</summary>
public class RateLimitUse
{
    public long Id { get; set; }

    /// <summary>SHA-256 of what's limited.</summary>
    public required string Key { get; set; }

    public DateTimeOffset UsedAt { get; set; }
}
