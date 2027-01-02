using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Api.Configuration.Options;

public class PartnerAlertsOptions
{
    /// <summary>How long a device can go without checking in before its partner is emailed. The app checks in every 6 hours.</summary>
    public required int SilenceMinutes { get; set; } = 1440;

    /// <summary>How long to collect a device's events before emailing them together. SQS can't delay a message by more than 15 minutes.</summary>
    [Range(0, 14)]
    public required int GroupEventsMinutes { get; set; } = 5;

    /// <summary>The SQS queue that <see cref="Proxies.PartnerEventsQueueProxy"/> sends to. ElasticMQ's locally, and set by CDK on AWS.</summary>
    [Required]
    public required string EventsQueueUrl { get; set; }
}
