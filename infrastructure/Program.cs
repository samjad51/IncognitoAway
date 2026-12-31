using Amazon.CDK;
using KeepItBlocked.Infrastructure;
using KeepItBlocked.Infrastructure.Props;
using KeepItBlocked.Infrastructure.Stacks;

var env = new Environment
{
    Account = System.Environment.GetEnvironmentVariable("CDK_DEFAULT_ACCOUNT"),
    Region = Constants.Region
};

var app = new App();
var configuration = EnvironmentConfigurationFactory.GetEnvironmentConfiguration(app.Node);

var sharedStack = new SharedStack(app, $"{Constants.AppName}-shared-stack", configuration, new StackProps
{
    Env = env
});

_ = new LambdaApiStack(app, $"{Constants.AppName}-api-stack", new ApiStackProps
{
    Env = env,
    HostedZone = sharedStack.HostedZone,
    EcrRepository = sharedStack.EcrRepository,
    EnvironmentConfiguration = configuration
});

app.Synth();
