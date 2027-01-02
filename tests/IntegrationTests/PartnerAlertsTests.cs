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
using KeepItBlocked.Api.Models;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Api.Repositories.Contexts;
using KeepItBlocked.Api.Services;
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
    public async Task Send_WhenRequestsOverlap_SendsEachEmailOnce()
    {
        var deviceToken = await Register();
        var partner = new { partnerEmail = _partnerEmail, name = "Alex" };
        var responses = await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Send(HttpMethod.Put, "devices/partner", deviceToken, partner)));
        responses.Should().AllSatisfy(x => x.Should().Be("""{"status":"pending"}"""));
        var confirmation = SentToPartner().Should().ContainSingle().Subject;

        var linkToken = Regex.Match(confirmation.Text, @"token=(\S+)").Groups[1].Value;
        var accepted = await Send(HttpMethod.Put, "partner-alerts/invitation", linkToken, new { answer = "confirmed" });
        accepted.Should().Be("""{"name":"Alex","status":"confirmed"}""");

        var deviceEvent = new { id = Guid.NewGuid(), category = "protectionReduced", detail = "webFilter", at = "1970-01-01T00:00:00+11:00" };
        await Task.WhenAll(Enumerable.Range(0, 5).Select(_ => Sync(deviceToken, deviceEvent)));
        SentToPartner().Should().ContainSingle();
        var deviceId = new JsonWebToken(deviceToken).Subject;
        var queued = _factory.EventsQueue.DeviceIds.Where(x => x == deviceId).ToList();
        queued.Should().HaveCount(5);
        await Task.WhenAll(queued.Select(NotifyDueEvents));
        SentToPartner().Should().HaveCount(2);

        using var scope = _factory.Services.CreateScope();
        var dbContext = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>();
        var userManager = scope.ServiceProvider.GetRequiredService<UserManager<User>>();
        var device = await dbContext.Devices.Include(x => x.Partner).SingleAsync(x => x.Partner!.Email == _partnerEmail, TestContext.Current.CancellationToken);
        var events = dbContext.DeviceEvents.Where(x => x.DeviceId == device.Id);
        var saved = await events.AsNoTracking().SingleAsync(TestContext.Current.CancellationToken);
        (saved.Id, saved.Category, saved.Detail).Should().Be(
            (deviceEvent.id.ToString(), DeviceEvent.EventCategory.ProtectionReduced, DeviceEvent.EventDetail.WebFilter));

        var user = new User { UserName = _partnerEmail, Email = _partnerEmail };
        var created = await userManager.CreateAsync(user);
        created.Succeeded.Should().BeTrue();
        device.Partner!.UserId = user.Id;
        await dbContext.SaveChangesAsync(TestContext.Current.CancellationToken);

        var newPartner = new { partnerEmail = $"new-{_partnerEmail}", name = " Sam " };
        var replaced = await Send(HttpMethod.Put, "devices/partner", deviceToken, newPartner);
        replaced.Should().Be("""{"status":"pending"}""");
        var partners = dbContext.Partners.AsNoTracking().Include(x => x.Device).Where(x => x.DeviceId == device.Id);
        var replacement = await partners.SingleAsync(TestContext.Current.CancellationToken);
        (replacement.Email, replacement.Device!.Name).Should().Be((newPartner.partnerEmail, "Sam"));
        await Send(HttpMethod.Get, "partner-alerts/invitation", linkToken, null, HttpStatusCode.NotFound);
        var remaining = await events.CountAsync(TestContext.Current.CancellationToken);
        remaining.Should().Be(0);

        await Send(HttpMethod.Delete, "devices/partner", deviceToken, null, HttpStatusCode.NoContent);
        var status = await Send(HttpMethod.Get, "devices/partner", deviceToken, null);
        status.Should().Be("""{"status":"none"}""");
        var hasPartner = await partners.AnyAsync(TestContext.Current.CancellationToken);
        hasPartner.Should().BeFalse();
    }

    [Fact]
    public async Task Send_WhenTokenIsForSomethingElse_ReturnsUnauthorized()
    {
        var deviceToken = await Register();
        await Send(HttpMethod.Put, "devices/partner", deviceToken, new { partnerEmail = _partnerEmail, name = "Alex" });
        var linkToken = Regex.Match(SentToPartner().Single().Text, @"token=(\S+)").Groups[1].Value;

        await Send(HttpMethod.Get, "devices/partner", linkToken, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Delete, "devices/partner", linkToken, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "partner-alerts/invitation", deviceToken, null, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Put, "partner-alerts/invitation", deviceToken, new { answer = "confirmed" }, HttpStatusCode.Unauthorized);
        await Send(HttpMethod.Get, "partner-alerts/invitation", linkToken[..^2], null, HttpStatusCode.Unauthorized);
        var invitation = await Send(HttpMethod.Get, "partner-alerts/invitation", linkToken, null);

        invitation.Should().Be("""{"name":"Alex","status":"pending"}""");
    }

    [Fact]
    public async Task GetSilentIds_ReturnsConfirmedDevicesUntilTheirPartnerIsTold()
    {
        using var scope = _factory.Services.CreateScope();
        var devices = scope.ServiceProvider.GetRequiredService<IDevicesRepository>();
        var partners = scope.ServiceProvider.GetRequiredService<IPartnersRepository>();
        var events = scope.ServiceProvider.GetRequiredService<IDeviceEventsRepository>();
        var lastSeenAt = DateTimeOffset.UtcNow.AddHours(-25);
        var ids = new List<string>();

        foreach (var status in Enum.GetValues<Partner.PartnerStatus>())
        {
            var device = await devices.Create(new Device { LastSeenAt = lastSeenAt });
            ids.Add(device.Id!);
            await partners.Create(new Partner
            {
                DeviceId = device.Id!,
                Email = _partnerEmail,
                Status = status
            });
        }

        var withoutPartner = await devices.Create(new Device { LastSeenAt = lastSeenAt });
        ids.Add(withoutPartner.Id!);
        var confirmedId = ids[(int)Partner.PartnerStatus.Confirmed];

        var before = await GetSilentIds();
        await ReportSilence(lastSeenAt.AddHours(-1));
        var afterEarlier = await GetSilentIds();
        await ReportSilence(lastSeenAt.AddHours(24));
        var afterCurrent = await GetSilentIds();

        before.Should().Equal(confirmedId);
        afterEarlier.Should().Equal(confirmedId);
        afterCurrent.Should().BeEmpty();

        async Task<IEnumerable<string>> GetSilentIds()
        {
            var silentIds = await devices.GetSilentIds(DateTimeOffset.UtcNow.AddHours(-24), DateTimeOffset.UtcNow.AddDays(-30));
            return silentIds.Intersect(ids);
        }

        Task ReportSilence(DateTimeOffset occurredAt)
        {
            return events.Create(
            [
                new DeviceEvent
                {
                    DeviceId = confirmedId,
                    Id = Guid.NewGuid().ToString(),
                    Category = DeviceEvent.EventCategory.DeviceSilent,
                    OccurredAt = occurredAt
                }
            ]);
        }
    }

    [Fact]
    public async Task GetDeviceIdsWithUnsent_ReturnsDevicesWithEventsSinceTheirPartnerAccepted()
    {
        using var scope = _factory.Services.CreateScope();
        var devices = scope.ServiceProvider.GetRequiredService<IDevicesRepository>();
        var partners = scope.ServiceProvider.GetRequiredService<IPartnersRepository>();
        var events = scope.ServiceProvider.GetRequiredService<IDeviceEventsRepository>();
        var now = DateTimeOffset.UtcNow;
        var expected = await CreateDevice(Partner.PartnerStatus.Confirmed, now.AddMinutes(-1));
        var acceptedLater = await CreateDevice(Partner.PartnerStatus.Confirmed, now.AddMinutes(5));
        var stopped = await CreateDevice(Partner.PartnerStatus.Stopped, now.AddMinutes(-1));
        var pending = await CreateDevice(Partner.PartnerStatus.Pending, null);

        var before = await events.GetDeviceIdsWithUnsent();
        var unsent = await events.GetUnsent(expected, now.AddMinutes(-1));
        await events.MarkAsSent(unsent);
        var after = await events.GetDeviceIdsWithUnsent();

        before.Intersect([expected, acceptedLater, stopped, pending]).Should().Equal(expected);
        unsent.Should().ContainSingle();
        after.Should().NotContain(expected);

        async Task<string> CreateDevice(Partner.PartnerStatus status, DateTimeOffset? confirmedAt)
        {
            var device = await devices.Create(new Device { LastSeenAt = now });
            await partners.Create(new Partner { DeviceId = device.Id!, Email = _partnerEmail, Status = status, ConfirmedAt = confirmedAt });
            await events.Create(
            [
                new DeviceEvent
                {
                    DeviceId = device.Id!,
                    Id = Guid.NewGuid().ToString(),
                    Category = DeviceEvent.EventCategory.ProtectionReduced,
                    Detail = DeviceEvent.EventDetail.WebFilter,
                    OccurredAt = now
                }
            ]);
            return device.Id!;
        }
    }

    [Fact]
    public async Task DeleteOlderThan_UsesWhenTheEventWasReceived()
    {
        using var scope = _factory.Services.CreateScope();
        var dbContext = scope.ServiceProvider.GetRequiredService<ApplicationDbContext>();
        var devices = scope.ServiceProvider.GetRequiredService<IDevicesRepository>();
        var events = scope.ServiceProvider.GetRequiredService<IDeviceEventsRepository>();
        var device = await devices.Create(new Device { LastSeenAt = DateTimeOffset.UtcNow });
        var saved = dbContext.DeviceEvents.Where(x => x.DeviceId == device.Id);
        await events.Create(
        [
            new DeviceEvent
            {
                DeviceId = device.Id!,
                Id = Guid.NewGuid().ToString(),
                Category = DeviceEvent.EventCategory.ProtectionReduced,
                OccurredAt = DateTimeOffset.UnixEpoch
            }
        ]);
        var cutoff = DateTimeOffset.UtcNow.AddDays(-90);

        await events.DeleteOlderThan(cutoff);
        var whenNew = await saved.CountAsync(TestContext.Current.CancellationToken);
        await saved.ExecuteUpdateAsync(x => x.SetProperty(y => y.CreatedAt, cutoff.AddMinutes(-1)), TestContext.Current.CancellationToken);
        await events.DeleteOlderThan(cutoff);
        var whenOld = await saved.CountAsync(TestContext.Current.CancellationToken);

        (whenNew, whenOld).Should().Be((1, 0));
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
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"a@example.com","name":"example.com"}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"a@example.com","name":""}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"a@example.com","name":"Al\nex"}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"a@example.com","name":"<b>Alex</b>"}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "devices/sync", """{"events":[{"id":"0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d","category":"protectionReduced","detail":"webFilter","at":0}]}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "devices/sync", """{"events":[{"id":"event-001","category":"protectionReduced","detail":"webFilter","at":"2027-01-01T20:30:00+11:00"}]}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "devices/sync", """{"events":[{"id":"0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d","category":"somethingNew","detail":"webFilter","at":"2027-01-01T20:30:00+11:00"}]}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "devices/sync", """{"events":[{"id":"0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d","category":1,"detail":"webFilter","at":"2027-01-01T20:30:00+11:00"}]}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "devices/sync", """{"events":[{"id":"0b2f1c5e-3d4a-4f6b-8c7d-9e0f1a2b3c4d","category":"protectionReduced","detail":"somethingNew","at":"2027-01-01T20:30:00+11:00"}]}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", "{}", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"","name":"Alex"}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":"not an email","name":"Alex"}""", HttpStatusCode.BadRequest)]
    [InlineData("PUT", "devices/partner", """{"partnerEmail":" ","name":"Alex"}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", "{}", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", """{"partnerEmail":""}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", """{"partnerEmail":"nope"}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", """{"partnerEmail":"a@example"}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", """{"partnerEmail":"a@b@example.com"}""", HttpStatusCode.BadRequest)]
    [InlineData("POST", "unlock-codes", """{"partnerEmail":"a@example.com, b@example.com"}""", HttpStatusCode.BadRequest)]
    public async Task Send_WhenRequestIsInvalid_ReturnsError(string method, string path, string body, HttpStatusCode expected)
    {
        var deviceToken = await Register();
        using var request = new HttpRequestMessage(new HttpMethod(method), path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", deviceToken);
        request.Content = new StringContent(body, new MediaTypeHeaderValue("application/json"));

        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);

        response.StatusCode.Should().Be(expected);
    }

    [Theory]
    [InlineData("POST", "devices/sync")]
    [InlineData("PUT", "devices/partner")]
    [InlineData("DELETE", "devices/partner")]
    [InlineData("POST", "partner-alerts/resend-partner-invitation")]
    [InlineData("GET", "devices/partner")]
    public async Task Send_WhenDeviceTokenIsNotOurs_ReturnsUnauthorized(string method, string path)
    {
        const string issuer = ApiFactory.Issuer;
        const string audience = "keep-it-blocked-device";
        var key = ApiFactory.SigningKey;
        string?[] tokens =
        [
            null,
            "not-a-jwt",
            CreateToken(issuer, audience, ApiFactory.CreateKey()),
            CreateToken("https://example.com", audience, key),
            CreateToken(issuer, "incognito-away-unlock", key),
            CreateToken(issuer, audience, key) // for a device that doesn't exist
        ];

        foreach (var token in tokens)
        {
            using var request = new HttpRequestMessage(new HttpMethod(method), path);
            request.Headers.Authorization = token == null ? null : new AuthenticationHeaderValue("Bearer", token);
            request.Content = JsonContent.Create(new { partnerEmail = _partnerEmail, name = "Alex", events = Array.Empty<object>() });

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

        var key = ApiFactory.SigningKey;
        body.Should().StartWith($$"""{"keys":[{"kid":"{{key.Kid}}","kty":"EC","alg":"ES256","use":"sig","crv":"P-256","x":"{{key.X}}","y":"{{key.Y}}"}""");
    }

    private async Task NotifyDueEvents(string deviceId)
    {
        using var scope = _factory.Services.CreateScope();
        await scope.ServiceProvider.GetRequiredService<PartnerAlertsService>().NotifyDueEvents(deviceId);
    }

    private async Task<string> Register()
    {
        using var response = await _client.PostAsync("devices", null, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(HttpStatusCode.OK);
        var body = await response.Content.ReadFromJsonAsync<RegisterDeviceResponse>(TestContext.Current.CancellationToken);
        return body!.Token;
    }

    private static string CreateToken(string issuer, string audience, JsonWebKey key)
    {
        return new JsonWebTokenHandler().CreateToken(new SecurityTokenDescriptor
        {
            Issuer = issuer,
            Audience = audience,
            Claims = new Dictionary<string, object> { ["sub"] = Guid.NewGuid().ToString() },
            SigningCredentials = new SigningCredentials(key, SecurityAlgorithms.EcdsaSha256)
        });
    }

    private Task<string> Sync(string deviceToken, params object[] events)
    {
        return Send(HttpMethod.Post, "devices/sync", deviceToken, new { events }, HttpStatusCode.Accepted);
    }

    private async Task<string> Send(HttpMethod method, string path, string token, object? body, HttpStatusCode expected = HttpStatusCode.OK)
    {
        using var request = new HttpRequestMessage(method, path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", token);
        request.Content = body == null ? null : JsonContent.Create(body);
        using var response = await _client.SendAsync(request, TestContext.Current.CancellationToken);
        response.StatusCode.Should().Be(expected);
        return await response.Content.ReadAsStringAsync(TestContext.Current.CancellationToken);
    }

    private KeepItBlocked.Api.EmailTemplates.Email[] SentToPartner()
    {
        return _factory.Mail.Sent.Where(x => x.To == _partnerEmail).ToArray();
    }
}
