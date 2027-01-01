using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.Devices;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.DevicesControllerTests;

public class GetPartnerTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task GetPartner_ReturnsThePartnersAnswer()
    {
        var withoutPartner = await _devicesController.GetPartner();
        var link = await SetUpConfirmedPartner();
        var confirmed = await _devicesController.GetPartner();
        await Respond(link, PartnerAnswer.Stopped);
        var stopped = await _devicesController.GetPartner();

        withoutPartner.Should().BeEquivalentTo(new GetPartnerResponse { Status = PartnerAlertStatus.None });
        confirmed.Should().BeEquivalentTo(new GetPartnerResponse { Status = PartnerAlertStatus.Confirmed });
        stopped.Should().BeEquivalentTo(new GetPartnerResponse { Status = PartnerAlertStatus.Stopped });
    }

    [Fact]
    public async Task GetPartner_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        await _devicesRepository.Delete(_device);

        await Assert.ThrowsAsync<UnauthorizedException>(() => _devicesController.GetPartner());
    }
}
