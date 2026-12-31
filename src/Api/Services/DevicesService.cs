using System;
using System.Collections.Generic;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Dtos.Devices;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

public class DevicesService
{
    private const int NewDevicesPerIpPerHour = 30;

    private readonly IDevicesRepository _devicesRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly IOptions<DeviceTokenOptions> _options;
    private readonly TimeProvider _timeProvider;

    public DevicesService(
        IDevicesRepository devicesRepository,
        IRateLimitsRepository rateLimitsRepository,
        IOptions<DeviceTokenOptions> options,
        TimeProvider timeProvider)
    {
        _devicesRepository = devicesRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _options = options;
        _timeProvider = timeProvider;
    }

    public async Task<RegisterDeviceResponse> Register(string ipAddress)
    {
        if (!await _rateLimitsRepository.TryUse($"new-device-ip:{ipAddress}", NewDevicesPerIpPerHour, TimeSpan.FromHours(1)))
        {
            throw new TooManyRequestsException();
        }

        var device = await _devicesRepository.Create(new Device { LastSeenAt = _timeProvider.GetUtcNow() });
        return new RegisterDeviceResponse { Token = CreateToken(device.Id!) };
    }

    private string CreateToken(string deviceId)
    {
        // Tokens don't expire, so a device that was off for a long time can still check in.
        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = _options.Value.Issuer,
            Audience = DeviceTokenOptions.Audience,
            IssuedAt = _timeProvider.GetUtcNow().UtcDateTime,
            Claims = new Dictionary<string, object> { [JwtRegisteredClaimNames.Sub] = deviceId },
            SigningCredentials = new SigningCredentials(_options.Value.GetSecurityKey(), SecurityAlgorithms.HmacSha256)
        });
    }
}
