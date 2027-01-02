using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.Linq;
using System.Net;
using System.Security.Cryptography;
using System.Threading.Tasks;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Jobs;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.AspNetCore.TestHost;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.IntegrationTests;

/// <summary>
/// The real API with the Postgres in docker-compose.yml, using its own database. Emails and queued messages are kept in memory.
/// Run `docker compose up -d` first.
/// </summary>
public class ApiFactory : WebApplicationFactory<KeepItBlocked.Api.Controllers.PartnerAlertsController>
{
    private const string DatabaseName = "keepitblocked_tests";

    public const string Issuer = "http://localhost:5080";

    public static JsonWebKey SigningKey { get; } = CreateKey();

    public RecordingMailProxy Mail { get; } = new();

    public RecordingPartnerEventsQueueProxy EventsQueue { get; } = new();

    public static JsonWebKey CreateKey()
    {
        var key = new ECDsaSecurityKey(ECDsa.Create(ECCurve.NamedCurves.nistP256)) { KeyId = Guid.NewGuid().ToString() };
        return JsonWebKeyConverter.ConvertFromECDsaSecurityKey(key);
    }

    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        builder.UseEnvironment("Development");
        builder.UseSetting("aspireDashboard:otlpEndpoint", "");
        // Added last, so that user secrets can't send the tests to another database.
        builder.ConfigureAppConfiguration(configuration => configuration.AddInMemoryCollection(new Dictionary<string, string?>
        {
            ["ConnectionStrings:Postgres"] = $"Host=localhost;Port=5434;Database={DatabaseName};Username=app;Password=P@ssw0rd01",
            ["partnerAlertsOptions:groupEventsMinutes"] = "0",
            ["tokenSigningOptions:issuer"] = Issuer,
            ["tokenSigningOptions:signingKeys"] =
                $$"""[{"kty":"EC","crv":"P-256","kid":"{{SigningKey.Kid}}","x":"{{SigningKey.X}}","y":"{{SigningKey.Y}}","d":"{{SigningKey.D}}"}]"""
        }));
        builder.ConfigureTestServices(services =>
        {
            // It would take messages meant for an API that's running locally.
            services.Remove(services.Single(x => x.ImplementationType == typeof(ProtectionEventsNotifierBackgroundService)));
            services
                .AddSingleton<IMailProxy>(Mail)
                .AddSingleton<IPartnerEventsQueueProxy>(EventsQueue)
                .AddSingleton<IStartupFilter, RandomIpAddressFilter>();
        });
    }

    protected override IHost CreateHost(IHostBuilder builder)
    {
        var host = base.CreateHost(builder);
        using var scope = host.Services.CreateScope();
        var database = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>().Database;
        var connection = database.GetDbConnection();

        if (connection.Database != DatabaseName || !connection.DataSource.Contains("localhost"))
        {
            throw new InvalidOperationException("The integration tests can only use their own local database");
        }

        database.Migrate();
        return host;
    }

    /// <summary>Gives each run its own IP address, because the database keeps the rate limits of earlier runs.</summary>
    private class RandomIpAddressFilter : IStartupFilter
    {
        private readonly IPAddress _ipAddress = new(RandomNumberGenerator.GetBytes(16));

        public Action<IApplicationBuilder> Configure(Action<IApplicationBuilder> next)
        {
            return app =>
            {
                app.Use((HttpContext context, RequestDelegate nextMiddleware) =>
                {
                    context.Connection.RemoteIpAddress = _ipAddress;
                    return nextMiddleware(context);
                });
                next(app);
            };
        }
    }

    public class RecordingPartnerEventsQueueProxy : IPartnerEventsQueueProxy
    {
        public ConcurrentQueue<string> DeviceIds { get; } = new();

        public Task Queue(string deviceId, TimeSpan delay)
        {
            DeviceIds.Enqueue(deviceId);
            return Task.CompletedTask;
        }
    }

    public class RecordingMailProxy : IMailProxy
    {
        public ConcurrentQueue<Email> Sent { get; } = new();

        public async Task SendEmail(Email email)
        {
            // Long enough for overlapping requests to collide if they aren't kept apart.
            await Task.Delay(100);
            Sent.Enqueue(email);
        }
    }
}
