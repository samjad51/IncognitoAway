using System.ComponentModel.DataAnnotations;
using System.Text;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Configuration.Options;

public class DeviceTokenOptions
{
    public const string Audience = "keep-it-blocked-device";
    public const string PartnerLinkAudience = "keep-it-blocked-partner-link";

    [Required]
    public required string Issuer { get; set; }

    /// <summary>The secret that signs and checks device tokens and partner links. Changing it makes every device register again.</summary>
    [Required]
    [MinLength(32)]
    public required string SigningKey { get; set; }

    public SymmetricSecurityKey GetSecurityKey()
    {
        return new SymmetricSecurityKey(Encoding.UTF8.GetBytes(SigningKey));
    }
}
