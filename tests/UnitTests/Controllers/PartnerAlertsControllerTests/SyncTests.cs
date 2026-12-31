using System.Linq;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Fakes;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncPhoneRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class SyncTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task Sync_WhenPartnerHasNotAnswered_AsksOnceAndSendsNoAlerts()
    {
        var first = await Sync(Default(events: Event("event-001")));
        var second = await Sync(Default(events: Event("event-002")));

        first.Status.Should().Be(PartnerAlertStatus.Pending);
        second.Status.Should().Be(PartnerAlertStatus.Pending);
        _mailProxy.Sent.Should().ContainSingle().Which.Subject.Should().Be("Alex wants you as their accountability partner");
    }

    [Fact]
    public async Task Sync_WhenEventIsSentTwice_EmailsItOnce()
    {
        await SetUpConfirmedPartner();
        var request = Default(events: [Event(), Event()]);
        request.UtcOffsetMinutes = 330;

        await Sync(request);
        var response = await Sync(request);

        response.Status.Should().Be(PartnerAlertStatus.Confirmed);
        var email = _mailProxy.Sent.Should().ContainSingle().Subject;
        email.To.Should().Be("a@example.com");
        email.Text.Split("- 1 Jan 2027, 3:00 PM: The web filter was turned off or reduced in the app.").Should().HaveCount(2);
    }

    [Fact]
    public async Task Sync_WhenEventEmailFails_SendsItNextTime()
    {
        await SetUpConfirmedPartner();
        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => Sync(Default(events: Event())));

        _mailProxy.IsDown = false;
        await Sync(Default(events: Event()));

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Sync_WhenConfirmationEmailFails_SendsItNextTime()
    {
        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => Sync());

        _mailProxy.IsDown = false;
        await Sync();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Sync_WhenEventIsUnknown_SkipsIt()
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events:
        [
            Event("event-001", type: "UNLOCK_CODE_CREATED", detail: "DELAY"),
            Event("event-002", type: "SOMETHING_NEW"),
            Event("event-003", detail: "SOMETHING_NEW"),
            Event("bad id")
        ]));

        _mailProxy.Sent.Should().ContainSingle().Which.Text.Split("\n- ").Should().HaveCount(2);
    }

    [Theory]
    [InlineData(long.MaxValue, "1 Jan 2027, 9:30 AM")]
    [InlineData(long.MinValue, "2 Dec 2026, 9:30 AM")]
    public async Task Sync_WhenPhoneClockIsWrong_KeepsTimesInRange(long at, string expected)
    {
        await SetUpConfirmedPartner();
        var phoneEvent = Event();
        phoneEvent.At = at;

        await Sync(Default(events: phoneEvent));

        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain($"- {expected}:");
    }

    [Fact]
    public async Task Sync_WhenPartnerIsReplaced_TellsOldPartnerAndAsksNewOne()
    {
        var oldLink = await SetUpConfirmedPartner();

        var response = await Sync(Default("b@example.com", events: Event()));

        response.Status.Should().Be(PartnerAlertStatus.Pending);
        _mailProxy.Sent.Select(x => (x.To, x.Subject)).Should().Equal(
            ("a@example.com", "Protection update for Alex's phone"),
            ("a@example.com", "You're no longer Alex's accountability partner"),
            ("b@example.com", "Alex wants you as their accountability partner"));
        await Assert.ThrowsAsync<NotFoundException>(() => Respond(oldLink, PartnerAnswer.Confirmed));
    }

    [Fact]
    public async Task Sync_WhenPartnerIsRemoved_TellsThemOnce()
    {
        await SetUpConfirmedPartner();

        await Sync(Default("", ""));
        var response = await Sync(Default("", ""));

        response.Status.Should().Be(PartnerAlertStatus.None);
        _mailProxy.Sent.Should().ContainSingle().Which.Subject.Should().Be("You're no longer Alex's accountability partner");
    }

    [Fact]
    public async Task Sync_WhenAddressHasHadTooManyConfirmations_SendsItLater()
    {
        _rateLimitsRepository.Configure("confirmation:a@example.com", false);
        var response = await Sync();

        response.Status.Should().Be(PartnerAlertStatus.Pending);
        _mailProxy.Sent.Should().BeEmpty();

        _rateLimitsRepository.Configure("confirmation:a@example.com", true);
        await Sync();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Sync_WhenIpAddressHasAddedTooManyPartners_ThrowsTooManyRequests()
    {
        _rateLimitsRepository.Configure("new-partner-ip:", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => Sync());

        _mailProxy.Sent.Should().BeEmpty();
    }

    [Theory]
    [InlineData("not an email", "Alex")]
    [InlineData("a@example.com", "")]
    [InlineData("a@example.com", "www.example.com")]
    [InlineData("a@example.com", "Al\nex")]
    [InlineData("a@example.com", "<b>Alex</b>")]
    public async Task Sync_WhenPartnerIsInvalid_ThrowsBadRequest(string email, string name)
    {
        await Assert.ThrowsAsync<BadRequestException>(() => Sync(Default(email, name)));
    }

    [Theory]
    [InlineData("")]
    [InlineData("short")]
    public async Task Sync_WhenTokenIsInvalid_ThrowsUnauthorized(string token)
    {
        await Assert.ThrowsAsync<UnauthorizedException>(() => Sync(token: token));
    }
}
