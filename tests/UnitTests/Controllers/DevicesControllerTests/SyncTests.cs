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
            NotifiedAt = Now,
            CreatedAt = Now
        }]);
    }

    [Fact]
    public async Task Sync_WhenEventEmailFails_SendsItAtTheNextCheckIn()
    {
        await SetUpConfirmedPartner();
        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => Sync(Default(events: Event())));
        _deviceEventsRepository.Events.Should().ContainSingle().Which.NotifiedAt.Should().BeNull();

        _mailProxy.IsDown = false;
        await Sync();
        await Sync();

        _mailProxy.Sent.Should().ContainSingle();
        _deviceEventsRepository.Events.Should().ContainSingle().Which.NotifiedAt.Should().Be(Now);
    }

    [Fact]
    public async Task Sync_WhenDetailDoesNotFitTheCategory_SavesTheEventWithoutSendingIt()
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events: Event(SyncDeviceRequest.EventCategory.UnlockCodeCreated, SyncDeviceRequest.EventDetail.Strict)));

        _mailProxy.Sent.Should().BeEmpty();
        _deviceEventsRepository.Events.Should().ContainSingle();
    }

    [Theory]
    [InlineData(SyncDeviceRequest.EventDetail.RedditMediaShown, "Pictures and videos on Reddit are no longer hidden.")]
    [InlineData(SyncDeviceRequest.EventDetail.SafeSearchOff, "SafeSearch is no longer locked on.")]
    [InlineData(SyncDeviceRequest.EventDetail.YouTubeRestrictedOff, "YouTube's Restricted Mode is no longer locked on.")]
    [InlineData(SyncDeviceRequest.EventDetail.BrowserDnsUnblocked, "DNS settings in browsers are no longer blocked, so a browser can be set to skip the web filter.")]
    [InlineData(SyncDeviceRequest.EventDetail.BlockHours, "A blocked app or website was set to be blocked for fewer hours.")]
    [InlineData(SyncDeviceRequest.EventDetail.UninstallProtection, "Uninstall protection was turned off in the app, so it can be uninstalled.")]
    [InlineData(SyncDeviceRequest.EventDetail.TabBlocking, "Tab blocking was turned off or reduced in the app.")]
    public async Task Sync_WhenProtectionIsReduced_EmailsWhatChanged(SyncDeviceRequest.EventDetail detail, string description)
    {
        await SetUpConfirmedPartner();

        await Sync(Default(events: Event(detail: detail)));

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
}
