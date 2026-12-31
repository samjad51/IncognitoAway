using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.Devices;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("devices")]
public class DevicesController : ControllerBase
{
    private readonly IRequestContext _requestContext;
    private readonly DevicesService _service;

    public DevicesController(IRequestContext requestContext, DevicesService service)
    {
        _requestContext = requestContext;
        _service = service;
    }

    /// <summary>Registers a device and returns the token it checks in with.</summary>
    [HttpPost]
    public async Task<RegisterDeviceResponse> Register()
    {
        return await _service.Register(_requestContext.IpAddress);
    }
}
