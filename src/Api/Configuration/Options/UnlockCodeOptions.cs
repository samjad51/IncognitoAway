namespace KeepItBlocked.Api.Configuration.Options;

public class UnlockCodeOptions
{
    /// <summary>The private key that signs unlock codes, as JWK JSON. Its public half must be in UnlockPublicKeys.</summary>
    public string? PrivateKeyJwk { get; set; }
}
