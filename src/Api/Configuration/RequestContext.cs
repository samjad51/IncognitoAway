using System.Security.Claims;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Exceptions;
using Microsoft.AspNetCore.Http;
using Microsoft.IdentityModel.JsonWebTokens;

namespace KeepItBlocked.Api.Configuration;

public interface IRequestContext
{
    /// <exception cref="UnauthorizedException">The request has no device token.</exception>
    string DeviceId { get; }

    /// <exception cref="UnauthorizedException">The request has no partner link token.</exception>
    string PartnerId { get; }

    string IpAddress { get; }
}

public class RequestContext : IRequestContext
{
    private readonly IHttpContextAccessor _httpContextAccessor;

    public RequestContext(IHttpContextAccessor httpContextAccessor)
    {
        _httpContextAccessor = httpContextAccessor;
    }

    public string DeviceId => GetSubject(TokenAudiences.Device);

    public string PartnerId => GetSubject(TokenAudiences.PartnerLink);

    public string IpAddress => _httpContextAccessor.HttpContext?.Connection.RemoteIpAddress?.ToString() ?? "unknown";

    private string GetSubject(string audience)
    {
        var user = _httpContextAccessor.HttpContext?.User;

        if (user == null || !user.HasClaim(JwtRegisteredClaimNames.Aud, audience))
        {
            throw new UnauthorizedException();
        }

        return user.FindFirstValue(JwtRegisteredClaimNames.Sub) ?? throw new UnauthorizedException();
    }
}
