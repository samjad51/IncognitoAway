using System;
using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.ActivityHistory;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Http;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

/// <summary>Devices use the endpoints under devices/activity-history, and the website uses those under activity-history.</summary>
[ApiController]
public class ActivityHistoryController : ControllerBase
{
    private readonly IRequestContext _requestContext;
    private readonly ActivityHistoryService _service;

    public ActivityHistoryController(IRequestContext requestContext, ActivityHistoryService service)
    {
        _requestContext = requestContext;
        _service = service;
    }

    [HttpPost("devices/activity-history")]
    [HttpPut("devices/activity-history")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    public async Task<NoContentResult> Save([Required] ConfigureActivityHistoryRequest request)
    {
        await _service.Save(_requestContext.DeviceId, request);
        return NoContent();
    }

    [HttpPost("devices/activity-history/send-link")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    public async Task<NoContentResult> SendLink()
    {
        await _service.SendLink(_requestContext.DeviceId);
        return NoContent();
    }

    [HttpDelete("devices/activity-history")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    public async Task<NoContentResult> Delete()
    {
        await _service.Delete(_requestContext.DeviceId);
        return NoContent();
    }

    [HttpPost("devices/activity-history/sync")]
    [Authorize]
    [ProducesResponseType(StatusCodes.Status204NoContent)]
    public async Task<NoContentResult> Sync([Required] SyncActivityRequest request)
    {
        await _service.Sync(_requestContext.DeviceId, request);
        return NoContent();
    }

    [HttpGet("activity-history")]
    [Authorize(AuthenticationSchemes = AuthenticationSchemes.ActivityLink)]
    public async Task<GetActivityHistoryResponse> Get()
    {
        return await _service.Get(_requestContext.ActivityLink);
    }

    [HttpGet("activity-history/entries")]
    [Authorize(AuthenticationSchemes = AuthenticationSchemes.ActivityLink)]
    public async Task<GetActivityEntriesResponse> GetEntries(Guid? after)
    {
        return await _service.GetEntries(_requestContext.ActivityLink, after);
    }
}
