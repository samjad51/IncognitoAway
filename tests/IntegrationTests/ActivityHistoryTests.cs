using System;
using System.Collections.Generic;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Repositories.Contexts;
using KeepItBlocked.Dtos.ActivityHistory;
using KeepItBlocked.Dtos.Devices;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.IntegrationTests;

public class ActivityHistoryTests : IClassFixture<ApiFactory>
{
    private readonly ApiFactory _factory;
    private readonly HttpClient _client;

    public ActivityHistoryTests(ApiFactory factory)
    {
        _factory = factory;
        _client = factory.CreateClient();
    }

    [Fact]
    public async Task Send_SavesPagesAndDeletesEntries()
    {
        var token = await Register();
        var deviceId = new JsonWebToken(token).Subject;
        await Send(HttpMethod.Post, "devices/activity-history/send-link", token, null, HttpStatusCode.NotFound);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token, Entries(1), HttpStatusCode.NotFound);
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);

        var link = await SendLink(token);

        var batches = Enumerable.Range(0, 6).Select(_ => Entries(100)).ToList();
        await Task.WhenAll(batches.Concat(batches).Select(x => Send(HttpMethod.Post, "devices/activity-history/sync", token, x, HttpStatusCode.NoContent)));
        var expected = batches.SelectMany(x => x.Entries).Select(x => x.Id).ToList();

        var first = await GetEntries(link, null);
        var second = await GetEntries(link, first.NextAfter);
        first.Entries.Should().HaveCount(500);
        second.NextAfter.Should().BeNull();
        first.Entries.Concat(second.Entries).Select(x => x.Id).Should().BeEquivalentTo(expected);

        await Send(HttpMethod.Post, "devices/activity-history/sync", token, new { deletedIds = expected.Take(100) }, HttpStatusCode.NoContent);
        var count = await CountEntries(deviceId);
        count.Should().Be(500);

        await Send(HttpMethod.Delete, "devices/activity-history", token, null, HttpStatusCode.NoContent);
        count = await CountEntries(deviceId);
        count.Should().Be(0);
    }

    [Fact]
    public async Task Save_WhenTheNewPartnerHasHadTooManyLinks_KeepsTheOldSettings()
    {
        var busyPartner = Settings();
        var otherToken = await Register();

        for (var i = 0; i < 5; i++)
        {
            await Send(HttpMethod.Post, "devices/activity-history", otherToken, busyPartner, HttpStatusCode.NoContent);
        }

        var token = await Register();
        await Send(HttpMethod.Post, "devices/activity-history", token, busyPartner, HttpStatusCode.TooManyRequests);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token, Entries(1), HttpStatusCode.NotFound);
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        var link = await SendLink(token);

        await Send(HttpMethod.Post, "devices/activity-history", token, busyPartner, HttpStatusCode.TooManyRequests);

        await Send(HttpMethod.Get, "activity-history", link, null, HttpStatusCode.OK);
        await SendLink(token);
    }

    [Fact]
    public async Task Delete_WhenDeviceIsDeleted_DeletesItsActivity()
    {
        var token = await Register();
        var deviceId = new JsonWebToken(token).Subject;
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token, Entries(1), HttpStatusCode.NoContent);
        var link = await SendLink(token);

        using var scope = _factory.Services.CreateScope();
        var devices = scope.ServiceProvider.GetRequiredService<IDevicesRepository>();
        var device = await devices.GetById(deviceId);
        await devices.Delete(device!);

        var count = await CountEntries(deviceId);
        count.Should().Be(0);
        await Send(HttpMethod.Get, "activity-history", link, null, HttpStatusCode.NotFound);
    }

    [Fact]
    public async Task KeepNewest_DeletesTheOldestEntries()
    {
        var token = await Register();
        var deviceId = new JsonWebToken(token).Subject;
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token, Entries(1), HttpStatusCode.NoContent);
        var newest = Entries(3);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token, newest, HttpStatusCode.NoContent);

        using var scope = _factory.Services.CreateScope();
        await scope.ServiceProvider.GetRequiredService<IActivityEntriesRepository>().KeepNewest(deviceId, 3);

        var link = await SendLink(token);
        var response = await GetEntries(link, null);
        response.Entries.Select(x => x.Id).Should().BeEquivalentTo(newest.Entries.Select(x => x.Id));
    }

    [Theory]
    [InlineData("POST", "devices/activity-history", "{}")]
    [InlineData("POST", "devices/activity-history/sync", """{"entries":[{"id":"0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d","ciphertext":"not encrypted"}]}""")]
    [InlineData("POST", "devices/activity-history/sync", """{"entries":[{"id":"1","ciphertext":"cccccccccccccccccccccccccccccccccccccccccccccc"}]}""")]
    [InlineData("POST", "devices/activity-history", """{"iterations":600000,"partnerEmail":"not an email"}""")]
    public async Task Send_WhenRequestIsInvalid_ReturnsBadRequest(string method, string path, string body)
    {
        var token = await Register();
        using var request = new HttpRequestMessage(new HttpMethod(method), path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        request.Content = new StringContent(body, new MediaTypeHeaderValue("application/json"));

        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);

        response.StatusCode.Should().Be(HttpStatusCode.BadRequest);
    }

    [Fact]
    public async Task Sync_WhenThereAreTooManyItems_ReturnsBadRequest()
    {
        var token = await Register();

        await Send(HttpMethod.Post, "devices/activity-history/sync", token, Entries(101), HttpStatusCode.BadRequest);
        await Send(HttpMethod.Post, "devices/activity-history/sync", token,
            new { deletedIds = Enumerable.Range(0, 101).Select(_ => Guid.NewGuid()) }, HttpStatusCode.BadRequest);
    }

    [Fact]
    public async Task GetEntries_WhenTokenIsNotALink_ReturnsUnauthorized()
    {
        var token = await Register();
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        var link = await SendLink(token);

        await Send(HttpMethod.Get, "activity-history", null, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "activity-history", token, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "activity-history", link[..^4] + "AAAA", null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Post, "devices/activity-history/send-link", link, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "activity-history", link, null, HttpStatusCode.OK);
        await Send(HttpMethod.Get, "activity-history/entries", null, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "activity-history/entries", token, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "activity-history/entries", link, null, HttpStatusCode.OK);
        await Send(HttpMethod.Get, "activity-history/entries?after=1", link, null, HttpStatusCode.BadRequest);
    }

    [Theory]
    [InlineData(1, HttpStatusCode.OK)]
    [InlineData(-1, HttpStatusCode.Unauthorized)]
    [InlineData(null, HttpStatusCode.Unauthorized)]
    public async Task Get_ChecksThatTheLinkHasNotExpired(int? expiresInHours, HttpStatusCode expected)
    {
        var token = await Register();
        await Send(HttpMethod.Post, "devices/activity-history", token, Settings(), HttpStatusCode.NoContent);
        var link = new JsonWebToken(await SendLink(token));

        var changed = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false }.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = link.Issuer,
            Audience = link.Audiences.Single(),
            Expires = expiresInHours == null ? null : DateTime.UtcNow.AddHours(expiresInHours.Value),
            Claims = new Dictionary<string, object> { ["sub"] = link.Subject, ["jti"] = link.Id },
            SigningCredentials = new SigningCredentials(ApiFactory.SigningKey, SecurityAlgorithms.EcdsaSha256)
        });

        await Send(HttpMethod.Get, "activity-history", changed, null, expected);
    }

    private static object Settings()
    {
        return new
        {
            iterations = 600_000,
            partnerEmail = $"{Guid.NewGuid()}@example.com"
        };
    }

    private static SyncActivityRequest Entries(int count)
    {
        return new SyncActivityRequest
        {
            Entries = Enumerable.Range(0, count)
                .Select(_ => new ActivityEntryDto { Id = Guid.NewGuid(), Ciphertext = new string('c', 60) })
                .ToList()
        };
    }

    private async Task<GetActivityEntriesResponse> GetEntries(string link, Guid? after)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, $"activity-history/entries?after={after}");
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", link);
        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        var body = await response.Content.ReadFromJsonAsync<GetActivityEntriesResponse>(TestContext.Current.CancellationToken);
        return body!;
    }

    /// <returns>The token in the link that was emailed.</returns>
    private async Task<string> SendLink(string deviceToken)
    {
        await Send(HttpMethod.Post, "devices/activity-history/send-link", deviceToken, null, HttpStatusCode.NoContent);
        var deviceId = new JsonWebToken(deviceToken).Subject;
        return _factory.Mail.Sent
            .Select(x => Regex.Match(x.Text, @"/activity\?token=(\S+)").Groups[1].Value)
            .Last(x => x != "" && new JsonWebToken(x).Subject == deviceId);
    }

    private async Task<int> CountEntries(string deviceId)
    {
        using var scope = _factory.Services.CreateScope();
        return await scope.ServiceProvider.GetRequiredService<ApplicationDbContext>().ActivityEntries
            .CountAsync(x => x.DeviceId == deviceId, TestContext.Current.CancellationToken);
    }

    private async Task<string> Register()
    {
        using var response = await _client.PostAsync("devices", null, TestContext.Current.CancellationToken);
        var body = await response.Content.ReadFromJsonAsync<RegisterDeviceResponse>(TestContext.Current.CancellationToken);
        return body!.Token;
    }

    private async Task Send(HttpMethod method, string path, string? token, object? body, HttpStatusCode expected)
    {
        using var request = new HttpRequestMessage(method, path);
        request.Headers.Authorization = token == null ? null : new AuthenticationHeaderValue("Bearer", token);
        request.Content = body == null ? null : JsonContent.Create(body);
        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(expected);
    }
}
