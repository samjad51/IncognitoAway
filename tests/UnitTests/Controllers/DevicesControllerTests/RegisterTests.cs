using System.Collections.Generic;
using System.Text.Json;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.DevicesControllerTests;

public class RegisterTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task Register_SavesADeviceAndReturnsItsToken()
    {
        var response = await _devicesController.Register();

        var token = new JsonWebToken(response.Token);
        token.Alg.Should().Be("ES256");
        var payload = JsonSerializer.Deserialize<Dictionary<string, JsonElement>>(Base64UrlEncoder.Decode(token.EncodedPayload))!;
        payload.Keys.Should().BeEquivalentTo("sub", "iss", "aud", "iat");
        token.Issuer.Should().Be(TokenSigningOptionsFixtures.Issuer);
        token.Audiences.Should().Equal("keep-it-blocked-device");
        token.IssuedAt.Should().Be(SyncDeviceRequestFixtures.Now.UtcDateTime);

        var device = await _devicesRepository.GetById(token.Subject);
        device.Should().BeEquivalentTo(new Device { Id = token.Subject, LastSeenAt = SyncDeviceRequestFixtures.Now });
    }

    [Fact]
    public async Task Register_WhenIpAddressHasRegisteredTooMany_ThrowsTooManyRequests()
    {
        _rateLimitsRepository.Configure("new-device-ip:203.0.113.1", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _devicesController.Register());
    }
}
