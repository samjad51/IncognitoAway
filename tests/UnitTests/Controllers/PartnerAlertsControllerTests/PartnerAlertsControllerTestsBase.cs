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
using KeepItBlocked.Dtos.Devices;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Logging.Abstractions;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using NSubstitute;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public abstract class PartnerAlertsControllerTestsBase
{
    protected readonly DevicesController _devicesController;
    protected readonly PartnerAlertsController _controller;
    protected readonly Device _device;
    protected readonly IRequestContext _requestContext = RequestContextFakes.Default;
    protected readonly UninstalledDevicesService UninstalledDevicesService;
    protected readonly InMemoryDevicesRepository _devicesRepository = new();
    protected readonly InMemoryDeviceEventsRepository _deviceEventsRepository;
    protected readonly InMemoryActivityHistoriesRepository _activityRepository;
    protected readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    protected readonly ISilenceChecksRepository _silenceChecksRepository = Substitute.For<ISilenceChecksRepository>();
    protected readonly FakeMailProxy _mailProxy = new();
    protected readonly FakeTimeProvider _timeProvider = new(SyncDeviceRequestFixtures.Now);

    protected PartnerAlertsControllerTestsBase()
    {
        _deviceEventsRepository = new InMemoryDeviceEventsRepository(_timeProvider);
        _activityRepository = new InMemoryActivityHistoriesRepository(_timeProvider);
        var webClientOptions = Options.Create(new WebClientOptions { BaseUrl = "https://example.test" });
        var accessTokensService = new AccessTokensService(TokenSigningOptionsFixtures.Default(), _timeProvider);
        var service = new PartnerAlertsService(
            _devicesRepository, _devicesRepository, _deviceEventsRepository, _rateLimitsRepository, accessTokensService, _mailProxy,
            webClientOptions, _timeProvider);

        var devicesService = new DevicesService(
            _devicesRepository, _devicesRepository, _deviceEventsRepository, _rateLimitsRepository, service, accessTokensService, _timeProvider);
        _devicesController = new DevicesController(_requestContext, devicesService);

        _controller = new PartnerAlertsController(_requestContext, service);

        UninstalledDevicesService = new UninstalledDevicesService(
            _devicesRepository, _deviceEventsRepository, _activityRepository, _rateLimitsRepository, _silenceChecksRepository, service, accessTokensService, _mailProxy,
            Options.Create(new PartnerAlertsOptions()), webClientOptions, _timeProvider, NullLogger<UninstalledDevicesService>.Instance);

        _device = new Device { Id = "device-1", LastSeenAt = _timeProvider.Now };
        _devicesRepository.Update(_device);
        _requestContext.ConfigureDevice(_device.Id);
        SetLastCheck(TimeSpan.FromHours(6), TimeSpan.FromDays(100));
    }

    protected Task Sync(SyncDeviceRequest? request = null)
    {
        return _devicesController.Sync(request ?? SyncDeviceRequestFixtures.Default());
    }

    protected Task<SetPartnerResponse> SetPartner(string partnerEmail = "a@example.com", string name = "Alex")
    {
        return _devicesController.SetPartner(SetPartnerRequestFixtures.Default(partnerEmail, name));
    }

    protected Task<PartnerInvitationResponse> Respond(string linkToken, PartnerAnswer answer)
    {
        SetToken(linkToken);
        return _controller.Respond(new RespondToInvitationRequest { Answer = answer });
    }

    /// <summary>Sets a partner who then accepts. Returns the partner's link token.</summary>
    protected async Task<string> SetUpConfirmedPartner()
    {
        await SetPartner();
        var linkToken = GetLinkToken(_mailProxy.Sent.Last());
        await Respond(linkToken, PartnerAnswer.Confirmed);
        _mailProxy.Sent.Clear();
        return linkToken;
    }

    protected void SetToken(string token)
    {
        _requestContext.PartnerId.Returns(new JsonWebToken(token).Subject);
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
