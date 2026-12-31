using System;
using Constructs;

namespace KeepItBlocked.Infrastructure;

public record EnvironmentConfiguration
{
    /// <summary>The zone name for the domain in Route53. The API is served at api.{HostedZoneName}.</summary>
    /// <example>dev.myapp.com</example>
    public required string HostedZoneName { get; init; }

    /// <summary>Chooses the API's appsettings file.</summary>
    /// <example>Aws.Development</example>
    public required string DotnetEnvironmentName { get; init; }

    /// <summary>The domain that emails are sent from. It must be verified in SES.</summary>
    public required string EmailDomain { get; init; }

    /// <summary>Where CloudWatch alarms are sent.</summary>
    public required string CloudWatchAlarmEmail { get; init; }
}

public static class EnvironmentConfigurationFactory
{
    public static EnvironmentConfiguration GetEnvironmentConfiguration(Node node)
    {
        var environment = node.TryGetContext("environment") as string;

        return environment switch
        {
            "development" => new EnvironmentConfiguration
            {
                HostedZoneName = "dev.keepitblocked.com",
                DotnetEnvironmentName = "Aws.Development",
                EmailDomain = "keepitblocked.com",
                CloudWatchAlarmEmail = "smajenterprise@gmail.com"
            },
            "production" => new EnvironmentConfiguration
            {
                HostedZoneName = "prod.keepitblocked.com",
                DotnetEnvironmentName = "Aws.Production",
                EmailDomain = "keepitblocked.com",
                CloudWatchAlarmEmail = "smajenterprise@gmail.com"
            },
            _ => throw new ArgumentException("Pass --context environment=development or --context environment=production")
        };
    }
}
