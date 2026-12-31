using System;
using Microsoft.AspNetCore.Identity;

namespace KeepItBlocked.Api.Models;

/// <summary>An accountability partner with an account.</summary>
public class User : IdentityUser
{
    public DateTimeOffset CreatedAt { get; set; }
    public DateTimeOffset UpdatedAt { get; set; }
}
