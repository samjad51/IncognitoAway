using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.UnlockCodes;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Options;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.UnlockCodesControllerTests;

public class UnlockCodesControllerTests
{
    private readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    private readonly FakeMailProxy _mailProxy = new();

    [Fact]
    public void GetKeys_ReturnsPublicKeysOnly()
    {
        var response = CreateController(null).GetKeys();

        response.Keys.Should().BeEquivalentTo(UnlockPublicKeys.All);
        typeof(PublicJsonWebKey).GetProperties().Select(x => x.Name).Should().NotContain("D");
    }

    [Fact]
    public async Task Create_WhenEmailIsInvalid_ThrowsBadRequest()
    {
        await Assert.ThrowsAsync<BadRequestException>(() => Create(CreateController(null), "nope"));
    }

    [Theory]
    [InlineData(null, "isn't set")]
    [InlineData("{\"d\":\"secret", "isn't a valid JWK")]
    [InlineData("{\"kty\":\"EC\",\"kid\":\"other\",\"d\":\"secret\"}", "doesn't match a key")]
    public async Task Create_WhenPrivateKeyIsUnusable_ThrowsWithoutQuotingIt(string? privateKey, string expected)
    {
        var exception = await Assert.ThrowsAsync<InvalidOperationException>(() => Create(CreateController(privateKey), "a@example.com"));

        exception.ToString().Should().Contain(expected).And.NotContain("secret");
        _mailProxy.Sent.Should().BeEmpty();
    }

    private UnlockCodesController CreateController(string? privateKey)
    {
        return new UnlockCodesController(new UnlockCodesService(
            _rateLimitsRepository,
            _mailProxy,
            Options.Create(new UnlockCodeOptions { PrivateKeyJwk = privateKey }),
            new FakeTimeProvider(SyncPhoneRequestFixtures.Now)));
    }

    private static Task Create(UnlockCodesController controller, string email)
    {
        return controller.Create(new CreateUnlockCodeRequest { PartnerEmail = email });
    }
}
