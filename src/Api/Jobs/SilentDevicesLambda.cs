using System;
using System.IO;
using System.Threading.Tasks;
using Amazon.Lambda.RuntimeSupport;
using KeepItBlocked.Api.Services;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;

namespace KeepItBlocked.Api.Jobs;

/// <summary>
/// Runs the check for silent devices as its own Lambda function, started by a schedule. It uses the same image as the API,
/// with the LambdaJob environment variable set.
/// </summary>
public static class SilentDevicesLambda
{
    public const string JobName = "CheckSilentDevices";

    public static bool IsRequested(IConfiguration configuration)
    {
        return configuration["LambdaJob"] == JobName;
    }

    public static async Task Run(IServiceProvider services)
    {
        using var bootstrap = LambdaBootstrapBuilder.Create(async (Stream _) =>
        {
            using var scope = services.CreateScope();
            await scope.ServiceProvider.GetRequiredService<SilentDevicesService>().Check();
        }).Build();

        await bootstrap.RunAsync();
    }
}
