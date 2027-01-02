using System;
using System.Threading.Tasks;
using Amazon.SQS;
using Amazon.SQS.Model;
using KeepItBlocked.Api.Configuration.Options;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Proxies;

public interface IPartnerEventsQueueProxy
{
    Task Queue(string deviceId, TimeSpan delay);
}

public class PartnerEventsQueueProxy : IPartnerEventsQueueProxy
{
    private readonly IAmazonSQS _sqsClient;
    private readonly IOptions<PartnerAlertsOptions> _options;

    public PartnerEventsQueueProxy(IAmazonSQS sqsClient, IOptions<PartnerAlertsOptions> options)
    {
        _sqsClient = sqsClient;
        _options = options;
    }

    public async Task Queue(string deviceId, TimeSpan delay)
    {
        await _sqsClient.SendMessageAsync(new SendMessageRequest
        {
            QueueUrl = _options.Value.EventsQueueUrl,
            MessageBody = deviceId,
            DelaySeconds = (int)delay.TotalSeconds
        });
    }
}
