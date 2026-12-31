using System;
using System.Linq;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using NSubstitute;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public abstract class PartnerAlertsControllerTestsBase
{
    protected readonly PartnerAlertsController _controller;
    protected readonly Device _device;
    protected readonly IRequestContext _requestContext = RequestContextFakes.Default;
    protected readonly SilentDevicesService _silentDevicesService;
    protected readonly InMemoryDevicesRepository _devicesRepository = new();
    protected readonly InMemoryDeviceEventsRepository _deviceEventsRepository = new();
    protected readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    protected readonly ISilenceChecksRepository _silenceChecksRepository = Substitute.For<ISilenceChecksRepository>();
    protected readonly FakeMailProxy _mailProxy = new();
    protected readonly FakeTimeProvider _timeProvider = new(SyncDeviceRequestFixtures.Now);

    protected PartnerAlertsControllerTestsBase()
    {
        var webClientOptions = Options.Create(new WebClientOptions { BaseUrl = "https://example.test" });
        var service = new PartnerAlertsService(
            _devicesRepository, _deviceEventsRepository, _rateLimitsRepository, _mailProxy, webClientOptions, _timeProvider);

        _controller = new PartnerAlertsController(_requestContext, service)
        {
            ControllerContext = new ControllerContext { HttpContext = new DefaultHttpContext() }
        };

        _silentDevicesService = new SilentDevicesService(
            _devicesRepository, _deviceEventsRepository, _rateLimitsRepository, _silenceChecksRepository, _mailProxy,
            Options.Create(new PartnerAlertsOptions()), webClientOptions, _timeProvider, NullLogger<SilentDevicesService>.Instance);

        _device = new Device { Id = "device-1", LastSeenAt = _timeProvider.Now };
        _devicesRepository.Update(_device);
        _requestContext.ConfigureDevice(_device.Id);
        SetLastCheck(TimeSpan.FromHours(6), TimeSpan.FromDays(100));
    }

    protected Task<SyncDeviceResponse> Sync(SyncDeviceRequest? request = null)
    {
        return _controller.Sync(request ?? SyncDeviceRequestFixtures.Default());
    }

    protected Task<PartnerInvitationResponse> Respond(string linkToken, PartnerAnswer answer)
    {
        SetToken(linkToken);
        return _controller.Respond(new RespondToInvitationRequest { Answer = answer });
    }

    /// <summary>Checks in with a partner who then accepts. Returns the partner's link token.</summary>
    protected async Task<string> SetUpConfirmedPartner()
    {
        await Sync();
        var linkToken = GetLinkToken(_mailProxy.Sent.Last());
        await Respond(linkToken, PartnerAnswer.Confirmed);
        _mailProxy.Sent.Clear();
        return linkToken;
    }

    protected void SetToken(string token)
    {
        _controller.Request.Headers.Authorization = $"Bearer {token}";
    }

    protected void SetLastCheck(TimeSpan ago, TimeSpan runningFor)
    {
        _silenceChecksRepository.Get().Returns(_ => new SilenceCheck
        {
            LastRunAt = _timeProvider.Now - ago,
            RunningSince = _timeProvider.Now - runningFor
        });
    }

    protected static string GetLinkToken(Email email)
    {
        return Regex.Match(email.Text, @"https://example\.test/partner-alerts\?token=(\S+)").Groups[1].Value;
    }
}
