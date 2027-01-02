using System;
using System.Collections.Generic;
using System.Linq;
using System.Text.Json;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Services;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Services;

public class PasswordResetCodesTests
{
    [Fact]
    public async Task Create_SignsTheClaimsTheAppChecks()
    {
        var key = TokenSigningOptionsFixtures.CreateKey();
        var now = SyncDeviceRequestFixtures.Now;

        var code = PasswordResetCodes.Create(TokenSigningOptionsFixtures.Default(key).Value, "K7QM-2XHD", now, TimeSpan.FromDays(3));

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(code, new TokenValidationParameters
        {
            IssuerSigningKey = key,
            ValidIssuer = TokenSigningOptionsFixtures.Issuer,
            ValidAudience = "keep-it-blocked-password-reset",
            ValidateLifetime = false
        });
        result.IsValid.Should().BeTrue();

        var payload = JsonSerializer.Deserialize<Dictionary<string, JsonElement>>(
            Base64UrlEncoder.Decode(new JsonWebToken(code).EncodedPayload))!;
        payload.ToDictionary(x => x.Key, x => x.Value.ToString()).Should().BeEquivalentTo(new Dictionary<string, string>
        {
            ["phone"] = "K7QM-2XHD",
            ["iss"] = TokenSigningOptionsFixtures.Issuer,
            ["aud"] = "keep-it-blocked-password-reset",
            ["iat"] = $"{now.ToUnixTimeSeconds()}",
            ["exp"] = $"{now.AddDays(3).ToUnixTimeSeconds()}"
        });
    }

    [Theory]
    [InlineData("K7QM-2XHD", "K7QM-2XHD")]
    [InlineData(" k7qm 2xhd\n", "K7QM-2XHD")]
    [InlineData("K7QM-2XH", null)]
    [InlineData("K7QM-2XHD-9", null)]
    [InlineData("K7QM-2X!D", null)]
    [InlineData("", null)]
    public void NormalisePhoneId_ReturnsTheFormTheAppShows(string input, string? expected)
    {
        PasswordResetCodes.NormalisePhoneId(input).Should().Be(expected);
    }
}
