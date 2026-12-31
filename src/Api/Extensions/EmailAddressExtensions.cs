using System.Text.RegularExpressions;

namespace KeepItBlocked.Api.Extensions;

public static partial class EmailAddressExtensions
{
    [GeneratedRegex("""^[^\s@"\\<>,;]+@[^\s@"\\<>,;]+\.[^\s@"\\<>,;]+\z""")]
    private static partial Regex EmailPattern();

    /// <summary>
    /// The address in the form the app compares, or null if it isn't one.
    /// Must match PartnerToken.normaliseEmail in the Android app.
    /// </summary>
    public static string? NormaliseEmail(this string value)
    {
        var email = value.Trim().ToLowerInvariant();
        return email.Length <= 254 && EmailPattern().IsMatch(email) ? email : null;
    }
}
