using Amazon.CDK;
using Amazon.CDK.AWS.ECR;
using Amazon.CDK.AWS.Route53;
using Constructs;

namespace KeepItBlocked.Infrastructure.Stacks;

public sealed class SharedStack : Stack
{
    public IHostedZone HostedZone { get; }

    public Repository EcrRepository { get; }

    internal SharedStack(Construct scope, string id, EnvironmentConfiguration configuration, IStackProps? props = null) : base(scope, id, props)
    {
        HostedZone = Amazon.CDK.AWS.Route53.HostedZone.FromLookup(this, $"{Constants.AppName}-hosted-zone", new HostedZoneProviderProps
        {
            DomainName = configuration.HostedZoneName
        });
        EcrRepository = CreateEcrRepository();
    }

    private Repository CreateEcrRepository()
    {
        const string repositoryName = $"{Constants.AppName}-api-ecr-repository";

        return new Repository(this, repositoryName, new RepositoryProps
        {
            RepositoryName = repositoryName,
            RemovalPolicy = RemovalPolicy.DESTROY,
            LifecycleRules =
            [
                new LifecycleRule
                {
                    MaxImageCount = 5,
                    Description = "Keep last 5 images"
                }
            ]
        });
    }
}
