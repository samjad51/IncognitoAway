using System;

namespace KeepItBlocked.Api.Models;

public class Device : BaseRecord
{
    public string? Name { get; set; }
    public DateTimeOffset LastSeenAt { get; set; }
    public Partner? Partner { get; set; }
}
