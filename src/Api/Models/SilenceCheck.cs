using System;

namespace KeepItBlocked.Api.Models;

/// <summary>When the check for silent devices last ran. There's one row.</summary>
public class SilenceCheck
{
    public const int SingleId = 1;

    public int Id { get; set; } = SingleId;
    public DateTimeOffset LastRunAt { get; set; }

    /// <summary>When the checks started, or started again after a gap. Silence before this may have been our own downtime.</summary>
    public DateTimeOffset RunningSince { get; set; }
}
