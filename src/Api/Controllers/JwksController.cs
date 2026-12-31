using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Dtos.UnlockCodes;
using Microsoft.AspNetCore.Mvc;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("jwks")]
public class JwksController : ControllerBase
{
    /// <summary>The public keys that the Android app checks unlock codes with. Cached briefly, so a removed key soon stops working.</summary>
    [HttpGet]
    [ResponseCache(Duration = 300)]
    public JsonWebKeySetResponse GetKeys()
    {
        return new JsonWebKeySetResponse { Keys = UnlockPublicKeys.All };
    }
}
