namespace KeepItBlocked.Dtos.ActivityHistory;

/// <summary>
/// The sizes of encrypted values, as unpadded base64url. Must match ActivityCrypto.kt in the app and activity-crypto.ts on the
/// website.
/// </summary>
public static class ActivityHistoryFormat
{
    /// <summary>A 12-byte IV, at least one encrypted byte and a 16-byte tag.</summary>
    public const string CiphertextPattern = "^[A-Za-z0-9_-]{39,}$";

    public const int MaxCiphertextLength = 8192;
}
