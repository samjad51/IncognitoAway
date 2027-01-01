using System;
using System.Collections.Concurrent;
using System.Net;
using System.Security.Cryptography;
using System.Threading.Tasks;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories.Contexts;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.AspNetCore.TestHost;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;

namespace KeepItBlocked.IntegrationTests;

/// <summary>
/// The real API with the Postgres in docker-compose.yml, using its own database. Emails are kept in memory.
/// Run `docker compose up -d` first.
/// </summary>
public class ApiFactory : WebApplicationFactory<KeepItBlocked.Api.Controllers.PartnerAlertsController>
{
    public RecordingMailProxy Mail { get; } = new();

    protected override void ConfigureWebHost(IWebHostBuilder builder)
    {
        builder.UseEnvironment("Development");
        builder.UseSetting("ConnectionStrings:Postgres",
            "Host=localhost;Port=5434;Database=keepitblocked_tests;Username=app;Password=P@ssw0rd01");
        builder.ConfigureTestServices(services => services
            .AddSingleton<IMailProxy>(Mail)
            .AddSingleton<IStartupFilter, RandomIpAddressFilter>());
    }

    protected override IHost CreateHost(IHostBuilder builder)
    {
        var host = base.CreateHost(builder);
        using var scope = host.Services.CreateScope();
        scope.ServiceProvider.GetRequiredService<ApplicationDbContext>().Database.Migrate();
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
