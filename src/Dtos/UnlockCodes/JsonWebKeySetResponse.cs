using System.Collections.Generic;

namespace KeepItBlocked.Dtos.UnlockCodes;

/// <summary>Public keys in JWK Set form (RFC 7517).</summary>
public class JsonWebKeySetResponse
{
    public required IReadOnlyList<PublicJsonWebKey> Keys { get; set; }
}

public record PublicJsonWebKey
{
    public required string Kid { get; init; }
    public required string X { get; init; }
    public required string Y { get; init; }
    public string Kty { get; init; } = "EC";
    public string Crv { get; init; } = "P-256";
    public string Alg { get; init; } = "ES256";
    public string Use { get; init; } = "sig";
}
