namespace KeepItBlocked.Api.Configuration.Constants;

public static class TokenAudiences
{
    public const string Device = "keep-it-blocked-device";
    public const string PartnerLink = "keep-it-blocked-partner-link";
    public const string ActivityLink = "keep-it-blocked-activity-link";

    /// <summary>The Android app checks this (PartnerToken.kt).</summary>
    public const string UnlockCode = "incognito-away-unlock";

    /// <summary>The Android app checks this (PasswordResetToken.kt).</summary>
    public const string PasswordReset = "keep-it-blocked-password-reset";
}
