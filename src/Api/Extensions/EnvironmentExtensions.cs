using System;
using Microsoft.Extensions.Hosting;

namespace KeepItBlocked.Api.Extensions;

public static class EnvironmentExtensions
{
    public static bool IsAws(this IHostEnvironment environment)
    {
        return environment.EnvironmentName.StartsWith("Aws", StringComparison.OrdinalIgnoreCase);
    }

    public static bool IsProd(this IHostEnvironment environment)
    {
        return environment.EnvironmentName.Contains("Prod", StringComparison.OrdinalIgnoreCase);
    }
}
