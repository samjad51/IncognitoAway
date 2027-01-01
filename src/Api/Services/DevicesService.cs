using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading.Tasks;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Dtos.Devices;

namespace KeepItBlocked.Api.Services;

public class DevicesService
{
    private const int NewDevicesPerIpPerHour = 30;
    private const int NewPartnersPerIpPerHour = 30;
    private const int MaxEvents = 50;

    private readonly IDevicesRepository _devicesRepository;
    private readonly IPartnersRepository _partnersRepository;
    private readonly IDeviceEventsRepository _deviceEventsRepository;
    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly PartnerAlertsService _partnerAlertsService;
    private readonly AccessTokensService _accessTokensService;
    private readonly TimeProvider _timeProvider;

    public DevicesService(
        IDevicesRepository devicesRepository,
        IPartnersRepository partnersRepository,
        IDeviceEventsRepository deviceEventsRepository,
        IRateLimitsRepository rateLimitsRepository,
        PartnerAlertsService partnerAlertsService,
        AccessTokensService accessTokensService,
        TimeProvider timeProvider)
    {
        _devicesRepository = devicesRepository;
        _partnersRepository = partnersRepository;
        _deviceEventsRepository = deviceEventsRepository;
        _rateLimitsRepository = rateLimitsRepository;
        _partnerAlertsService = partnerAlertsService;
        _accessTokensService = accessTokensService;
        _timeProvider = timeProvider;
    }

    public async Task<RegisterDeviceResponse> Register(string ipAddress)
    {
        if (!await _rateLimitsRepository.TryUse($"new-device-ip:{ipAddress}", NewDevicesPerIpPerHour, TimeSpan.FromHours(1)))
        {
            throw new TooManyRequestsException();
        }

        var device = await _devicesRepository.Create(new Device { LastSeenAt = _timeProvider.GetUtcNow() });
        return new RegisterDeviceResponse { Token = _accessTokensService.CreateDeviceToken(device.Id!) };
    }

    public async Task Sync(string deviceId, SyncDeviceRequest request)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);
            device.LastSeenAt = _timeProvider.GetUtcNow();
            await _devicesRepository.Update(device);
            await SaveEvents(device, request.Events);
            return device;
        });
    }

    public async Task<GetPartnerResponse> GetPartner(string deviceId)
    {
        var device = await GetDevice(deviceId);
        return new GetPartnerResponse { Status = device.GetPartnerStatus() };
    }

    public async Task<SetPartnerResponse> SetPartner(string deviceId, SetPartnerRequest request, string ipAddress)
    {
        var email = request.PartnerEmail.NormaliseEmail();

        var status = await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);

            if (device.Partner?.Email != email)
            {
                await ReplacePartner(device, email, ipAddress);
            }

            device.Name = request.Name.Trim();
            device.LastSeenAt = _timeProvider.GetUtcNow();
            await _devicesRepository.Update(device);
            await _partnerAlertsService.NotifyInvitation(device);
            return device.GetPartnerStatus();
        });

        return new SetPartnerResponse { Status = status };
    }

    public async Task RemovePartner(string deviceId)
    {
        await _devicesRepository.WithLock(deviceId, async () =>
        {
            var device = await GetDevice(deviceId);
            await DeletePartner(device);
            device.Name = null;
            return await _devicesRepository.Update(device);
        });
    }

    /// <exception cref="UnauthorizedException">The device was deleted, so it has to register again.</exception>
    private async Task<Device> GetDevice(string deviceId)
    {
        var device = await _devicesRepository.GetById(deviceId);

        if (device == null)
        {
            throw new UnauthorizedException();
        }

        return device;
    }

    private async Task SaveEvents(Device device, IEnumerable<SyncDeviceRequest.Event> deviceEvents)
    {
        if (device.Partner == null)
        {
            // No-one to notify, so don't save the events.
            return;
        }

        var received = deviceEvents
            .Take(MaxEvents)
            .Select(x => x.ToDeviceEvent(device.Id!))
            .DistinctBy(x => x.Id)
            .ToList();

        if (received.Count == 0)
        {
            return;
        }

        var existingIds = await _deviceEventsRepository.GetExistingIds(device.Id!, [.. received.Select(x => x.Id)]);
        var events = received.ExceptBy(existingIds, x => x.Id).ToList();

        if (events.Count == 0)
        {
            return;
        }

        await _deviceEventsRepository.Create(events);
        await _partnerAlertsService.NotifyEvents(device, events);
    }

    private async Task ReplacePartner(Device device, string email, string ipAddress)
    {
        if (!await _rateLimitsRepository.TryUse($"new-partner-ip:{ipAddress}", NewPartnersPerIpPerHour, TimeSpan.FromHours(1)))
        {
            throw new TooManyRequestsException();
        }

        await DeletePartner(device);

        device.Partner = await _partnersRepository.Create(new Partner
        {
            DeviceId = device.Id!,
            Email = email
        });
    }

    /// <summary>Deletes the partner, if there is one, and the events saved for them.</summary>
    private async Task DeletePartner(Device device)
    {
        if (device.Partner == null)
        {
            return;
        }

        await _partnerAlertsService.NotifyRemoved(device);
        await _deviceEventsRepository.DeleteByDevice(device.Id!);
        await _partnersRepository.Delete(device.Partner);
        device.Partner = null;
    }
}
