using System;
using System.Collections.Generic;
using System.Linq;
using System.Security.Cryptography;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.UnlockCodes;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.UnlockCodesControllerTests;

public class UnlockCodesControllerTests
{
    private const string Issuer = "https://issuer.example.com";

    private readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    private readonly FakeMailProxy _mailProxy = new();

    [Fact]
    public async Task Create_EmailsASignedCodeWithTheClaimsTheAppChecks()
    {
        using var key = ECDsa.Create(ECCurve.NamedCurves.nistP256);

        await Create(CreateController(ToPrivateJwk(key)), " A@Example.com ");

        var email = _mailProxy.Sent.Should().ContainSingle().Subject;
        email.To.Should().Be("a@example.com");
        var code = Regex.Match(email.Text, @"eyJ\S+").Value;

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(code, new TokenValidationParameters
        {
            IssuerSigningKey = new ECDsaSecurityKey(key) { KeyId = "test" },
            ValidIssuer = Issuer,
            ValidAudience = "incognito-away-unlock",
            ValidateLifetime = false
        });
        result.IsValid.Should().BeTrue();

        var token = new JsonWebToken(code);
        token.Kid.Should().Be("test");
        var issuedAt = SyncDeviceRequestFixtures.Now.ToUnixTimeSeconds();
        var payload = JsonSerializer.Deserialize<Dictionary<string, JsonElement>>(Base64UrlEncoder.Decode(token.EncodedPayload))!;
        payload.ToDictionary(x => x.Key, x => x.Value.ToString()).Should().BeEquivalentTo(new Dictionary<string, string>
        {
            ["accountability-partner"] = "a@example.com",
            ["iss"] = Issuer,
            ["aud"] = "incognito-away-unlock",
            ["iat"] = $"{issuedAt}",
            ["exp"] = $"{issuedAt + 86400}"
        });
    }

    [Fact]
    public async Task Create_WhenPrivateKeyIsMalformed_ThrowsWithoutQuotingIt()
    {
        var exception = await Assert.ThrowsAsync<InvalidOperationException>(() =>
            Create(CreateController("{\"d\":\"secret"), "a@example.com"));

        exception.ToString().Should().Contain("isn't a valid JWK").And.NotContain("secret");
        _mailProxy.Sent.Should().BeEmpty();
    }

    private UnlockCodesController CreateController(string privateKey)
    {
        return new UnlockCodesController(new UnlockCodesService(
            _rateLimitsRepository,
            _mailProxy,
            Options.Create(new UnlockCodeOptions { Issuer = Issuer, PrivateKeyJwk = privateKey }),
            new FakeTimeProvider(SyncDeviceRequestFixtures.Now)));
    }

    private static string ToPrivateJwk(ECDsa key)
    {
        var parameters = key.ExportParameters(true);

        return JsonSerializer.Serialize(new
        {
            kty = "EC",
            crv = "P-256",
            kid = "test",
            x = Base64UrlEncoder.Encode(parameters.Q.X),
            y = Base64UrlEncoder.Encode(parameters.Q.Y),
            d = Base64UrlEncoder.Encode(parameters.D)
        });
    }

    private static Task Create(UnlockCodesController controller, string email)
    {
        return controller.Create(new CreateUnlockCodeRequest { PartnerEmail = email });
    }
}
