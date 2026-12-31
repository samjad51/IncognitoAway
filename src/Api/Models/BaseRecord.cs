using System;

namespace KeepItBlocked.Api.Models;

public class BaseRecord
{
    public string? Id { get; set; }
    public DateTimeOffset CreatedAt { get; set; }
    public DateTimeOffset UpdatedAt { get; set; }
}
