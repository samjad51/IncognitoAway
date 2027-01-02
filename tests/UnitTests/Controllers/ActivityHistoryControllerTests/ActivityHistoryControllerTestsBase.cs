using System;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;

namespace KeepItBlocked.UnitTests.Controllers.ActivityHistoryControllerTests;

public abstract class ActivityHistoryControllerTestsBase
{
    protected static readonly Guid DeviceId = Guid.Parse("7c9e6679-7425-40de-944b-e07fc1f90ae7");
    protected static readonly Guid OtherDeviceId = Guid.Parse("16fd2706-8baf-433b-82eb-8c7fada847da");

    protected readonly ActivityHistoryController _controller;
    protected readonly IRequestContext _requestContext = RequestContextFakes.Default;
    protected readonly InMemoryDevicesRepository _devicesRepository = new();
    protected readonly InMemoryActivityHistoriesRepository _activityRepository;
    protected readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    protected readonly FakeMailProxy _mailProxy = new();
    protected readonly FakeTimeProvider _timeProvider = new(SyncDeviceRequestFixtures.Now);

    protected ActivityHistoryControllerTestsBase()
    {
        _activityRepository = new InMemoryActivityHistoriesRepository(_timeProvider);
        var service = new ActivityHistoryService(
            _activityRepository, _activityRepository, _devicesRepository, _rateLimitsRepository,
            new AccessTokensService(TokenSigningOptionsFixtures.Default(), _timeProvider), _mailProxy,
            Options.Create(new WebClientOptions { BaseUrl = "https://example.test" }), _timeProvider);
        _controller = new ActivityHistoryController(_requestContext, service);

        _devicesRepository.Update(new Device { Id = DeviceId.ToString(), LastSeenAt = _timeProvider.Now });
        _devicesRepository.Update(new Device { Id = OtherDeviceId.ToString(), LastSeenAt = _timeProvider.Now });
        _requestContext.ConfigureDevice(DeviceId.ToString());
    }

    /// <summary>Emails the link again, and makes website requests with its token.</summary>
    protected async Task<JsonWebToken> SendAndOpenLink()
    {
        await _controller.SendLink();
        return OpenLink();
    }

    /// <summary>Makes website requests with the token in the last email.</summary>
    protected JsonWebToken OpenLink()
    {
        var token = new JsonWebToken(Regex.Match(_mailProxy.Sent[^1].Text, @"https://example\.test/activity\?token=(\S+)").Groups[1].Value);
        _requestContext.ConfigureActivityLink(token.Subject, token.Id);
        return token;
    }
}
