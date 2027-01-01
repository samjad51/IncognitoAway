using System.Text.Json;
using FluentAssertions;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Dtos.UnlockCodes;
using KeepItBlocked.UnitTests.Fixtures;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers;

public class JwksControllerTests
{
    [Fact]
    public void GetKeys_ReturnsThePublicHalfOfEveryKey()
    {
        var first = TokenSigningOptionsFixtures.CreateKey("first");
        var second = TokenSigningOptionsFixtures.CreateRsaKey("second");

        var response = new JwksController(TokenSigningOptionsFixtures.Default(first, second)).GetKeys();

        response.Keys.Should().Equal(
            new PublicJsonWebKey { Kid = "first", Kty = "EC", Alg = "ES256", Crv = "P-256", X = first.X, Y = first.Y },
            new PublicJsonWebKey { Kid = "second", Kty = "RSA", Alg = "RS256", N = second.N, E = second.E });
        JsonSerializer.Serialize(response).Should().NotContain(first.D).And.NotContain(second.D).And.NotContain(second.P);
    }
}
