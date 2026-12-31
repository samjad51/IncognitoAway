using System.Text.RegularExpressions;
using KeepItBlocked.Api.Exceptions;
using Microsoft.AspNetCore.Http;

namespace KeepItBlocked.Api.Extensions;

public static partial class HttpRequestExtensions
{
    /// <summary>32 random bytes in base64url.</summary>
    [GeneratedRegex(@"^Bearer ([A-Za-z0-9_-]{43})\z")]
    private static partial Regex BearerPattern();

    /// <exception cref="UnauthorizedException">The Authorization header doesn't hold a token.</exception>
    public static string GetBearerToken(this HttpRequest request)
    {
        var match = BearerPattern().Match(request.Headers.Authorization.ToString());

        if (!match.Success)
        {
            throw new UnauthorizedException();
        }

        return match.Groups[1].Value;
    }
}
