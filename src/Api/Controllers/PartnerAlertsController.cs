using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.PartnerAlerts;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("partner-alerts")]
public class PartnerAlertsController : ControllerBase
{
    private readonly IRequestContext _requestContext;
    private readonly PartnerAlertsService _service;

    public PartnerAlertsController(IRequestContext requestContext, PartnerAlertsService service)
    {
        _requestContext = requestContext;
        _service = service;
    }

    /// <summary>
    /// The Android app checks in here every 6 hours, and when something happens that the partner should know about.
    /// </summary>
    [HttpPost]
    [Authorize]
    public async Task<SyncDeviceResponse> Sync([Required] SyncDeviceRequest request)
    {
        return await _service.Sync(_requestContext.DeviceId, request, _requestContext.IpAddress);
    }

    /// <summary>Emails the invitation again to a partner who hasn't answered. Called by the Android app.</summary>
    [HttpPost("invitation")]
    [Authorize]
    public async Task<SyncDeviceResponse> ResendInvitation()
    {
        return await _service.ResendInvitation(_requestContext.DeviceId);
    }

    /// <summary>What a partner's link is for. The bearer token is the one in the link, which keeps it out of request logs.</summary>
    [HttpGet("invitation")]
    public async Task<PartnerInvitationResponse> GetInvitation()
    {
        return await _service.GetInvitation(Request.GetBearerToken());
    }

    /// <summary>The partner accepting or stopping alerts.</summary>
    [HttpPut("invitation")]
    public async Task<PartnerInvitationResponse> Respond([Required] RespondToInvitationRequest request)
    {
        return await _service.Respond(Request.GetBearerToken(), request.Answer!.Value);
    }
}
