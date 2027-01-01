using System;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using OpenTelemetry;
using OpenTelemetry.Exporter;
using OpenTelemetry.Logs;
using OpenTelemetry.Metrics;
using OpenTelemetry.Resources;
using OpenTelemetry.Trace;

namespace KeepItBlocked.Api.Configuration;

public static class TelemetryConfiguration
{
    private const string ServiceName = "keep-it-blocked-api";
    private const string RiderExporterName = "rider";
    private const string AspireDashboardExporterName = "aspire-dashboard";

    /// <summary>
    /// Sends logs, traces and metrics to the endpoint in OTEL_EXPORTER_OTLP_ENDPOINT, which Rider's OpenTelemetry plugin
    /// sets, and to the Aspire dashboard in aspireDashboard:otlpEndpoint. Does nothing if neither is set.
    /// </summary>
    public static IServiceCollection ConfigureOpenTelemetry(this IServiceCollection services, IConfiguration configuration)
    {
        var riderEndpoint = configuration["OTEL_EXPORTER_OTLP_ENDPOINT"];
        var dashboardEndpoint = configuration["aspireDashboard:otlpEndpoint"];

        if (string.IsNullOrEmpty(riderEndpoint) && string.IsNullOrEmpty(dashboardEndpoint))
        {
            return services;
        }

        services.Configure<OpenTelemetryLoggerOptions>(options =>
        {
            options.IncludeFormattedMessage = true;
            options.IncludeScopes = true;
        });

        var telemetry = services
            .AddOpenTelemetry()
            .ConfigureResource(resource => resource.AddService(ServiceName))
            .WithLogging()
            .WithTracing(tracing => tracing
                .AddAspNetCoreInstrumentation()
                .AddHttpClientInstrumentation()
                .AddSource("Npgsql"))
            .WithMetrics(metrics => metrics
                .AddAspNetCoreInstrumentation()
                .AddHttpClientInstrumentation()
                .AddRuntimeInstrumentation()
                .AddMeter("Npgsql"));

        if (!string.IsNullOrEmpty(riderEndpoint))
        {
            // Without options, the exporter reads the OTEL_EXPORTER_OTLP_* variables.
            telemetry.AddExporter(RiderExporterName, _ => { });
        }

        if (!string.IsNullOrEmpty(dashboardEndpoint))
        {
            telemetry.AddExporter(AspireDashboardExporterName, options =>
            {
                options.Endpoint = new Uri(dashboardEndpoint);
                options.Protocol = OtlpExportProtocol.Grpc;
            });
        }

        return services;
    }

    private static void AddExporter(this OpenTelemetryBuilder telemetry, string name, Action<OtlpExporterOptions> configure)
    {
        telemetry
            .WithLogging(logging => logging.AddOtlpExporter(name, configure))
            .WithTracing(tracing => tracing.AddOtlpExporter(name, configure))
            .WithMetrics(metrics => metrics.AddOtlpExporter(name, configure));
    }
}
