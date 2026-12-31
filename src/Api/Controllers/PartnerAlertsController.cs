using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.PartnerAlerts;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("partner-alerts")]
public class PartnerAlertsController : ControllerBase
{
    private readonly PartnerAlertsService _service;

    public PartnerAlertsController(PartnerAlertsService service)
    {
        _service = service;
    }

    /// <summary>
    /// The Android app checks in here every 6 hours, and when something happens that the partner should know about.
    /// The bearer token is one the phone made for itself.
    /// </summary>
    [HttpPost]
    public async Task<SyncPhoneResponse> Sync([Required] SyncPhoneRequest request)
    {
        var ipAddress = HttpContext.Connection.RemoteIpAddress?.ToString() ?? "unknown";
        return await _service.Sync(Request.GetBearerToken(), request, ipAddress);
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
