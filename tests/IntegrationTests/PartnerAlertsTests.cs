using System;
using System.Collections.Generic;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Repositories.Contexts;
using KeepItBlocked.Dtos.Devices;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.IntegrationTests;

public class PartnerAlertsTests : IClassFixture<ApiFactory>
{
    private readonly ApiFactory _factory;
    private readonly HttpClient _client;
    private readonly string _partnerEmail = $"{Guid.NewGuid():N}@example.com";

    public PartnerAlertsTests(ApiFactory factory)
    {
        _factory = factory;
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task Sync_WhenRequestsOverlap_SendsEachEmailOnce()
    {
        var deviceToken = await Register();
        var firstSyncs = await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Sync(deviceToken)));
        firstSyncs.Should().AllSatisfy(x => x.Should().Be("""{"status":"pending"}"""));
        var confirmation = SentToPartner().Should().ContainSingle().Subject;

        var linkToken = Regex.Match(confirmation.Text, @"token=(\S+)").Groups[1].Value;
        var accepted = await Send(HttpMethod.Put, "partner-alerts/invitation", linkToken, new { answer = "confirmed" });
        accepted.Should().Be("""{"name":"Alex","status":"confirmed"}""");

        var deviceEvent = new { id = "event-001", type = "PROTECTION_REDUCED", detail = "WEB_FILTER", at = 0 };
        await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Sync(deviceToken, deviceEvent)));
        SentToPartner().Should().HaveCount(2);

        using var scope = _factory.Services.CreateScope();
        var dbContext = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>();
        var userManager = scope.ServiceProvider.GetRequiredService<UserManager<User>>();
        var device = await dbContext.Devices.SingleAsync(x => x.PartnerEmail == _partnerEmail, TestContext.Current.CancellationToken);
        var events = dbContext.DeviceEvents.Where(x => x.DeviceId == device.Id);
        var saved = await events.AsNoTracking().SingleAsync(TestContext.Current.CancellationToken);
        (saved.Id, saved.Type, saved.Detail).Should().Be(("event-001", "PROTECTION_REDUCED", "WEB_FILTER"));

        var user = new User { UserName = _partnerEmail, Email = _partnerEmail };
        var created = await userManager.CreateAsync(user);
        created.Succeeded.Should().BeTrue();
        device.PartnerUserId = user.Id;
        await dbContext.SaveChangesAsync(TestContext.Current.CancellationToken);

        await Send(HttpMethod.Post, "partner-alerts", deviceToken, new { partnerEmail = "", events = Array.Empty<object>() });
        var remaining = await events.CountAsync(TestContext.Current.CancellationToken);
        remaining.Should().Be(0);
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
    [InlineData("partner-alerts", """{"partnerEmail":"not an email","name":"Alex","events":[]}""", HttpStatusCode.BadRequest)]
    [InlineData("partner-alerts", """{"partnerEmail":" ","name":"Alex","events":[]}""", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", "{}", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", """{"partnerEmail":""}""", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", """{"partnerEmail":"nope"}""", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", """{"partnerEmail":"a@example"}""", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", """{"partnerEmail":"a@b@example.com"}""", HttpStatusCode.BadRequest)]
    [InlineData("unlock-codes", """{"partnerEmail":"a@example.com, b@example.com"}""", HttpStatusCode.BadRequest)]
    public async Task Post_WhenRequestIsInvalid_ReturnsError(string path, string body, HttpStatusCode expected)
    {
        var deviceToken = await Register();
        using var request = new HttpRequestMessage(HttpMethod.Post, path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", deviceToken);
        request.Content = new StringContent(body, new MediaTypeHeaderValue("application/json"));

        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);

        response.StatusCode.Should().Be(expected);
    }

    [Theory]
    [InlineData("partner-alerts")]
    [InlineData("partner-alerts/invitation")]
    public async Task Post_WhenDeviceTokenIsNotOurs_ReturnsUnauthorized(string path)
    {
        const string issuer = "https://api.prod.keepitblocked.com";
        const string audience = "keep-it-blocked-device";
        const string key = "local-only-device-token-signing-key";
        string?[] tokens =
        [
            null,
            "not-a-jwt",
            CreateToken(issuer, audience, "another-signing-key-of-enough-length"),
            CreateToken("https://example.com", audience, key),
            CreateToken(issuer, "incognito-away-unlock", key),
            CreateToken(issuer, audience, key) // for a device that doesn't exist
        ];

        foreach (var token in tokens)
        {
            using var request = new HttpRequestMessage(HttpMethod.Post, path);
            request.Headers.Authorization = token == null ? null : new AuthenticationHeaderValue("Bearer", token);
            request.Content = JsonContent.Create(new { partnerEmail = "", events = Array.Empty<object>() });

            using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);
            var body = await response.Content.ReadAsStringAsync(TestContext.Current.CancellationToken);

            response.StatusCode.Should().Be(HttpStatusCode.Unauthorized);
            body.Should().Contain("UNAUTHORIZED");
        }
    }

    [Fact]
    public async Task GetKeys_ReturnsWhatTheAppParses()
    {
        var body = await _client.GetStringAsync("jwks", TestContext.Current.CancellationToken);

        body.Should().StartWith("""{"keys":[{"kid":"BUxn4YPKD23u5hw_","x":"Ff1vQ3""").And.Contain("\"kty\":\"EC\",\"crv\":\"P-256\"");
    }

    private async Task<string> Register()
    {
        using var response = await _client.PostAsync("devices", null, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        var body = await response.Content.ReadFromJsonAsync<RegisterDeviceResponse>(TestContext.Current.CancellationToken);
        return body!.Token;
    }

    private static string CreateToken(string issuer, string audience, string key)
    {
        return new JsonWebTokenHandler().CreateToken(new SecurityTokenDescriptor
        {
            Issuer = issuer,
            Audience = audience,
            Claims = new Dictionary<string, object> { ["sub"] = Guid.NewGuid().ToString() },
            SigningCredentials = new SigningCredentials(
                new SymmetricSecurityKey(Encoding.UTF8.GetBytes(key)), SecurityAlgorithms.HmacSha256)
        });
    }

    private Task<string> Sync(string deviceToken, params object[] events)
    {
        return Send(HttpMethod.Post, "partner-alerts", deviceToken, new { partnerEmail = _partnerEmail, name = "Alex", events, utcOffsetMinutes = 0 });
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
