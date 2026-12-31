using System.Collections.Generic;
using KeepItBlocked.Dtos.UnlockCodes;

namespace KeepItBlocked.Api.Configuration.Constants;

/// <summary>
/// Public keys that verify unlock codes. The Android app has the same key built in (UnlockKeys.kt) for when it can't
/// reach this API.
/// </summary>
public static class UnlockPublicKeys
{
    public static readonly IReadOnlyList<PublicJsonWebKey> All =
    [
        new()
        {
            Kid = "BUxn4YPKD23u5hw_",
            X = "Ff1vQ3JevhLe-uHHm32C2FaXE0AfNKajCnDeuL0s2AY",
            Y = "Meir794GGVk17ZX7298pFWp-WC42s8y-tlFag3yd8RI"
        }
    ];
}
