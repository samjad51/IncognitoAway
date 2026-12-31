using System;
using System.Linq;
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
        await _silentDevicesService.Check();
        _mailProxy.Sent.Should().BeEmpty();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await _silentDevicesService.Check();
        await _silentDevicesService.Check();
        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain("hasn't checked in for 24 hours");
        var silentEvent = _deviceEventsRepository.Events.Should().ContainSingle().Subject;
        silentEvent.Type.Should().Be(DeviceEvent.DeviceSilentType);
        silentEvent.OccurredAt.Should().Be(_timeProvider.Now);
    }

    [Fact]
    public async Task Check_WhenDeviceChecksInAndGoesSilentAgain_TellsPartnerAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await _silentDevicesService.Check();

        await Sync();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await _silentDevicesService.Check();

        _mailProxy.Sent.Should().HaveCount(2);
    }

    [Fact]
    public async Task Check_WhenEmailFails_TriesAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        _mailProxy.IsDown = true;
        await _silentDevicesService.Check();

        _mailProxy.IsDown = false;
        await _silentDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Check_AfterOurOwnDowntime_GivesDevicesTimeToCheckIn()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(30);
        SetLastCheck(TimeSpan.FromHours(30), TimeSpan.FromDays(100));

        await _silentDevicesService.Check();

        _mailProxy.Sent.Should().BeEmpty();
        var saved = (SilenceCheck)_silenceChecksRepository.ReceivedCalls()
            .Last(x => x.GetMethodInfo().Name == nameof(_silenceChecksRepository.Save))
            .GetArguments().Single()!;
        saved.Should().BeEquivalentTo(new SilenceCheck { LastRunAt = _timeProvider.Now, RunningSince = _timeProvider.Now });
    }

    [Fact]
    public async Task Check_WhenEventsAreOlderThan90Days_DeletesThem()
    {
        await SetUpConfirmedPartner();
        await Sync(SyncDeviceRequestFixtures.Default(events: SyncDeviceRequestFixtures.Event()));

        _timeProvider.Now += TimeSpan.FromDays(90);
        await Sync();
        await _silentDevicesService.Check();
        _deviceEventsRepository.Events.Should().ContainSingle();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await _silentDevicesService.Check();
        _deviceEventsRepository.Events.Should().BeEmpty();
    }

    [Fact]
    public async Task Check_WhenDeviceIsSilentFor30Days_ForgetsIt()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromDays(30);

        await _silentDevicesService.Check();
        await _silentDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
        var device = await _devicesRepository.GetById(_device.Id!);
        device.Should().BeNull();
    }
}
