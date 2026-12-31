using System.Collections.Generic;
using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Dtos.PartnerAlerts;

/// <summary>What a device sends when it checks in.</summary>
public class SyncDeviceRequest
{
    /// <summary>Empty if the partner was removed.</summary>
    [Required(AllowEmptyStrings = true)]
    [MaxLength(EmailFormat.MaxLength)]
    [RegularExpression(EmailFormat.Pattern)]
    public required string PartnerEmail { get; set; }

    /// <summary>The device user's name, shown to the partner. Only used with a partner.</summary>
    public string? Name { get; set; }

    public IReadOnlyList<Event> Events { get; set; } = [];

    public int UtcOffsetMinutes { get; set; }

    public class Event
    {
        /// <summary>Made by the device, so that an event sent twice is only emailed once.</summary>
        public required string Id { get; set; }

        /// <example>PROTECTION_REDUCED</example>
        public required string Type { get; set; }

        /// <example>WEB_FILTER</example>
        public required string Detail { get; set; }

        /// <summary>Unix time in milliseconds.</summary>
        public required long At { get; set; }
    }
}

public class SyncDeviceResponse
{
    public required PartnerAlertStatus Status { get; set; }
}
