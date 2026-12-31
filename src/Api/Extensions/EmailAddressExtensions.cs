namespace KeepItBlocked.Api.Extensions;

public static class EmailAddressExtensions
{
    /// <summary>The address in the form the app compares. Must match PartnerToken.normaliseEmail in the Android app.</summary>
    public static string NormaliseEmail(this string value)
    {
        return value.Trim().ToLowerInvariant();
    }
}
