using System;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.ActivityHistoryControllerTests;

public class SendLinkTests : ActivityHistoryControllerTestsBase
{
    [Fact]
    public async Task SendLink_WhenSentAgain_KeepsEarlierLinksWorking()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        var first = OpenLink();

        await SendAndOpenLink();
        _requestContext.ConfigureActivityLink(first.Subject, first.Id);

        await _controller.GetEntries(null);
    }

    [Fact]
    public async Task SendLink_WhenAddressHasHadTooMany_ThrowsTooManyRequests()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        _rateLimitsRepository.Configure($"activity-link:{ActivityHistoryFixtures.PartnerEmail}", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _controller.SendLink());

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task SendLink_WhenHistoryIsNotSetUp_ThrowsNotFound()
    {
        await Assert.ThrowsAsync<NotFoundException>(() => _controller.SendLink());
    }

    [Fact]
    public async Task SendLink_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        _requestContext.ConfigureDevice(Guid.NewGuid().ToString());

        await Assert.ThrowsAsync<UnauthorizedException>(() => _controller.SendLink());
    }
}
