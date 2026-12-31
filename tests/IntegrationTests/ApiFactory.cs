using System.Collections.Concurrent;
using System.Threading.Tasks;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Proxies;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Microsoft.AspNetCore.TestHost;
using Microsoft.Extensions.DependencyInjection;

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
        builder.ConfigureTestServices(services => services.AddSingleton<IMailProxy>(Mail));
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
