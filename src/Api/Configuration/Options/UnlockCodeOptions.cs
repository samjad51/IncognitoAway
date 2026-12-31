using System.ComponentModel.DataAnnotations;

namespace KeepItBlocked.Api.Configuration.Options;

public class UnlockCodeOptions
{
    /// <summary>The issuer of unlock codes. The Android app only accepts this value (PartnerToken.kt).</summary>
    [Required]
    public required string Issuer { get; set; }

    /// <summary>The private key that signs unlock codes, as JWK JSON. Its public half must be in UnlockPublicKeys.</summary>
    [Required]
    public required string PrivateKeyJwk { get; set; }
}
