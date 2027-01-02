using System.Linq;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncDeviceRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.DevicesControllerTests;

public class RemovePartnerTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task RemovePartner_WhenPartnerHasAccepted_SendsWaitingEventsThenTellsThemOnceAndKeepsOnlyTheDevice()
    {
        var link = await SetUpConfirmedPartner();
        await Sync(Default(events: Event()));

        await _devicesController.RemovePartner();
        await _devicesController.RemovePartner();

        _mailProxy.Sent.Select(x => x.Subject).Should().Equal(
            "Protection update for Alex's phone",
            "You won't get any more alerts about Alex's phone");
        var device = await _devicesRepository.GetById(_device.Id!);
        device.Should().BeEquivalentTo(new Device { Id = _device.Id, LastSeenAt = Now });
        _deviceEventsRepository.Events.Should().BeEmpty();
        await Assert.ThrowsAsync<NotFoundException>(() => Respond(link, PartnerAnswer.Confirmed));
    }

    [Fact]
    public async Task RemovePartner_WhenPartnerHasNotAnswered_SendsNothing()
    {
        await SetPartner();
        _mailProxy.Sent.Clear();

        await _devicesController.RemovePartner();

        _mailProxy.Sent.Should().BeEmpty();
        var device = await _devicesRepository.GetById(_device.Id!);
        device!.Partner.Should().BeNull();
    }

    [Fact]
    public async Task RemovePartner_WhenEmailFails_KeepsThePartner()
    {
        await SetUpConfirmedPartner();
        _mailProxy.IsDown = true;

        await Assert.ThrowsAsync<HttpRequestException>(() => _devicesController.RemovePartner());

        var device = await _devicesRepository.GetById(_device.Id!);
        device!.Partner!.Status.Should().Be(Partner.PartnerStatus.Confirmed);
    }

    [Fact]
    public async Task RemovePartner_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        await _devicesRepository.Delete(_device);

        await Assert.ThrowsAsync<UnauthorizedException>(() => _devicesController.RemovePartner());
    }
}
