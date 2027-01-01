using System.Collections.Generic;
using System.Linq;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.UnlockCodes;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.UnlockCodesControllerTests;

public class UnlockCodesControllerTests
{
    private readonly IRateLimitsRepository _rateLimitsRepository = RateLimitsRepositoryFakes.Default;
    private readonly FakeMailProxy _mailProxy = new();

    [Theory]
    [InlineData("ES256")]
    [InlineData("RS256")]
    public async Task Create_EmailsASignedCodeWithTheClaimsTheAppChecks(string algorithm)
    {
        var key = algorithm == "RS256" ? TokenSigningOptionsFixtures.CreateRsaKey() : TokenSigningOptionsFixtures.CreateKey();

        await Create(CreateController(key, TokenSigningOptionsFixtures.CreateKey("next")), " A@Example.com ");

        var email = _mailProxy.Sent.Should().ContainSingle().Subject;
        email.To.Should().Be("a@example.com");
        var code = Regex.Match(email.Text, @"eyJ\S+").Value;

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(code, new TokenValidationParameters
        {
            IssuerSigningKey = key,
            ValidIssuer = TokenSigningOptionsFixtures.Issuer,
            ValidAudience = "incognito-away-unlock",
            ValidateLifetime = false
        });
        result.IsValid.Should().BeTrue();

        var token = new JsonWebToken(code);
        token.Kid.Should().Be("test");
        token.Alg.Should().Be(algorithm);
        var issuedAt = SyncDeviceRequestFixtures.Now.ToUnixTimeSeconds();
        var payload = JsonSerializer.Deserialize<Dictionary<string, JsonElement>>(Base64UrlEncoder.Decode(token.EncodedPayload))!;
        payload.ToDictionary(x => x.Key, x => x.Value.ToString()).Should().BeEquivalentTo(new Dictionary<string, string>
        {
            ["accountability-partner"] = "a@example.com",
            ["iss"] = TokenSigningOptionsFixtures.Issuer,
            ["aud"] = "incognito-away-unlock",
            ["iat"] = $"{issuedAt}",
            ["exp"] = $"{issuedAt + 86400}"
        });
    }

    private UnlockCodesController CreateController(params JsonWebKey[] signingKeys)
    {
        return new UnlockCodesController(new UnlockCodesService(
            _rateLimitsRepository,
            _mailProxy,
            TokenSigningOptionsFixtures.Default(signingKeys),
            new FakeTimeProvider(SyncDeviceRequestFixtures.Now)));
    }

    private static Task Create(UnlockCodesController controller, string email)
    {
        return controller.Create(new CreateUnlockCodeRequest { PartnerEmail = email });
    }
}
