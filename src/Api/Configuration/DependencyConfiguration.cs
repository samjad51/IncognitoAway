using System;
using Amazon.SimpleEmail;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Jobs;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Repositories.Contexts;
using KeepItBlocked.Api.Services;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;

namespace KeepItBlocked.Api.Configuration;

public static class DependencyConfiguration
{
    public static IServiceCollection RegisterApplicationServices(this IServiceCollection services, IHostEnvironment environment)
    {
        services
            .AddSingleton(TimeProvider.System)
            .AddTransient<PartnerAlertsService>()
            .AddTransient<SilentPhonesService>()
            .AddTransient<UnlockCodesService>();

        // Lambda only runs during requests, so on AWS a schedule starts SilentPhonesLambda instead.
        if (!environment.IsAws())
        {
            services.AddHostedService<SilentPhonesBackgroundService>();
        }

        return services;
    }

    public static IServiceCollection RegisterRepositories(this IServiceCollection services)
    {
        return services
            .AddTransient<IPhonesRepository, PhonesRepository>()
            .AddTransient<IRateLimitsRepository, RateLimitsRepository>()
            .AddTransient<ISilenceChecksRepository, SilenceChecksRepository>();
    }

    public static IServiceCollection RegisterOptions(this IServiceCollection services, IConfiguration configuration)
    {
        return services
            .Configure<SystemEmailOptions>(configuration.GetSection("systemEmailOptions"))
            .Configure<WebClientOptions>(configuration.GetSection("webClientOptions"))
            .Configure<PartnerAlertsOptions>(configuration.GetSection("partnerAlertsOptions"))
            .Configure<UnlockCodeOptions>(configuration.GetSection("unlockCodeOptions"));
    }

    public static IServiceCollection RegisterMailProxy(
        this IServiceCollection services,
        IConfiguration configuration,
        IHostEnvironment environment)
    {
        if (environment.IsAws())
        {
            return services
                .AddSingleton<IAmazonSimpleEmailService>(_ => new AmazonSimpleEmailServiceClient())
                .AddTransient<IMailProxy, MailProxy>();
        }

        services.AddHttpClient<IMailProxy, LocalMailProxy>(client =>
            client.BaseAddress = new Uri(configuration["mailpit:baseUrl"]!));

        return services;
    }

    public static IServiceCollection ConfigureDatabase(this IServiceCollection services, IConfiguration configuration)
    {
        return services.AddDbContext<ApplicationDbContext>(options =>
            options.UseNpgsql(configuration.GetConnectionString("Postgres")));
    }
}
