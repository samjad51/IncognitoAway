namespace KeepItBlocked.Dtos.Devices;

public class RegisterDeviceResponse
{
    /// <summary>A JWT that identifies the device. It doesn't expire.</summary>
    public required string Token { get; set; }
}
