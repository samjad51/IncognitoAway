using System;
using System.Threading;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Services;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Jobs;

/// <summary>Checks for silent devices every 6 hours, or more often if the silence limit has been shortened for testing.</summary>
public class BlockingStatusNotifierBackgroundService : BackgroundService
{
    private readonly IServiceScopeFactory _scopeFactory;
    private readonly IOptions<PartnerAlertsOptions> _options;
    private readonly ILogger<BlockingStatusNotifierBackgroundService> _logger;

    public BlockingStatusNotifierBackgroundService(
        IServiceScopeFactory scopeFactory,
        IOptions<PartnerAlertsOptions> options,
        ILogger<BlockingStatusNotifierBackgroundService> logger)
    {
        _scopeFactory = scopeFactory;
        _options = options;
        _logger = logger;
    }

    protected override async Task ExecuteAsync(CancellationToken stoppingToken)
    {
        using var timer = new PeriodicTimer(TimeSpan.FromMinutes(Math.Min(360, _options.Value.SilenceMinutes / 4.0)));

        while (await timer.WaitForNextTickAsync(stoppingToken))
        {
            try
            {
                using var scope = _scopeFactory.CreateScope();
                await scope.ServiceProvider.GetRequiredService<UninstalledDevicesService>().Check();
            }
            catch (Exception exception)
            {
                _logger.LogError(exception, "Failed to check for silent devices");
            }
        }
    }
}
