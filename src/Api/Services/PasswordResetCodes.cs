using System;
using System.Collections.Generic;
using System.Linq;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Configuration.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

/// <summary>Codes from support that let one phone's app password be replaced.</summary>
public static class PasswordResetCodes
{
    // The Android app checks this too (PasswordResetToken.kt), so change them together.
    private const string PhoneClaim = "phone";

    private const int PhoneIdLength = 8;

    /// <summary>The ID in the form the app shows, such as "K7QM-2XHD", or null if it isn't one.</summary>
    public static string? NormalisePhoneId(string input)
    {
        var characters = input.Where(x => !char.IsWhiteSpace(x) && x != '-').ToArray();
        if (characters.Length != PhoneIdLength || !characters.All(char.IsAsciiLetterOrDigit))
        {
            return null;
        }

        var id = new string(characters).ToUpperInvariant();
        return $"{id[..4]}-{id[4..]}";
    }

    /// <summary><paramref name="phoneId"/> must be in its normalised form.</summary>
    public static string Create(TokenSigningOptions options, string phoneId, DateTimeOffset now, TimeSpan validFor)
    {
        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = options.Issuer,
            Audience = TokenAudiences.PasswordReset,
            IssuedAt = now.UtcDateTime,
            Expires = (now + validFor).UtcDateTime,
            Claims = new Dictionary<string, object> { [PhoneClaim] = phoneId },
            SigningCredentials = options.GetSigningCredentials()
        });
    }
}
