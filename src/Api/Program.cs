using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Jobs;
using Microsoft.AspNetCore.Builder;

var builder = WebApplication.CreateBuilder(args);
builder.ConfigureConfiguration();
builder.ConfigureServices();

var app = builder.Build();
app.ConfigureRequestPipeline();


if (SilentDevicesLambda.IsRequested(app.Configuration))
{
    await SilentDevicesLambda.Run(app.Services);
    return;
}

await app.RunAsync();
