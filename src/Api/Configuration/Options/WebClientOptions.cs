namespace KeepItBlocked.Api.Configuration.Options;

public class WebClientOptions
{
    /// <summary>Address of the web app, used to build links in emails.</summary>
    public required string BaseUrl { get; set; }
}
