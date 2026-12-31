using System.Net.Http;
using System.Net.Http.Json;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Proxies;

/// <summary>Sends to Mailpit, which shows emails in a web page and never delivers them.</summary>
public class LocalMailProxy : IMailProxy
{
    private readonly HttpClient _httpClient;
    private readonly IOptions<SystemEmailOptions> _options;

    public LocalMailProxy(HttpClient httpClient, IOptions<SystemEmailOptions> options)
    {
        _httpClient = httpClient;
        _options = options;
    }

    public async Task SendEmail(Email email)
    {
        using var response = await _httpClient.PostAsJsonAsync("api/v1/send", new
        {
            From = new { Email = _options.Value.FromAddress, Name = _options.Value.FromName },
            To = new[] { new { Email = email.To } },
            email.Subject,
            email.Text,
            email.Html
        });
        response.EnsureSuccessStatusCode();
    }
}
