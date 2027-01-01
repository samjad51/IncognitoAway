using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.Devices;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("devices")]
public class DevicesController : ControllerBase
{
    private readonly IRequestContext _requestContext;
    private readonly DevicesService _devicesService;

    public DevicesController(IRequestContext requestContext, DevicesService devicesService)
    {
        _requestContext = requestContext;
        _devicesService = devicesService;
    }

    [HttpPost]
    public async Task<RegisterDeviceResponse> Register()
    {
        return await _devicesService.Register(_requestContext.IpAddress);
    }

    [HttpPost("sync")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status202Accepted)]
    public async Task<AcceptedResult> Sync([Required] SyncDeviceRequest request)
    {
        await _devicesService.Sync(_requestContext.DeviceId, request);
        return Accepted();
    }

    [HttpGet("partner")]
    [Authorize]
    public async Task<GetPartnerResponse> GetPartner()
    {
        return await _devicesService.GetPartner(_requestContext.DeviceId);
    }

    [HttpPost("partner")]
    [HttpPut("partner")]
    [Authorize]
    public async Task<SetPartnerResponse> SetPartner([Required] SetPartnerRequest request)
    {
        return await _devicesService.SetPartner(_requestContext.DeviceId, request, _requestContext.IpAddress);
    }

    [HttpDelete("partner")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    public async Task<NoContentResult> RemovePartner()
    {
        await _devicesService.RemovePartner(_requestContext.DeviceId);
        return NoContent();
    }
}
