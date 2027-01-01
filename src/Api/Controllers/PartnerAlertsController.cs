using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Constants;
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

    /// <summary>What a partner's link is for. The bearer token is the one in the link, which keeps it out of request logs.</summary>
    [HttpGet("invitation")]
    [Authorize(AuthenticationSchemes = AuthenticationSchemes.PartnerLink)]
    public async Task<PartnerInvitationResponse> GetInvitation()
    {
        return await _service.GetInvitation(_requestContext.PartnerId);
    }

    /// <summary>The partner accepting or stopping alerts.</summary>
    [HttpPut("invitation")]
    [Authorize(AuthenticationSchemes = AuthenticationSchemes.PartnerLink)]
    public async Task<PartnerInvitationResponse> Respond([Required] RespondToInvitationRequest request)
    {
        return await _service.Respond(_requestContext.PartnerId, request.Answer!.Value);
    }

    [HttpPost("resend-partner-invitation")]
    [Authorize]
    public async Task<ResendPartnerInvitationResponse> ResendPartnerInvitation()
    {
        return await _service.ResendPartnerInvitation(_requestContext.DeviceId);
    }
}
