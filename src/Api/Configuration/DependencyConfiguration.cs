using System;
using Amazon.SimpleEmail;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Jobs;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Repositories.Contexts;
using KeepItBlocked.Api.Services;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Configuration;

public static class DependencyConfiguration
{
    public static IServiceCollection RegisterApplicationServices(this IServiceCollection services, IHostEnvironment environment)
    {
        services
            .AddSingleton(TimeProvider.System)
            .AddHttpContextAccessor()
            .AddTransient<IRequestContext, RequestContext>()
            .AddTransient<DevicesService>()
            .AddTransient<PartnerAlertsService>()
            .AddTransient<SilentDevicesService>()
            .AddTransient<UnlockCodesService>();

        // Lambda only runs during requests, so on AWS a schedule starts SilentDevicesLambda instead.
        if (!environment.IsAws())
        {
            services.AddHostedService<SilentDevicesBackgroundService>();
        }

        return services;
    }

    public static IServiceCollection RegisterRepositories(this IServiceCollection services)
    {
        return services
            .AddTransient<IDevicesRepository, DevicesRepository>()
            .AddTransient<IDeviceEventsRepository, DeviceEventsRepository>()
            .AddTransient<IRateLimitsRepository, RateLimitsRepository>()
            .AddTransient<ISilenceChecksRepository, SilenceChecksRepository>();
    }

    public static IServiceCollection RegisterOptions(this IServiceCollection services, IConfiguration configuration)
    {
        services
            .AddOptions<UnlockCodeOptions>()
            .Bind(configuration.GetSection("unlockCodeOptions"))
            .ValidateDataAnnotations();

        services
            .AddOptions<DeviceTokenOptions>()
            .Bind(configuration.GetSection("deviceTokenOptions"))
            .ValidateDataAnnotations();

        return services
            .Configure<SystemEmailOptions>(configuration.GetSection("systemEmailOptions"))
            .Configure<WebClientOptions>(configuration.GetSection("webClientOptions"))
            .Configure<PartnerAlertsOptions>(configuration.GetSection("partnerAlertsOptions"));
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

    public static IServiceCollection RegisterIdentity(this IServiceCollection services)
    {
        services
            .AddIdentityCore<User>(options => options.User.RequireUniqueEmail = true)
            .AddEntityFrameworkStores<ApplicationDbContext>();

        return services;
    }

    /// <summary>Checks the device tokens that DevicesService creates.</summary>
    public static IServiceCollection RegisterAuthentication(this IServiceCollection services)
    {
        services
            .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
            .AddJwtBearer();

        services
            .AddOptions<JwtBearerOptions>(JwtBearerDefaults.AuthenticationScheme)
            .Configure<IOptions<DeviceTokenOptions>>((options, deviceTokenOptions) =>
            {
                options.MapInboundClaims = false;
                options.TokenValidationParameters = new TokenValidationParameters
                {
                    ValidIssuer = deviceTokenOptions.Value.Issuer,
                    ValidAudience = DeviceTokenOptions.Audience,
                    IssuerSigningKey = deviceTokenOptions.Value.GetSecurityKey(),
                    ValidAlgorithms = [SecurityAlgorithms.HmacSha256],
                    RequireExpirationTime = false
                };
                options.Events = new JwtBearerEvents
                {
                    // ExceptionHandlerMiddleware writes the response.
                    OnChallenge = _ => throw new UnauthorizedException()
                };
            });

        return services.AddAuthorization();
    }

    public static IServiceCollection ConfigureDatabase(this IServiceCollection services, IConfiguration configuration)
    {
        return services.AddDbContext<ApplicationDbContext>(options =>
            options.UseNpgsql(configuration.GetConnectionString("Postgres")));
    }
}
