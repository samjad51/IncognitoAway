using System.Collections.Generic;
using System.Linq;
using System.Security.Cryptography;
using System.Text.Json;
using KeepItBlocked.Api.Configuration.Options;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.UnitTests.Fixtures;

public static class TokenSigningOptionsFixtures
{
    public const string Issuer = "https://issuer.example.com";

    public static IOptions<TokenSigningOptions> Default(params JsonWebKey[] signingKeys)
    {
        return Options.Create(new TokenSigningOptions
        {
            Issuer = Issuer,
            SigningKeys = ToJson(signingKeys.Length == 0 ? [CreateKey()] : signingKeys)
        });
    }

    public static string ToJson(params JsonWebKey[] keys)
    {
        return JsonSerializer.Serialize(keys.Select(x => new Dictionary<string, string?>
        {
            ["kty"] = x.Kty,
            ["kid"] = x.Kid,
            ["crv"] = x.Crv,
            ["x"] = x.X,
            ["y"] = x.Y,
            ["n"] = x.N,
            ["e"] = x.E,
            ["d"] = x.D,
            ["p"] = x.P,
            ["q"] = x.Q,
            ["dp"] = x.DP,
            ["dq"] = x.DQ,
            ["qi"] = x.QI
        }.Where(y => y.Value != null).ToDictionary()));
    }

    public static JsonWebKey CreateKey(string kid = "test")
    {
        var key = new ECDsaSecurityKey(ECDsa.Create(ECCurve.NamedCurves.nistP256)) { KeyId = kid };
        return JsonWebKeyConverter.ConvertFromECDsaSecurityKey(key);
    }

    public static JsonWebKey CreateRsaKey(string kid = "test", int bits = 2048)
    {
        return JsonWebKeyConverter.ConvertFromRSASecurityKey(new RsaSecurityKey(RSA.Create(bits)) { KeyId = kid });
    }
}
