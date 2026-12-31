using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.PartnerAlerts;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncDeviceRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class InvitationTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task GetInvitation_WhenLinkIsOpened_ReturnsItWithoutAccepting()
    {
        await Sync();
        SetToken(GetLinkToken(_mailProxy.Sent.Single()));

        await _controller.GetInvitation();
        var response = await _controller.GetInvitation();

        response.Should().BeEquivalentTo(new PartnerInvitationResponse { Name = "Alex", Status = PartnerAlertStatus.Pending });
    }

    [Fact]
    public async Task GetInvitation_WhenLinkIsUnknown_ThrowsNotFound()
    {
        SetToken("link-token-link-token-link-token-link-token");

        await Assert.ThrowsAsync<NotFoundException>(() => _controller.GetInvitation());
    }

    [Fact]
    public async Task Respond_WhenPartnerStops_SendsNothingUntilTheyStartAgain()
    {
        var link = await SetUpConfirmedPartner();

        var stopped = await Respond(link, PartnerAnswer.Stopped);
        var sync = await Sync(Default(events: Event()));
        _timeProvider.Now += TimeSpan.FromHours(25);
        await _silentDevicesService.Check();

        stopped.Status.Should().Be(PartnerAlertStatus.Stopped);
        sync.Status.Should().Be(PartnerAlertStatus.Stopped);
        _mailProxy.Sent.Should().BeEmpty();

        await Respond(link, PartnerAnswer.Confirmed);
        await _silentDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
    }
}
