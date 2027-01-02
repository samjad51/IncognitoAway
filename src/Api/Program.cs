using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Jobs;
using Microsoft.AspNetCore.Builder;

var builder = WebApplication.CreateBuilder(args);
builder.ConfigureConfiguration();
builder.ConfigureServices();

var app = builder.Build();
app.ConfigureRequestPipeline();


if (UninstallNotifierLambda.IsRequested(app.Configuration))
{
    await UninstallNotifierLambda.Run(app.Services);
    return;
}

if (ProtectionEventsNotifierLambda.IsRequested(app.Configuration))
{
    await ProtectionEventsNotifierLambda.Run(app.Services);
    return;
}

await app.RunAsync();
