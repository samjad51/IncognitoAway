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

    [HttpPost]
    public async Task<AcceptedResult> Create([Required] CreateUnlockCodeRequest request)
    {
        await _service.Send(request);
        return Accepted();
    }
}
