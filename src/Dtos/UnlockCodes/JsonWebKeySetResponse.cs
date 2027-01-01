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

    /// <example>EC</example>
    public required string Kty { get; init; }

    /// <example>ES256</example>
    public required string Alg { get; init; }

    public string Use { get; init; } = "sig";

    /// <summary>Only on EC keys, like X and Y.</summary>
    /// <example>P-256</example>
    public string? Crv { get; init; }

    public string? X { get; init; }
    public string? Y { get; init; }

    /// <summary>Only on RSA keys, like E.</summary>
    public string? N { get; init; }

    public string? E { get; init; }
}
