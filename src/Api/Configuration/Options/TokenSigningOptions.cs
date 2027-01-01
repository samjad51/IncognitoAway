using System;
using System.Collections.Generic;
using System.ComponentModel.DataAnnotations;
using System.Linq;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Configuration.Options;

public class TokenSigningOptions
{
    private const int MinRsaKeySize = 2048;

    private IReadOnlyList<JsonWebKey>? _keys;

    public static readonly IReadOnlyList<string> Algorithms = [SecurityAlgorithms.EcdsaSha256, SecurityAlgorithms.RsaSha256];

    [Required]
    public required string Issuer { get; set; }

    /// <summary>
    /// P-256 or RSA private keys, as a JSON array of JWKs or a JWK set. The first one signs, and tokens signed by any of them
    /// are accepted.
    /// </summary>
    [Required]
    public required string SigningKeys { get; set; }

    public IReadOnlyList<JsonWebKey> GetKeys()
    {
        return _keys ??= ParseKeys(SigningKeys);
    }

    public SigningCredentials GetSigningCredentials()
    {
        var key = GetKeys()[0];
        return new SigningCredentials(key, GetAlgorithm(key));
    }

    public static string GetAlgorithm(JsonWebKey key)
    {
        return key.Kty == JsonWebAlgorithmsKeyTypes.RSA ? SecurityAlgorithms.RsaSha256 : SecurityAlgorithms.EcdsaSha256;
    }

    public bool HasValidKeys()
    {
        return !string.IsNullOrWhiteSpace(SigningKeys) &&
               GetKeys().Count > 0 &&
               GetKeys().All(x => x.HasPrivateKey && !string.IsNullOrEmpty(x.Kid) && (IsP256(x) || IsRsa(x)));
    }

    private static IReadOnlyList<JsonWebKey> ParseKeys(string json)
    {
        try
        {
            return [.. new JsonWebKeySet(json.TrimStart().StartsWith('[') ? $$"""{"keys":{{json}}}""" : json).Keys];
        }
        catch (Exception)
        {
            // The parser's own message can quote the keys.
            throw new InvalidOperationException("tokenSigningOptions:signingKeys isn't valid JSON");
        }
    }

    private static bool IsP256(JsonWebKey key)
    {
        return key is { Kty: JsonWebAlgorithmsKeyTypes.EllipticCurve, Crv: JsonWebKeyECTypes.P256 } &&
               !string.IsNullOrEmpty(key.X) &&
               !string.IsNullOrEmpty(key.Y);
    }

    private static bool IsRsa(JsonWebKey key)
    {
        return key.Kty == JsonWebAlgorithmsKeyTypes.RSA &&
               !string.IsNullOrEmpty(key.N) &&
               !string.IsNullOrEmpty(key.E) &&
               key.KeySize >= MinRsaKeySize;
    }
}
