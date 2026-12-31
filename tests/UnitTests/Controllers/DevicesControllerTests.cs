using System.Collections.Generic;
using System.Text.Json;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers;

public class DevicesControllerTests
{
    private const string Issuer = "https://issuer.example.com";

    private readonly DevicesController _controller;
    private readonly InMemoryDevicesRepository _devicesRepository = new();
    private readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;

    public DevicesControllerTests()
    {
        var options = Options.Create(new DeviceTokenOptions { Issuer = Issuer, SigningKey = new string('k', 32) });
        var service = new DevicesService(
            _devicesRepository, _rateLimitsRepository, options, new FakeTimeProvider(SyncDeviceRequestFixtures.Now));
        _controller = new DevicesController(RequestContextFakes.Default, service);
    }

    [Fact]
    public async Task Register_SavesADeviceAndReturnsItsToken()
    {
        var response = await _controller.Register();

        var token = new JsonWebToken(response.Token);
        token.Alg.Should().Be("HS256");
        var payload = JsonSerializer.Deserialize<Dictionary<string, JsonElement>>(Base64UrlEncoder.Decode(token.EncodedPayload))!;
        payload.Keys.Should().BeEquivalentTo("sub", "iss", "aud", "iat");
        token.Issuer.Should().Be(Issuer);
        token.Audiences.Should().Equal("keep-it-blocked-device");
        token.IssuedAt.Should().Be(SyncDeviceRequestFixtures.Now.UtcDateTime);

        var device = await _devicesRepository.GetById(token.Subject);
        device.Should().BeEquivalentTo(new Device { Id = token.Subject, LastSeenAt = SyncDeviceRequestFixtures.Now });
    }

    [Fact]
    public async Task Register_WhenIpAddressHasRegisteredTooMany_ThrowsTooManyRequests()
    {
        _rateLimitsRepository.Configure("new-device-ip:203.0.113.1", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _controller.Register());
    }
}
