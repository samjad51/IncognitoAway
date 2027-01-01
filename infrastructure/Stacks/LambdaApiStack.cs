using System.Collections.Generic;
using Amazon.CDK;
using Amazon.CDK.AWS.APIGateway;
using Amazon.CDK.AWS.CertificateManager;
using Amazon.CDK.AWS.CloudWatch;
using Amazon.CDK.AWS.CloudWatch.Actions;
using Amazon.CDK.AWS.Events;
using Amazon.CDK.AWS.Events.Targets;
using Amazon.CDK.AWS.IAM;
using Amazon.CDK.AWS.Lambda;
using Amazon.CDK.AWS.Logs;
using Amazon.CDK.AWS.Route53;
using Amazon.CDK.AWS.SNS;
using Amazon.CDK.AWS.SNS.Subscriptions;
using Constructs;
using KeepItBlocked.Infrastructure.Props;
using ApiGatewayTarget = Amazon.CDK.AWS.Route53.Targets.ApiGateway;
using StageOptions = Amazon.CDK.AWS.APIGateway.StageOptions;
using LogGroupProps = Amazon.CDK.AWS.Logs.LogGroupProps;

namespace KeepItBlocked.Infrastructure.Stacks;

/// <summary>
/// The API and the scheduled check for silent devices, as two Lambda functions that run the same Docker image.
/// They aren't in a VPC, so they can reach the internet without a NAT gateway. The Postgres database is hosted elsewhere,
/// and must accept connections from the internet.
/// </summary>
public sealed class LambdaApiStack : Stack
{
    private readonly ApiStackProps _props;

    internal LambdaApiStack(Construct scope, string id, ApiStackProps props) : base(scope, id, props)
    {
        _props = props;

        var api = CreateFunction("lambda", "The Keep It Blocked API", Duration.Seconds(29));
        var blockingStatusNotifier = CreateFunction("blocking-status-notifier-lambda", "Emails partners of devices that have stopped checking in",
            Duration.Minutes(5), job: "BlockingStatusNotifier");

        _ = new Rule(this, ResourceName("blocking-status-notifier-schedule"), new RuleProps
        {
            RuleName = ResourceName("blocking-status-notifier-schedule"),
            Schedule = Schedule.Rate(Duration.Hours(6)),
            Targets = [new LambdaFunction(blockingStatusNotifier)]
        });

        CreateApiGateway(api);
        CreateAlarms(api, blockingStatusNotifier);
    }

    /// <param name="name">Added to the end of the function's name.</param>
    /// <param name="description">What the function does.</param>
    /// <param name="timeout">How long one run can take.</param>
    /// <param name="job">What the image runs instead of the API.</param>
    private DockerImageFunction CreateFunction(string name, string description, Duration timeout, string? job = null)
    {
        var environment = new Dictionary<string, string>
        {
            ["ASPNETCORE_ENVIRONMENT"] = _props.EnvironmentConfiguration.DotnetEnvironmentName
        };

        if (job != null)
        {
            environment["LambdaJob"] = job;
        }

        var function = new DockerImageFunction(this, ResourceName(name), new DockerImageFunctionProps
        {
            FunctionName = ResourceName(name),
            Description = description,
            Code = DockerImageCode.FromEcr(_props.EcrRepository, new EcrImageCodeProps { TagOrDigest = "latest" }),
            Architecture = Architecture.ARM_64,
            MemorySize = 1024,
            Timeout = timeout,
            Environment = environment,
            Tracing = Tracing.ACTIVE,
            LogGroup = new LogGroup(this, ResourceName($"{name}-log-group"), new LogGroupProps
            {
                LogGroupName = ResourceName($"{name}-log-group"),
                Retention = RetentionDays.ONE_MONTH,
                RemovalPolicy = RemovalPolicy.DESTROY
            })
        });

        function.AddToRolePolicy(new PolicyStatement(new PolicyStatementProps
        {
            Actions = ["ssm:GetParametersByPath"],
            Resources =
            [
                FormatArn(new ArnComponents { Service = "ssm", Resource = "parameter", ResourceName = Constants.AppName }),
                FormatArn(new ArnComponents { Service = "ssm", Resource = "parameter", ResourceName = $"{Constants.AppName}/*" })
            ]
        }));

        function.AddToRolePolicy(new PolicyStatement(new PolicyStatementProps
        {
            Actions = ["ses:SendEmail"],
            Resources =
            [
                FormatArn(new ArnComponents
                {
                    Service = "ses",
                    Resource = "identity",
                    ResourceName = _props.EnvironmentConfiguration.EmailDomain
                })
            ]
        }));

        return function;
    }

    private void CreateApiGateway(IFunction target)
    {
        var host = $"api.{_props.HostedZone.ZoneName}";

        var certificate = new Certificate(this, ResourceName("cert"), new CertificateProps
        {
            DomainName = host,
            CertificateName = ResourceName("cert"),
            Validation = CertificateValidation.FromDns(_props.HostedZone)
        });

        var restApi = new LambdaRestApi(this, ResourceName("rest-api"), new LambdaRestApiProps
        {
            RestApiName = ResourceName("rest-api"),
            Handler = target,
            DisableExecuteApiEndpoint = true,
            CloudWatchRole = true,
            DomainName = new DomainNameOptions
            {
                DomainName = host,
                Certificate = certificate
            },
            DeployOptions = new StageOptions
            {
                StageName = "prod",
                TracingEnabled = true,
                ThrottlingRateLimit = 50,
                ThrottlingBurstLimit = 100,
                AccessLogDestination = new LogGroupLogDestination(new LogGroup(this, ResourceName("access-logs"), new LogGroupProps
                {
                    LogGroupName = ResourceName("access-logs"),
                    Retention = RetentionDays.ONE_MONTH,
                    RemovalPolicy = RemovalPolicy.DESTROY
                })),
                AccessLogFormat = AccessLogFormat.JsonWithStandardFields()
            }
        });

        _ = new ARecord(this, ResourceName("a-record"), new ARecordProps
        {
            Zone = _props.HostedZone,
            RecordName = host,
            Target = RecordTarget.FromAlias(new ApiGatewayTarget(restApi))
        });

        _ = new CfnOutput(this, "ApiUrl", new CfnOutputProps { Value = $"https://{host}" });
    }

    private void CreateAlarms(IFunction api, IFunction blockingStatusNotifier)
    {
        var topic = new Topic(this, ResourceName("alarms-topic"), new TopicProps
        {
            TopicName = ResourceName("alarms-topic")
        });
        topic.AddSubscription(new EmailSubscription(_props.EnvironmentConfiguration.CloudWatchAlarmEmail));

        // The API handles its own exceptions, so failed requests show in its logs and not in the function's error count.
        AddAlarm("api-errors-alarm", "The API logged an error, so check its logs", topic, ErrorLogMetric("api-errors", api));
        AddAlarm("blocking-status-notifier-errors-alarm", "Couldn't tell a partner about a silent device, so check the logs", topic,
            ErrorLogMetric("blocking-status-notifier-errors", blockingStatusNotifier));
        AddAlarm("blocking-status-notifier-failed-alarm", "The check for silent devices failed or timed out", topic,
            blockingStatusNotifier.MetricErrors(new MetricOptions { Period = Duration.Minutes(15) }));

        // Without checks, partners aren't told when the app is uninstalled.
        var notRunning = new Alarm(this, ResourceName("blocking-status-notifier-not-running-alarm"), new AlarmProps
        {
            AlarmName = ResourceName("blocking-status-notifier-not-running-alarm"),
            AlarmDescription = "The check for silent devices hasn't run for 12 hours",
            Metric = blockingStatusNotifier.MetricInvocations(new MetricOptions { Period = Duration.Hours(12) }),
            Threshold = 1,
            ComparisonOperator = ComparisonOperator.LESS_THAN_THRESHOLD,
            EvaluationPeriods = 1,
            TreatMissingData = TreatMissingData.BREACHING
        });
        notRunning.AddAlarmAction(new SnsAction(topic));
    }

    private void AddAlarm(string name, string description, ITopic topic, IMetric metric)
    {
        var alarm = new Alarm(this, ResourceName(name), new AlarmProps
        {
            AlarmName = ResourceName(name),
            AlarmDescription = description,
            Metric = metric,
            Threshold = 1,
            ComparisonOperator = ComparisonOperator.GREATER_THAN_OR_EQUAL_TO_THRESHOLD,
            EvaluationPeriods = 1,
            TreatMissingData = TreatMissingData.NOT_BREACHING
        });
        alarm.AddAlarmAction(new SnsAction(topic));
    }

    /// <summary>Counts errors in the function's JSON console logs.</summary>
    private Metric ErrorLogMetric(string name, IFunction function)
    {
        var filter = new MetricFilter(this, ResourceName($"{name}-filter"), new MetricFilterProps
        {
            LogGroup = ((Function)function).LogGroup,
            FilterPattern = FilterPattern.Any(
                FilterPattern.StringValue("$.LogLevel", "=", "Error"),
                FilterPattern.StringValue("$.LogLevel", "=", "Critical")),
            MetricNamespace = Constants.AppName,
            MetricName = name,
            MetricValue = "1"
        });

        return filter.Metric(new MetricOptions { Statistic = "Sum", Period = Duration.Minutes(5) });
    }

    private static string ResourceName(string name)
    {
        return $"{Constants.AppName}-api-{name}";
    }
}
