using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.PartnerAlerts;
using NSubstitute;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.SyncDeviceRequestFixtures;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class InvitationTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task GetInvitation_WhenLinkIsOpened_ReturnsItWithoutAccepting()
    {
        await SetPartner();
        SetToken(GetLinkToken(_mailProxy.Sent.Single()));

        await _controller.GetInvitation();
        var response = await _controller.GetInvitation();

        response.Should().BeEquivalentTo(new PartnerInvitationResponse { Name = "Alex", Status = PartnerAlertStatus.Pending });
    }

    [Fact]
    public async Task GetInvitation_WhenLinkIsUnknown_ThrowsNotFound()
    {
        _requestContext.PartnerId.Returns("partner-1");

        await Assert.ThrowsAsync<NotFoundException>(() => _controller.GetInvitation());
    }

    [Fact]
    public async Task Respond_WhenPartnerStops_SendsNothingUntilTheyStartAgain()
    {
        var link = await SetUpConfirmedPartner();

        var stopped = await Respond(link, PartnerAnswer.Stopped);
        await Sync(Default(events: Event()));
        _timeProvider.Now += TimeSpan.FromHours(25);
        await UninstalledDevicesService.Check();

        stopped.Status.Should().Be(PartnerAlertStatus.Stopped);
        _mailProxy.Sent.Should().BeEmpty();

        await Respond(link, PartnerAnswer.Confirmed);
        await UninstalledDevicesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
    }
}
