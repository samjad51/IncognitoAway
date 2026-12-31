using System.ComponentModel.DataAnnotations;
using System.Threading.Tasks;
using KeepItBlocked.Api.Services;
using KeepItBlocked.Dtos.UnlockCodes;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("unlock-codes")]
public class UnlockCodesController : ControllerBase
{
    private readonly UnlockCodesService _service;

    public UnlockCodesController(UnlockCodesService service)
    {
        _service = service;
    }

    /// <summary>Emails an unlock code to an accountability partner.</summary>
    [HttpPost]
    public async Task<AcceptedResult> Create([Required] CreateUnlockCodeRequest request)
    {
        await _service.Send(request);
        return Accepted();
    }

    /// <summary>The public keys that the Android app checks unlock codes with. Cached briefly, so a removed key soon stops working.</summary>
    [HttpGet("keys")]
    [ResponseCache(Duration = 300)]
    public JsonWebKeySetResponse GetKeys()
    {
        return new JsonWebKeySetResponse { Keys = UnlockCodesService.PublicKeys };
    }
}
