using System;
using System.Linq;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.Devices;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;
using KeepItBlocked.UnitTests.Fakes;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncDeviceRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.DevicesControllerTests;

public class SetPartnerTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task SetPartner_WhenSentTwice_InvitesThemOnce()
    {
        await SetPartner();
        var response = await SetPartner(" A@example.com ");

        response.Should().BeEquivalentTo(new SetPartnerResponse { Status = PartnerAlertStatus.Pending });
        _mailProxy.Sent.Should().ContainSingle().Which.Subject.Should().Be("Get alerts about Alex's phone?");
    }

    [Fact]
    public async Task SetPartner_WhenInvitationEmailFails_OnlySendsItWhenSetAgain()
    {
        _mailProxy.IsDown = true;
        await Assert.ThrowsAsync<HttpRequestException>(() => SetPartner());

        _mailProxy.IsDown = false;
        await Sync();
        _mailProxy.Sent.Should().BeEmpty();

        await SetPartner();
        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task SetPartner_WhenAddressHasHadTooManyInvitations_SendsItWhenSetAgain()
    {
        _rateLimitsRepository.Configure("confirmation:a@example.com", false);
        await Assert.ThrowsAsync<TooManyRequestsException>(() => SetPartner());
        _mailProxy.Sent.Should().BeEmpty();

        _rateLimitsRepository.Configure("confirmation:a@example.com", true);
        await SetPartner();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task SetPartner_WhenOnlyTheNameChanges_KeepsThePartnersAnswer()
    {
        await SetUpConfirmedPartner();

        var response = await SetPartner(name: "Sam");

        response.Status.Should().Be(PartnerAlertStatus.Confirmed);
        _mailProxy.Sent.Should().BeEmpty();
        var device = await _devicesRepository.GetById(_device.Id!);
        device!.Name.Should().Be("Sam");
    }

    [Fact]
    public async Task SetPartner_WhenPartnerIsReplaced_SendsWaitingEventsThenTellsOldPartnerAndAsksNewOne()
    {
        var oldLink = await SetUpConfirmedPartner();
        await Sync(Default(events: Event()));

        var response = await SetPartner("b@example.com");

        response.Status.Should().Be(PartnerAlertStatus.Pending);
        _mailProxy.Sent.Select(x => (x.To, x.Subject)).Should().Equal(
            ("a@example.com", "Protection update for Alex's phone"),
            ("a@example.com", "You won't get any more alerts about Alex's phone"),
            ("b@example.com", "Get alerts about Alex's phone?"));
        await Assert.ThrowsAsync<NotFoundException>(() => Respond(oldLink, PartnerAnswer.Confirmed));
        _deviceEventsRepository.Events.Should().BeEmpty();
    }

    [Fact]
    public async Task SetPartner_WhenPartnerIsReplaced_UnlinksTheOldPartnersAccount()
    {
        await SetUpConfirmedPartner();
        var device = await _devicesRepository.GetById(_device.Id!);
        device!.Partner!.UserId = "user-1";
        await _devicesRepository.Update(device.Partner);

        await SetPartner();
        device = await _devicesRepository.GetById(_device.Id!);
        device!.Partner!.UserId.Should().Be("user-1");

        await SetPartner("b@example.com");
        device = await _devicesRepository.GetById(_device.Id!);
        device!.Partner!.UserId.Should().BeNull();
    }

    [Fact]
    public async Task SetPartner_WhenDeviceHadGoneSilent_CountsAsACheckIn()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await UninstalledDevicesService.Check();

        await SetPartner("b@example.com");

        var device = await _devicesRepository.GetById(_device.Id!);
        device!.LastSeenAt.Should().Be(_timeProvider.Now);
    }

    [Fact]
    public async Task SetPartner_WhenIpAddressHasAddedTooManyPartners_ThrowsTooManyRequests()
    {
        _rateLimitsRepository.Configure("new-partner-ip:", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => SetPartner());

        _mailProxy.Sent.Should().BeEmpty();
    }

    [Fact]
    public async Task SetPartner_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        await _devicesRepository.Delete(_device);

        await Assert.ThrowsAsync<UnauthorizedException>(() => SetPartner());
    }
}
