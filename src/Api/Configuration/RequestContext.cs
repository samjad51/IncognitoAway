using System.Security.Claims;
using KeepItBlocked.Api.Exceptions;
using Microsoft.AspNetCore.Http;
using Microsoft.IdentityModel.JsonWebTokens;

namespace KeepItBlocked.Api.Configuration;

public interface IRequestContext
{
    /// <summary>The device whose token the request was sent with.</summary>
    /// <exception cref="UnauthorizedException">The request has no device token.</exception>
    string DeviceId { get; }

    string IpAddress { get; }
}

public class RequestContext : IRequestContext
{
    private readonly IHttpContextAccessor _httpContextAccessor;

    public RequestContext(IHttpContextAccessor httpContextAccessor)
    {
        _httpContextAccessor = httpContextAccessor;
    }

    public string DeviceId =>
        _httpContextAccessor.HttpContext?.User.FindFirstValue(JwtRegisteredClaimNames.Sub) ?? throw new UnauthorizedException();

    public string IpAddress => _httpContextAccessor.HttpContext?.Connection.RemoteIpAddress?.ToString() ?? "unknown";
}
