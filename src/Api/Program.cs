using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Jobs;
using Microsoft.AspNetCore.Builder;

var builder = WebApplication.CreateBuilder(args);
builder.ConfigureConfiguration();
builder.ConfigureServices();

var app = builder.Build();
app.ConfigureRequestPipeline();


if (BlockingStatusNotifierLambda.IsRequested(app.Configuration))
{
    await BlockingStatusNotifierLambda.Run(app.Services);
    return;
}

if (PartnerEventsNotifierLambda.IsRequested(app.Configuration))
{
    await PartnerEventsNotifierLambda.Run(app.Services);
    return;
}

await app.RunAsync();
