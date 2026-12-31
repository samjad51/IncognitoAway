using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Fakes;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class ResendInvitationTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task ResendInvitation_WhenPartnerHasNotAnswered_SendsTheSameLink()
    {
        await Sync();

        var response = await _controller.ResendInvitation();

        response.Should().BeEquivalentTo(new SyncDeviceResponse { Status = PartnerAlertStatus.Pending });
        _mailProxy.Sent.Should().HaveCount(2);
        _mailProxy.Sent.Select(GetLinkToken).Distinct().Should().ContainSingle();
    }

    [Theory]
    [InlineData(PartnerAnswer.Confirmed, PartnerAlertStatus.Confirmed)]
    [InlineData(PartnerAnswer.Stopped, PartnerAlertStatus.Stopped)]
    public async Task ResendInvitation_WhenPartnerHasAnswered_SendsNothing(PartnerAnswer answer, PartnerAlertStatus expected)
    {
        var link = await SetUpConfirmedPartner();
        await Respond(link, answer);

        var response = await _controller.ResendInvitation();

        response.Status.Should().Be(expected);
        _mailProxy.Sent.Should().BeEmpty();
    }

    [Fact]
    public async Task ResendInvitation_WhenThereIsNoPartner_SendsNothing()
    {
        var response = await _controller.ResendInvitation();

        response.Status.Should().Be(PartnerAlertStatus.None);
        _mailProxy.Sent.Should().BeEmpty();
    }

    [Fact]
    public async Task ResendInvitation_WhenAddressHasHadTooMany_ThrowsTooManyRequests()
    {
        await Sync();
        _rateLimitsRepository.Configure("confirmation:a@example.com", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _controller.ResendInvitation());

        _mailProxy.Sent.Should().ContainSingle();
    }
}
