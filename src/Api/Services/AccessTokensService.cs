using System;
using System.Collections.Generic;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Configuration.Options;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

public class AccessTokensService
{
    private readonly IOptions<TokenSigningOptions> _options;
    private readonly TimeProvider _timeProvider;

    public AccessTokensService(IOptions<TokenSigningOptions> options, TimeProvider timeProvider)
    {
        _options = options;
        _timeProvider = timeProvider;
    }

    public string CreateDeviceToken(string deviceId)
    {
        return Create(deviceId, TokenAudiences.Device);
    }

    public string CreatePartnerLinkToken(string partnerId)
    {
        return Create(partnerId, TokenAudiences.PartnerLink);
    }

    /// <summary>Works for a year, or until the history has a new <paramref name="linkId"/>.</summary>
    public string CreateActivityLinkToken(string deviceId, string linkId)
    {
        return Create(deviceId, TokenAudiences.ActivityLink, linkId, _timeProvider.GetUtcNow().AddYears(1));
    }

    private string Create(string subject, string audience, string? id = null, DateTimeOffset? expires = null)
    {
        var claims = new Dictionary<string, object> { [JwtRegisteredClaimNames.Sub] = subject };

        if (id != null)
        {
            claims[JwtRegisteredClaimNames.Jti] = id;
        }

        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = _options.Value.Issuer,
            Audience = audience,
            IssuedAt = _timeProvider.GetUtcNow().UtcDateTime,
            Expires = expires?.UtcDateTime,
            Claims = claims,
            SigningCredentials = _options.Value.GetSigningCredentials()
        });
    }
}
