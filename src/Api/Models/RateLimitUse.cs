using System;

namespace KeepItBlocked.Api.Models;

public class RateLimitUse
{
    public long Id { get; set; }

    /// <summary>SHA-256 of what's limited.</summary>
    public required string Key { get; set; }

    public DateTimeOffset UsedAt { get; set; }
}
