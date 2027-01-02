using System;
using System.IO;
using System.Text.Json;
using System.Text.Json.Serialization;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Middlewares;
using KeepItBlocked.Dtos;
using Microsoft.AspNetCore.Builder;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;

namespace KeepItBlocked.Api.Configuration;

public static class HostingExtensions
{
    /// <summary>
    /// On AWS, adds every SSM parameter under /keep-it-blocked. For example,
    /// /keep-it-blocked/ConnectionStrings/Postgres becomes ConnectionStrings:Postgres.
    /// </summary>
    public static WebApplicationBuilder ConfigureConfiguration(this WebApplicationBuilder builder)
    {
        if (builder.Environment.IsAws())
        {
            builder.Configuration.AddSystemsManager("/keep-it-blocked");
        }

        if (!builder.Environment.IsAws())
        {
            // Environment variables override user secrets.
            builder.Configuration
                .AddUserSecrets<Program>()
                .AddEnvironmentVariables();
        }

        return builder;
    }

    public static WebApplicationBuilder ConfigureServices(this WebApplicationBuilder builder)
    {
        var services = builder.Services;

        services
            .AddControllers()
            .AddJsonOptions(options =>
            {
                options.JsonSerializerOptions.Converters.Add(new JsonStringEnumConverter(JsonNamingPolicy.CamelCase, allowIntegerValues: false));
                options.JsonSerializerOptions.DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull;
            });

        services
            .RegisterOptions(builder.Configuration)
            .RegisterApplicationServices(builder.Environment)
            .RegisterRepositories()
            .RegisterIdentity()
            .RegisterAuthentication()
            .RegisterMailProxy(builder.Configuration, builder.Environment)
            .RegisterPartnerEventsQueueProxy(builder.Environment)
            .ConfigureDatabase(builder.Configuration)
            .ConfigureOpenTelemetry(builder.Configuration)
            .AddHealthChecks();

        // Does nothing outside Lambda.
        services.AddAWSLambdaHosting(LambdaEventSource.HttpApi);

        services.AddSwaggerGen(options =>
        {
            var xmlFilename = $"{typeof(ErrorResponse).Assembly.GetName().Name}.xml";
            options.IncludeXmlComments(Path.Combine(AppContext.BaseDirectory, xmlFilename));
        });

        return builder;
    }

    public static WebApplication ConfigureRequestPipeline(this WebApplication app)
    {
        app.UseMiddleware<ExceptionHandlerMiddleware>();

        if (!app.Environment.IsProd())
        {
            app.UseSwagger();
            app.UseSwaggerUI();
        }

        app.UseAuthentication();
        app.UseAuthorization();
        app.MapControllers();
        app.MapHealthChecks("/health/live");

        return app;
    }
}
