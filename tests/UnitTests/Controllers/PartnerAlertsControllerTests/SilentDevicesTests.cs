using System;
using System.Globalization;
using System.Linq;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.UnitTests.Fixtures;
using NSubstitute;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class SilentDevicesTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task Check_WhenDeviceIsSilentFor24Hours_TellsPartnerOnce()
    {
        await SetUpConfirmedPartner();

        _timeProvider.Now += TimeSpan.FromHours(24) - TimeSpan.FromMinutes(1);
        await UninstalledDevicesService.Check();
        _mailProxy.Sent.Should().BeEmpty();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await UninstalledDevicesService.Check();
        await UninstalledDevicesService.Check();
        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain("hasn't checked in for 24 hours");
        var silentEvent = _deviceEventsRepository.Events.Should().ContainSingle().Subject;
        silentEvent.Category.Should().Be(DeviceEvent.EventCategory.DeviceSilent);
        silentEvent.OccurredAt.Should().Be(_timeProvider.Now);
    }

    [Fact]
    public async Task Check_WhenDeviceChecksInAndGoesSilentAgain_TellsPartnerAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await UninstalledDevicesService.Check();

        await Sync();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().HaveCount(2);
    }

    [Fact]
    public async Task Check_WhenEmailFails_TriesAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        _mailProxy.IsDown = true;
        await UninstalledDevicesService.Check();

        _mailProxy.IsDown = false;
        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Check_WhenAnEventIsOverdue_SendsItOnce()
    {
        await SetUpConfirmedPartner();
        var request = SyncDeviceRequestFixtures.Default(events: SyncDeviceRequestFixtures.Event(at: SyncDeviceRequestFixtures.Now.ToOffset(TimeSpan.FromHours(11))));
        await Sync(request);
        await UninstalledDevicesService.Check();
        _mailProxy.Sent.Should().BeEmpty();

        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => Wait(TimeSpan.FromMinutes(6)));
        await UninstalledDevicesService.Check();

        _mailProxy.IsDown = false;
        await UninstalledDevicesService.Check();
        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain("- 1 Jan 2027, 8:30 PM: The web filter");
    }

    [Fact]
    public async Task Check_AfterOurOwnDowntime_GivesDevicesTimeToCheckIn()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(30);
        SetLastCheck(TimeSpan.FromHours(30), TimeSpan.FromDays(100));

        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().BeEmpty();
        var saved = (SilenceCheck)_silenceChecksRepository.ReceivedCalls()
            .Last(x => x.GetMethodInfo().Name == nameof(_silenceChecksRepository.Save))
            .GetArguments().Single()!;
        saved.Should().BeEquivalentTo(new SilenceCheck { LastRunAt = _timeProvider.Now, RunningSince = _timeProvider.Now });
    }

    [Theory]
    [InlineData("2027-01-01T20:30:00+11:00")]
    [InlineData("1970-01-01T00:00:00+11:00")]
    [InlineData("2099-01-01T00:00:00+11:00")]
    public async Task Check_WhenEventsWereReceivedOver90DaysAgo_DeletesThem(string at)
    {
        await SetUpConfirmedPartner();
        await Sync(SyncDeviceRequestFixtures.Default(events: SyncDeviceRequestFixtures.Event(at: DateTimeOffset.Parse(at, CultureInfo.InvariantCulture))));

        _timeProvider.Now += TimeSpan.FromDays(90);
        await Sync();
        await UninstalledDevicesService.Check();
        _deviceEventsRepository.Events.Should().ContainSingle();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await UninstalledDevicesService.Check();
        _deviceEventsRepository.Events.Should().BeEmpty();
    }

    [Fact]
    public async Task Check_WhenActivityWasReceivedOver30DaysAgo_DeletesIt()
    {
        await _activityRepository.Create([new ActivityEntry { DeviceId = _device.Id!, Id = Guid.NewGuid().ToString(), Ciphertext = "" }]);

        _timeProvider.Now += TimeSpan.FromDays(30);
        await UninstalledDevicesService.Check();
        _activityRepository.Entries.Should().ContainSingle();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await UninstalledDevicesService.Check();
        _activityRepository.Entries.Should().BeEmpty();
    }

    [Fact]
    public async Task Check_WhenDeviceIsSilentFor30Days_ForgetsIt()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromDays(30);

        await UninstalledDevicesService.Check();
        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
        var device = await _devicesRepository.GetById(_device.Id!);
        device.Should().BeNull();
    }
}
