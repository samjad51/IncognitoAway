namespace KeepItBlocked.Dtos.ActivityHistory;

/// <summary>What a browser needs, with the app password, to decrypt a device's activity.</summary>
public class GetActivityHistoryResponse
{
    /// <summary>Also the salt that makes the key, and part of what each entry is tied to.</summary>
    public required string DeviceId { get; set; }

    /// <summary>PBKDF2 iterations.</summary>
    public required int Iterations { get; set; }
}
