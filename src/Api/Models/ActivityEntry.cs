using System;

namespace KeepItBlocked.Api.Models;

/// <summary>Something recorded in a device's Activity history, encrypted by the device.</summary>
public class ActivityEntry
{
    public required string DeviceId { get; set; }
    public ActivityHistory? ActivityHistory { get; set; }

    public required string Id { get; set; }

    public required string Ciphertext { get; set; }

    public DateTimeOffset CreatedAt { get; set; }
}
