using System;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Security.Cryptography;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Repositories;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.IntegrationTests;

public class PartnerAlertsTests : IClassFixture<ApiFactory>
{
    private readonly ApiFactory _factory;
    private readonly HttpClient _client;
    private readonly string _phoneToken = Base64UrlEncoder.Encode(RandomNumberGenerator.GetBytes(32));
    private readonly string _partnerEmail = $"{Guid.NewGuid():N}@example.com";

    public PartnerAlertsTests(ApiFactory factory)
    {
        _factory = factory;
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task Sync_WhenRequestsOverlap_SendsEachEmailOnce()
    {
        var firstSyncs = await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Sync()));
        firstSyncs.Should().AllSatisfy(x => x.Should().Be("""{"status":"pending"}"""));
        var confirmation = SentToPartner().Should().ContainSingle().Subject;

        var linkToken = Regex.Match(confirmation.Text, @"token=(\S+)").Groups[1].Value;
        var accepted = await Send(HttpMethod.Put, "partner-alerts/invitation", linkToken, new { answer = "confirmed" });
        accepted.Should().Be("""{"name":"Alex","status":"confirmed"}""");

        var phoneEvent = new { id = "event-001", type = "PROTECTION_REDUCED", detail = "WEB_FILTER", at = 0 };
        await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Sync(phoneEvent)));
        SentToPartner().Should().HaveCount(2);
    }

    [Fact]
    public async Task TryUse_WhenLimitIsReached_RefusesUntilTheWindowPasses()
    {
        using var scope = _factory.Services.CreateScope();
        var repository = scope.ServiceProvider.GetRequiredService<IRateLimitsRepository>();
        var key = Guid.NewGuid().ToString();

        var first = await repository.TryUse(key, 2, TimeSpan.FromHours(1));
        var second = await repository.TryUse(key, 2, TimeSpan.FromHours(1));
        var third = await repository.TryUse(key, 2, TimeSpan.FromHours(1));
        var afterWindow = await repository.TryUse(key, 2, TimeSpan.Zero);

        new[] { first, second, third, afterWindow }.Should().Equal(true, true, false, true);
    }

    [Theory]
    [InlineData("partner-alerts", "{}", HttpStatusCode.BadRequest)]
    [InlineData("partner-alerts", """{"partnerEmail":"","events":[]}""", HttpStatusCode.Unauthorized)]
    [InlineData("unlock-codes", """{"partnerEmail":"nope"}""", HttpStatusCode.BadRequest)]
    public async Task Post_WhenRequestIsInvalid_ReturnsError(string path, string body, HttpStatusCode expected)
    {
        using var content = new StringContent(body, new MediaTypeHeaderValue("application/json"));

        using var response = await _client.PostAsync(path, content, TestContext.Current.CancellationToken);

        response.StatusCode.Should().Be(expected);
    }

    [Fact]
    public async Task GetKeys_ReturnsWhatTheAppParses()
    {
        var body = await _client.GetStringAsync("unlock-codes/keys", TestContext.Current.CancellationToken);

        body.Should().StartWith("""{"keys":[{"kid":"BUxn4YPKD23u5hw_","x":"Ff1vQ3""").And.Contain("\"kty\":\"EC\",\"crv\":\"P-256\"");
    }

    private Task<string> Sync(params object[] events)
    {
        return Send(HttpMethod.Post, "partner-alerts", _phoneToken, new { partnerEmail = _partnerEmail, name = "Alex", events, utcOffsetMinutes = 0 });
    }

    private async Task<string> Send(HttpMethod method, string path, string token, object body)
    {
        using var request = new HttpRequestMessage(method, path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        request.Content = JsonContent.Create(body);
        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        return await response.Content.ReadAsStringAsync(TestContext.Current.CancellationToken);
    }

    private KeepItBlocked.Api.EmailTemplates.Email[] SentToPartner()
    {
        return _factory.Mail.Sent.Where(x => x.To == _partnerEmail).ToArray();
    }
}
