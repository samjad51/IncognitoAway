using System;
using Amazon.Runtime;
using Amazon.SimpleEmail;
using Amazon.SQS;
using KeepItBlocked.Api.Configuration.Constants;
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
            .AddTransient<AccessTokensService>()
            .AddTransient<ActivityHistoryService>()
            .AddTransient<DevicesService>()
            .AddTransient<PartnerAlertsService>()
            .AddTransient<UninstalledDevicesService>()
            .AddTransient<UnlockCodesService>();

        // Lambda only runs during requests, so on AWS a schedule starts BlockingStatusNotifierLambda and SQS starts PartnerEventsNotifierLambda instead.
        if (!environment.IsAws())
        {
            services
                .AddHostedService<BlockingStatusNotifierBackgroundService>()
                .AddHostedService<PartnerEventsNotifierBackgroundService>();
        }

        return services;
    }

    public static IServiceCollection RegisterRepositories(this IServiceCollection services)
    {
        return services
            .AddTransient<IActivityHistoriesRepository, ActivityHistoriesRepository>()
            .AddTransient<IActivityEntriesRepository, ActivityEntriesRepository>()
            .AddTransient<IDevicesRepository, DevicesRepository>()
            .AddTransient<IPartnersRepository, PartnersRepository>()
            .AddTransient<IDeviceEventsRepository, DeviceEventsRepository>()
            .AddTransient<IRateLimitsRepository, RateLimitsRepository>()
            .AddTransient<ISilenceChecksRepository, SilenceChecksRepository>();
    }

    public static IServiceCollection RegisterOptions(this IServiceCollection services, IConfiguration configuration)
    {
        services
            .AddOptions<TokenSigningOptions>()
            .Bind(configuration.GetSection("tokenSigningOptions"))
            .ValidateDataAnnotations()
            .Validate(x => x.HasValidKeys(), "tokenSigningOptions:signingKeys must be private keys as JWKs, either P-256 or RSA of at least 2048 bits, each with a kid")
            .ValidateOnStart();

        services
            .AddOptions<PartnerAlertsOptions>()
            .Bind(configuration.GetSection("partnerAlertsOptions"))
            .ValidateDataAnnotations()
            .ValidateOnStart();

        return services
            .Configure<SystemEmailOptions>(configuration.GetSection("systemEmailOptions"))
            .Configure<WebClientOptions>(configuration.GetSection("webClientOptions"));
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

    public static IServiceCollection RegisterPartnerEventsQueueProxy(this IServiceCollection services, IHostEnvironment environment)
    {
        return services
            .AddSingleton<IAmazonSQS>(provider => environment.IsAws() ? new AmazonSQSClient() : CreateLocalSqsClient(provider))
            .AddTransient<IPartnerEventsQueueProxy, PartnerEventsQueueProxy>();
    }

    /// <summary>For ElasticMQ, which accepts any credentials.</summary>
    private static AmazonSQSClient CreateLocalSqsClient(IServiceProvider provider)
    {
        var queueUrl = new Uri(provider.GetRequiredService<IOptions<PartnerAlertsOptions>>().Value.EventsQueueUrl);

        return new AmazonSQSClient(new BasicAWSCredentials("local", "local"), new AmazonSQSConfig
        {
            ServiceURL = queueUrl.GetLeftPart(UriPartial.Authority),
            AuthenticationRegion = "us-east-2"
        });
    }

    public static IServiceCollection RegisterIdentity(this IServiceCollection services)
    {
        services
            .AddIdentityCore<User>(options => options.User.RequireUniqueEmail = true)
            .AddEntityFrameworkStores<ApplicationDbContext>();

        return services;
    }

    public static IServiceCollection RegisterAuthentication(this IServiceCollection services)
    {
        services
            .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
            .AddJwtBearer()
            .AddJwtBearer(AuthenticationSchemes.PartnerLink, _ => { })
            .AddJwtBearer(AuthenticationSchemes.ActivityLink, _ => { });

        ConfigureJwtBearer(services, JwtBearerDefaults.AuthenticationScheme, TokenAudiences.Device);
        ConfigureJwtBearer(services, AuthenticationSchemes.PartnerLink, TokenAudiences.PartnerLink);
        ConfigureJwtBearer(services, AuthenticationSchemes.ActivityLink, TokenAudiences.ActivityLink, requireExpiry: true);

        return services.AddAuthorization();
    }

    private static void ConfigureJwtBearer(IServiceCollection services, string scheme, string audience, bool requireExpiry = false)
    {
        services
            .AddOptions<JwtBearerOptions>(scheme)
            .Configure<IOptions<TokenSigningOptions>>((options, tokenSigningOptions) =>
            {
                options.MapInboundClaims = false;
                options.TokenValidationParameters = new TokenValidationParameters
                {
                    ValidIssuer = tokenSigningOptions.Value.Issuer,
                    ValidAudience = audience,
                    IssuerSigningKeys = tokenSigningOptions.Value.GetKeys(),
                    ValidAlgorithms = TokenSigningOptions.Algorithms,
                    RequireExpirationTime = requireExpiry
                };
                options.Events = new JwtBearerEvents
                {
                    // ExceptionHandlerMiddleware writes the response.
                    OnChallenge = _ => throw new UnauthorizedException()
                };
            });
    }

    public static IServiceCollection ConfigureDatabase(this IServiceCollection services, IConfiguration configuration)
    {
        return services.AddDbContext<ApplicationDbContext>(options =>
            options.UseNpgsql(configuration.GetConnectionString("Postgres")));
    }
}
