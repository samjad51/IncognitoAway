using System;
using System.Collections.Generic;
using KeepItBlocked.Api.Configuration.Options;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

public class AccessTokensService
{
    private readonly IOptions<DeviceTokenOptions> _options;
    private readonly TimeProvider _timeProvider;

    public AccessTokensService(IOptions<DeviceTokenOptions> options, TimeProvider timeProvider)
    {
        _options = options;
        _timeProvider = timeProvider;
    }

    public string CreateDeviceToken(string deviceId)
    {
        return Create(deviceId, DeviceTokenOptions.Audience);
    }

    public string CreatePartnerLinkToken(string partnerId)
    {
        return Create(partnerId, DeviceTokenOptions.PartnerLinkAudience);
    }

    private string Create(string subject, string audience)
    {
        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = _options.Value.Issuer,
            Audience = audience,
            IssuedAt = _timeProvider.GetUtcNow().UtcDateTime,
            Claims = new Dictionary<string, object> { [JwtRegisteredClaimNames.Sub] = subject },
            SigningCredentials = new SigningCredentials(_options.Value.GetSecurityKey(), SecurityAlgorithms.HmacSha256)
        });
    }
}
