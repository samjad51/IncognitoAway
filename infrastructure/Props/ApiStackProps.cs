using Amazon.CDK;
using Amazon.CDK.AWS.ECR;
using Amazon.CDK.AWS.Route53;

namespace KeepItBlocked.Infrastructure.Props;

public class ApiStackProps : StackProps
{
    public required IHostedZone HostedZone { get; set; }
    public required IRepository EcrRepository { get; set; }
    public required EnvironmentConfiguration EnvironmentConfiguration { get; set; }
}
