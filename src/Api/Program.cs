using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Data;
using KeepItBlocked.Api.Jobs;
using Microsoft.AspNetCore.Builder;

var builder = WebApplication.CreateBuilder(args);
builder.ConfigureConfiguration();
builder.ConfigureServices();

var app = builder.Build();
app.ConfigureRequestPipeline();

await new DbInitializer(app.Services).Initialize();

if (SilentPhonesLambda.IsRequested(app.Configuration))
{
    await SilentPhonesLambda.Run(app.Services);
    return;
}

await app.RunAsync();
