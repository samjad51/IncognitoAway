using System;
using System.Threading;
using System.Threading.Tasks;
using Amazon.SQS;
using Amazon.SQS.Model;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Services;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Jobs;

/// <summary>
/// Emails partners about events when messages arrive from PartnerEventsQueueProxy. A message that fails is left in the queue,
/// which sends it again.
/// </summary>
public class ProtectionEventsNotifierBackgroundService : BackgroundService
{
    private static readonly TimeSpan RetryAfter = TimeSpan.FromSeconds(10);

    private readonly IAmazonSQS _sqsClient;
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly ILogger<ProtectionEventsNotifierBackgroundService> _logger;

    public ProtectionEventsNotifierBackgroundService(
        IAmazonSQS sqsClient,
        IServiceScopeFactory scopeFactory,
        IOptions<PartnerAlertsOptions> options,
        ILogger<ProtectionEventsNotifierBackgroundService> logger)
    {
        _sqsClient = sqsClient;
        _scopeFactory = scopeFactory;
        _options = options;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        while (!stoppingToken.IsCancellationRequested)
        {
            try
            {
                await ReceiveMessages(stoppingToken);
            }
            catch (Exception exception) when (!stoppingToken.IsCancellationRequested)
            {
                _logger.LogError(exception, "Couldn't read the partner events queue. Is ElasticMQ running?");
                await Task.Delay(RetryAfter, stoppingToken);
            }
        }
    }

    private async Task ReceiveMessages(CancellationToken stoppingToken)
    {
        var response = await _sqsClient.ReceiveMessageAsync(new ReceiveMessageRequest
        {
            QueueUrl = _options.Value.EventsQueueUrl,
            WaitTimeSeconds = 20
        }, stoppingToken);

        // The SDK returns null when there are no messages.
        foreach (var message in response.Messages ?? [])
        {
            await Process(message, stoppingToken);
        }
    }

    private async Task Process(Message message, CancellationToken stoppingToken)
    {
        try
        {
            using var scope = _scopeFactory.CreateScope();
            await scope.ServiceProvider.GetRequiredService<PartnerAlertsService>().NotifyDueEvents(message.Body);
        }
        catch (Exception exception)
        {
            _logger.LogError(exception, "Couldn't email a device's events");
            return;
        }

        await _sqsClient.DeleteMessageAsync(_options.Value.EventsQueueUrl, message.ReceiptHandle, stoppingToken);
    }
}
