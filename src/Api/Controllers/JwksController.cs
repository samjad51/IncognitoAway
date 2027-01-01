using System.Linq;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Dtos.UnlockCodes;
using Microsoft.AspNetCore.Mvc;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Controllers;

[ApiController]
[Route("jwks")]
public class JwksController : ControllerBase
{
    private readonly IOptions<TokenSigningOptions> _options;

    public JwksController(IOptions<TokenSigningOptions> options)
    {
        _options = options;
    }

    /// <summary>The public keys that the Android app checks unlock codes with.</summary>
    [HttpGet]
    [ResponseCache(Duration = 300)]
    public JsonWebKeySetResponse GetKeys()
    {
        return new JsonWebKeySetResponse
        {
            Keys =
            [
                .. _options.Value.GetKeys().Select(x => new PublicJsonWebKey
                {
                    Kid = x.Kid,
                    Kty = x.Kty,
                    Alg = TokenSigningOptions.GetAlgorithm(x),
                    Crv = x.Crv,
                    X = x.X,
                    Y = x.Y,
                    N = x.N,
                    E = x.E
                })
            ]
        };
    }
}
