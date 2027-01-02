using System;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.Devices;
using KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncDeviceRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.DevicesControllerTests;

public class SyncTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task Sync_WhenPartnerHasNotAnswered_SavesTheEventWithoutSendingIt()
    {
        await SetPartner();
        _mailProxy.Sent.Clear();

        await Sync(Default(events: Event()));
        await Wait(TimeSpan.FromMinutes(6));

        _mailProxy.Sent.Should().BeEmpty();
        _deviceEventsRepository.Events.Should().ContainSingle().Which.Id.Should().Be(EventId.ToString());
    }

    [Fact]
    public async Task Sync_WhenEventIsSentTwice_EmailsItOnce()
    {
        await SetUpConfirmedPartner();
        var deviceEvent = Event(at: Now.ToOffset(TimeSpan.FromHours(5.5)));
        var request = Default(events: [deviceEvent, deviceEvent]);

        await Sync(request);
        await Sync(request);
        await Wait(TimeSpan.FromMinutes(6));
        await Sync(request);
        await Wait(TimeSpan.FromMinutes(6));

        var email = _mailProxy.Sent.Should().ContainSingle().Subject;
        email.To.Should().Be("a@example.com");
        email.Text.Split("- 1 Jan 2027, 3:00 PM: The web filter was turned off or reduced in the app.").Should().HaveCount(2);

        var device = await _devicesRepository.GetById(_device.Id!);
        _deviceEventsRepository.Events.Should().BeEquivalentTo([new DeviceEvent
        {
            DeviceId = device!.Id!,
            Id = EventId.ToString(),
            Category = DeviceEvent.EventCategory.ProtectionReduced,
            Detail = DeviceEvent.EventDetail.WebFilter,
            OccurredAt = Now,
            UtcOffsetMinutes = 330,
            NotifiedAt = Now + new TimeSpan(0, 5, 5),
            CreatedAt = Now
        }]);
    }

    [Fact]
    public async Task Sync_WhenEventsAreWithin5Minutes_EmailsThemTogether()
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.WebFilterOff)));
        await Wait(TimeSpan.FromMinutes(2));
        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.SafeSearchOff)));
        await Wait(TimeSpan.FromMinutes(2));
        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.AppUnblocked)));
        await Wait(TimeSpan.FromSeconds(59));
        _mailProxy.Sent.Should().BeEmpty();

        await Wait(TimeSpan.FromHours(1));

        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should()
            .Contain("The web filter was turned off in the app.")
            .And.Contain("SafeSearch is no longer locked on.")
            .And.Contain("An app was unblocked.");
    }

    [Fact]
    public async Task Sync_WhenAnEventComesAfterTheEmail_GroupsItSeparately()
    {
        await SetUpConfirmedPartner();
        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.WebFilterOff)));
        await Wait(TimeSpan.FromMinutes(4));
        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.SafeSearchOff)));
        await Wait(TimeSpan.FromMinutes(2));
        _mailProxy.Sent.Should().ContainSingle();

        // The message queued for the second event arrives 3 minutes after this one.
        await Sync(Default(events: NewEvent(SyncDeviceRequest.EventDetail.AppUnblocked)));
        await Wait(TimeSpan.FromMinutes(4));
        _mailProxy.Sent.Should().ContainSingle();

        await Wait(TimeSpan.FromMinutes(2));
        _mailProxy.Sent.Should().HaveCount(2);
        _mailProxy.Sent[1].Text.Should().Contain("An app was unblocked.").And.NotContain("SafeSearch");
    }

    [Fact]
    public async Task Sync_WhenThereAreNoUnsentEvents_QueuesNothing()
    {
        await SetUpConfirmedPartner();

        await Sync();

        _partnerEventsQueueProxy.Messages.Should().BeEmpty();
    }

    [Fact]
    public async Task Sync_WhenEventEmailFails_SendsItWhenTheMessageIsRetried()
    {
        await SetUpConfirmedPartner();
        await Sync(Default(events: Event()));
        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => Wait(TimeSpan.FromMinutes(6)));
        _deviceEventsRepository.Events.Should().ContainSingle().Which.NotifiedAt.Should().BeNull();

        _mailProxy.IsDown = false;
        await Wait(TimeSpan.FromMinutes(3));

        _mailProxy.Sent.Should().ContainSingle();
        _deviceEventsRepository.Events.Should().ContainSingle().Which.NotifiedAt.Should().NotBeNull();
    }

    [Fact]
    public async Task Sync_WhenEveryAttemptToEmailFailed_QueuesTheEventsAgain()
    {
        await SetUpConfirmedPartner();
        await Sync(Default(events: Event()));
        _partnerEventsQueueProxy.Messages.Clear();
        _timeProvider.Now += TimeSpan.FromHours(1);

        await Sync();
        await Wait(TimeSpan.FromMinutes(6));

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Sync_WhenDetailDoesNotFitTheCategory_SavesTheEventWithoutSendingIt()
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events: Event(SyncDeviceRequest.EventCategory.UnlockCodeCreated, SyncDeviceRequest.EventDetail.Strict)));
        await Wait(TimeSpan.FromMinutes(6));

        _mailProxy.Sent.Should().BeEmpty();
        _deviceEventsRepository.Events.Should().ContainSingle();
    }

    [Theory]
    [InlineData(SyncDeviceRequest.EventDetail.RedditMediaShown, "Pictures and videos on Reddit are no longer hidden.")]
    [InlineData(SyncDeviceRequest.EventDetail.SafeSearchOff, "SafeSearch is no longer locked on.")]
    [InlineData(SyncDeviceRequest.EventDetail.YouTubeRestrictedOff, "YouTube's Restricted Mode is no longer locked on.")]
    [InlineData(SyncDeviceRequest.EventDetail.BrowserDnsUnblocked, "DNS settings in browsers are no longer blocked, so a browser can be set to skip the web filter.")]
    [InlineData(SyncDeviceRequest.EventDetail.BrowsersUnblocked, "Unsupported browsers are no longer blocked, so incognito tabs in them stay open.")]
    [InlineData(SyncDeviceRequest.EventDetail.BlockHours, "A blocked app or website was set to be blocked for fewer hours.")]
    [InlineData(SyncDeviceRequest.EventDetail.UninstallProtection, "Uninstall protection was turned off in the app, so it can be uninstalled.")]
    [InlineData(SyncDeviceRequest.EventDetail.TabBlocking, "Tab blocking was turned off or reduced in the app.")]
    public async Task Sync_WhenProtectionIsReduced_EmailsWhatChanged(SyncDeviceRequest.EventDetail detail, string description)
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events: Event(detail: detail)));
        await Wait(TimeSpan.FromMinutes(6));

        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain(description);
    }

    [Fact]
    public void EventEnums_MatchTheModel()
    {
        Enum.GetNames<DeviceEvent.EventCategory>().Should().StartWith(Enum.GetNames<SyncDeviceRequest.EventCategory>());
        Enum.GetNames<DeviceEvent.EventDetail>().Should().Equal(Enum.GetNames<SyncDeviceRequest.EventDetail>());
    }

    [Fact]
    public async Task Sync_WhenThereIsNoPartner_SavesNothing()
    {
        await Sync(Default(events: Event()));

        _mailProxy.Sent.Should().BeEmpty();
        _deviceEventsRepository.Events.Should().BeEmpty();
    }

    [Fact]
    public async Task Sync_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        await _devicesRepository.Delete(_device);

        await Assert.ThrowsAsync<UnauthorizedException>(() => Sync());

        _mailProxy.Sent.Should().BeEmpty();
    }

    private static SyncDeviceRequest.Event NewEvent(SyncDeviceRequest.EventDetail detail)
    {
        return Event(detail: detail, id: Guid.NewGuid());
    }
}
