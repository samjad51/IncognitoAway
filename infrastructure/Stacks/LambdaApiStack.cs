using System.Collections.Generic;
using Amazon.CDK;
using Amazon.CDK.AWS.Apigatewayv2;
using Amazon.CDK.AWS.CertificateManager;
using Amazon.CDK.AWS.CloudWatch;
using Amazon.CDK.AWS.CloudWatch.Actions;
using Amazon.CDK.AWS.Events;
using Amazon.CDK.AWS.Events.Targets;
using Amazon.CDK.AWS.IAM;
using Amazon.CDK.AWS.Lambda;
using Amazon.CDK.AWS.Lambda.EventSources;
using Amazon.CDK.AWS.Logs;
using Amazon.CDK.AWS.Route53;
using Amazon.CDK.AWS.Route53.Targets;
using Amazon.CDK.AWS.SNS;
using Amazon.CDK.AWS.SNS.Subscriptions;
using Amazon.CDK.AWS.SQS;
using Amazon.CDK.AWS.SSM;
using Amazon.CDK.AwsApigatewayv2Authorizers;
using Amazon.CDK.AwsApigatewayv2Integrations;
using Constructs;
using KeepItBlocked.Infrastructure.Props;
using LogGroupProps = Amazon.CDK.AWS.Logs.LogGroupProps;

namespace KeepItBlocked.Infrastructure.Stacks;

/// <summary>
/// The API, the scheduled check for silent devices and the emails about events, as three Lambda functions that run the same Docker image.
/// The Postgres database is hosted elsewhere, and must accept connections from the internet.
/// </summary>
public sealed class LambdaApiStack : Stack
{
    private static readonly Duration PartnerEventsNotifierTimeout = Duration.Seconds(30);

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

        var partnerEventsNotifier = CreateFunction(
            "partner-events-notifier-lambda", 
            "Emails partners about events on a device",
            PartnerEventsNotifierTimeout, 
            job: "PartnerEventsNotifier");
        
        var queue = CreatePartnerEventsQueue(api, partnerEventsNotifier);

        foreach (var function in new[] { api, blockingStatusNotifier, partnerEventsNotifier })
        {
            function.AddEnvironment("PartnerAlertsOptions__EventsQueueUrl", queue.QueueUrl);
        }

        CreateApiGateway(api);
        CreateAlarms(api, blockingStatusNotifier, partnerEventsNotifier, queue.DeadLetterQueue!.Queue);
    }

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
            // In the SES sandbox, recipients' addresses are checked as identities too.
            Resources = [FormatArn(new ArnComponents { Service = "ses", Resource = "identity", ResourceName = "*" })],
            Conditions = new Dictionary<string, object>
            {
                ["StringLike"] = new Dictionary<string, object>
                {
                    ["ses:FromAddress"] = $"*@{_props.EnvironmentConfiguration.EmailDomain}"
                }
            }
        }));

        return function;
    }

    /// <summary>Lets <paramref name="sender"/> queue messages that start <paramref name="receiver"/>.</summary>
    private Queue CreatePartnerEventsQueue(Function sender, IFunction receiver)
    {
        var failed = new Queue(this, ResourceName("partner-events-failed-queue"), new QueueProps
        {
            QueueName = ResourceName("partner-events-failed-queue"),
            RetentionPeriod = Duration.Days(14),
            EnforceSSL = true
        });

        var queue = new Queue(this, ResourceName("partner-events-queue"), new QueueProps
        {
            QueueName = ResourceName("partner-events-queue"),
            // AWS recommends at least 6 times the function's timeout.
            VisibilityTimeout = Duration.Seconds(PartnerEventsNotifierTimeout.ToSeconds() * 6),
            DeadLetterQueue = new DeadLetterQueue { Queue = failed, MaxReceiveCount = 5 },
            EnforceSSL = true
        });

        queue.GrantSendMessages(sender);
        receiver.AddEventSource(new SqsEventSource(queue, new SqsEventSourceProps { BatchSize = 1 }));

        return queue;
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

        var domainName = new DomainName(this, ResourceName("domain-name"), new DomainNameProps
        {
            DomainName = host,
            Certificate = certificate
        });

        var httpApi = new HttpApi(this, ResourceName("http-api"), new HttpApiProps
        {
            ApiName = ResourceName("http-api"),
            DefaultIntegration = new HttpLambdaIntegration(ResourceName("lambda-integration"), target),
            DefaultAuthorizer = CreateApiKeyAuthorizer(),
            DisableExecuteApiEndpoint = true,
            CreateDefaultStage = false
        });

        var stage = new HttpStage(this, ResourceName("default-stage"), new HttpStageProps
        {
            HttpApi = httpApi,
            StageName = "$default",
            AutoDeploy = true,
            DomainMapping = new DomainMappingOptions { DomainName = domainName },
            Throttle = new ThrottleSettings { RateLimit = 50, BurstLimit = 100 }
        });

        var accessLogs = new LogGroup(this, ResourceName("access-logs"), new LogGroupProps
        {
            LogGroupName = ResourceName("access-logs"),
            Retention = RetentionDays.ONE_MONTH,
            RemovalPolicy = RemovalPolicy.DESTROY
        });

        ((CfnStage)stage.Node.DefaultChild!).AccessLogSettings = new CfnStage.AccessLogSettingsProperty
        {
            DestinationArn = accessLogs.LogGroupArn,
            Format = """{"requestId":"$context.requestId","ip":"$context.identity.sourceIp","requestTime":"$context.requestTime","httpMethod":"$context.httpMethod","path":"$context.path","status":"$context.status","protocol":"$context.protocol","responseLength":"$context.responseLength","integrationError":"$context.integrationErrorMessage","authorizerError":"$context.authorizer.error"}"""
        };

        _ = new ARecord(this, ResourceName("a-record"), new ARecordProps
        {
            Zone = _props.HostedZone,
            RecordName = host,
            Target = RecordTarget.FromAlias(new ApiGatewayv2DomainProperties(
                domainName.RegionalDomainName,
                domainName.RegionalHostedZoneId))
        });

        _ = new CfnOutput(this, "ApiUrl", new CfnOutputProps { Value = $"https://{host}" });
    }

    /// <summary>
    /// Only lets requests through if their X-API-Key header matches the /keep-it-blocked/x-api-key parameter, which is read
    /// when the stack is deployed. API Gateway answers 401 if the header is missing and 403 if it's wrong.
    /// </summary>
    private HttpLambdaAuthorizer CreateApiKeyAuthorizer()
    {
        var apiKey = StringParameter.FromStringParameterName(this, ResourceName("x-api-key-param"), $"/{Constants.AppName}/x-api-key");

        var function = new Function(this, ResourceName("api-key-authorizer-lambda"), new FunctionProps
        {
            FunctionName = ResourceName("api-key-authorizer-lambda"),
            Description = "Checks the X-API-Key header of requests to the Keep It Blocked API",
            Runtime = Runtime.NODEJS_24_X,
            Architecture = Architecture.ARM_64,
            Handler = "index.handler",
            Code = Code.FromInline(
                """
                exports.handler = async (event) => ({
                    isAuthorized: event.headers?.['x-api-key'] === process.env.API_KEY,
                });
                """),
            Timeout = Duration.Seconds(5),
            Environment = new Dictionary<string, string> { ["API_KEY"] = apiKey.StringValue },
            LogGroup = new LogGroup(this, ResourceName("api-key-authorizer-lambda-log-group"), new LogGroupProps
            {
                LogGroupName = ResourceName("api-key-authorizer-lambda-log-group"),
                Retention = RetentionDays.ONE_MONTH,
                RemovalPolicy = RemovalPolicy.DESTROY
            })
        });

        return new HttpLambdaAuthorizer(ResourceName("api-key-authorizer"), function, new HttpLambdaAuthorizerProps
        {
            AuthorizerName = ResourceName("api-key-authorizer"),
            ResponseTypes = [HttpLambdaResponseType.SIMPLE],
            IdentitySource = ["$request.header.X-API-Key"]
        });
    }

    private void CreateAlarms(IFunction api, IFunction blockingStatusNotifier, IFunction partnerEventsNotifier, IQueue failedPartnerEvents)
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

        AddAlarm("partner-events-notifier-errors-alarm", "Couldn't email a partner about events, so check the logs", topic,
            partnerEventsNotifier.MetricErrors());
        AddAlarm("partner-events-failed-alarm", "Emailing a partner about events failed 5 times. The next check for silent devices tries again", topic,
            failedPartnerEvents.MetricApproximateNumberOfMessagesVisible());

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
