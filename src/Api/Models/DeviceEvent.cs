using System;

namespace KeepItBlocked.Api.Models;

/// <summary>Something that a device's partner has been emailed about.</summary>
public class DeviceEvent
{
    public const string DeviceSilentType = "DEVICE_SILENT";

    public required string DeviceId { get; set; }
    public Device? Device { get; set; }

    /// <summary>Unique for the device, which makes the IDs of the events it sends.</summary>
    public required string Id { get; set; }

    /// <summary>A type listed in PartnerEvent, or <see cref="DeviceSilentType"/>.</summary>
    public required string Type { get; set; }

    /// <example>WEB_FILTER</example>
    public string? Detail { get; set; }

    public DateTimeOffset OccurredAt { get; set; }
    public DateTimeOffset CreatedAt { get; set; }
}
