using System;
using System.Threading.Tasks;
using Amazon.Lambda.RuntimeSupport;
using Amazon.Lambda.Serialization.SystemTextJson;
using Amazon.Lambda.SQSEvents;
using KeepItBlocked.Api.Services;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;

namespace KeepItBlocked.Api.Jobs;

/// <summary>
/// Emails partners about events as its own Lambda function, started by messages from PartnerEventsQueueProxy. It uses the
/// same image as the API, with the LambdaJob environment variable set. SQS sends a message again if this throws.
/// </summary>
public static class ProtectionEventsNotifierLambda
{
    public const string JobName = "ProtectionEventsNotifier";

    public static bool IsRequested(IConfiguration configuration)
    {
        return configuration["LambdaJob"] == JobName;
    }

    public static async Task Run(IServiceProvider services)
    {
        using var bootstrap = LambdaBootstrapBuilder.Create<SQSEvent>(async sqsEvent =>
        {
            foreach (var message in sqsEvent.Records)
            {
                using var scope = services.CreateScope();
                await scope.ServiceProvider.GetRequiredService<PartnerAlertsService>().NotifyDueEvents(message.Body);
            }
        }, new DefaultLambdaJsonSerializer()).Build();

        await bootstrap.RunAsync();
    }
}
