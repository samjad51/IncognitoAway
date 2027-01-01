namespace KeepItBlocked.Api.Configuration.Constants;

public static class TokenAudiences
{
    public const string Device = "keep-it-blocked-device";
    public const string PartnerLink = "keep-it-blocked-partner-link";

    /// <summary>The Android app checks this (PartnerToken.kt).</summary>
    public const string UnlockCode = "incognito-away-unlock";
}
