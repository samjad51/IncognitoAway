using System;
using System.Security.Cryptography;
using System.Text;

namespace KeepItBlocked.Api.Extensions;

public static class StringExtensions
{
    /// <summary>The SHA-256 of the text, in lowercase hex.</summary>
    public static string Sha256(this string value)
    {
        return Convert.ToHexStringLower(SHA256.HashData(Encoding.UTF8.GetBytes(value)));
    }
}
