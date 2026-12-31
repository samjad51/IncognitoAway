namespace KeepItBlocked.Dtos;

public static class EmailFormat
{
    public const int MaxLength = 254;

    /// <summary>Must match PartnerToken.normaliseEmail in the Android app. Allows spaces around the address.</summary>
    public const string Pattern = """^\s*[^\s@"\\<>,;]+@[^\s@"\\<>,;]+\.[^\s@"\\<>,;]+\s*""";
}
