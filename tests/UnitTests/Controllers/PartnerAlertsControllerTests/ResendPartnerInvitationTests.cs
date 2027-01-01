using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.PartnerAlerts;
using KeepItBlocked.UnitTests.Fakes;
using Microsoft.IdentityModel.JsonWebTokens;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class ResendPartnerInvitationTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task ResendPartnerInvitation_WhenPartnerHasNotAnswered_SendsANewLinkForTheSamePartner()
    {
        await SetPartner();
        _timeProvider.Now += TimeSpan.FromHours(1);

        var response = await _controller.ResendPartnerInvitation();

        response.Should().BeEquivalentTo(new ResendPartnerInvitationResponse { Status = PartnerAlertStatus.Pending });
        _mailProxy.Sent.Should().HaveCount(2);
        var device = await _devicesRepository.GetById(_device.Id!);
        var tokens = _mailProxy.Sent.Select(x => new JsonWebToken(GetLinkToken(x))).ToList();
        tokens.Select(x => x.Subject).Should().Equal(device!.Partner!.Id, device.Partner.Id);
        tokens.Select(x => x.IssuedAt).Should().Equal(_timeProvider.Now.UtcDateTime.AddHours(-1), _timeProvider.Now.UtcDateTime);
        device.Partner.InvitationLastSentAt.Should().Be(_timeProvider.Now);
    }

    [Theory]
    [InlineData(PartnerAnswer.Confirmed, PartnerAlertStatus.Confirmed)]
    [InlineData(PartnerAnswer.Stopped, PartnerAlertStatus.Stopped)]
    public async Task ResendPartnerInvitation_WhenPartnerHasAnswered_SendsNothing(PartnerAnswer answer, PartnerAlertStatus expected)
    {
        var link = await SetUpConfirmedPartner();
        await Respond(link, answer);

        var response = await _controller.ResendPartnerInvitation();

        response.Status.Should().Be(expected);
        _mailProxy.Sent.Should().BeEmpty();
    }

    [Fact]
    public async Task ResendPartnerInvitation_WhenThereIsNoPartner_SendsNothing()
    {
        var response = await _controller.ResendPartnerInvitation();

        response.Status.Should().Be(PartnerAlertStatus.None);
        _mailProxy.Sent.Should().BeEmpty();
    }

    [Fact]
    public async Task ResendPartnerInvitation_WhenAddressHasHadTooMany_ThrowsTooManyRequests()
    {
        await SetPartner();
        _rateLimitsRepository.Configure("confirmation:a@example.com", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _controller.ResendPartnerInvitation());

        _mailProxy.Sent.Should().ContainSingle();
    }
}
