using System;
using System.Net.Http;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.ActivityHistoryControllerTests;

public class SaveTests : ActivityHistoryControllerTestsBase
{
    [Fact]
    public async Task Save_EmailsThePartnerALinkThatLastsAYear()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest(partnerEmail: " Sam@Example.com "));

        var email = _mailProxy.Sent.Should().ContainSingle().Subject;
        email.To.Should().Be(ActivityHistoryFixtures.PartnerEmail);
        email.Subject.Should().Be(ActivityLinkEmails.Subject);
        var token = OpenLink();
        token.Subject.Should().Be(DeviceId.ToString());
        token.Audiences.Should().Equal(TokenAudiences.ActivityLink);
        token.ValidTo.Should().BeCloseTo(_timeProvider.Now.AddYears(1).UtcDateTime, TimeSpan.FromSeconds(1));
        await _controller.GetEntries(null);
    }

    [Fact]
    public async Task Save_WhenAddressHasHadTooManyLinks_SavesNothing()
    {
        _rateLimitsRepository.Configure($"activity-link:{ActivityHistoryFixtures.PartnerEmail}", false);

        await Assert.ThrowsAsync<TooManyRequestsException>(() => _controller.Save(ActivityHistoryFixtures.SaveRequest()));

        _mailProxy.Sent.Should().BeEmpty();
        _activityRepository.Histories.Should().BeEmpty();
    }

    [Fact]
    public async Task Save_WhenTheEmailFails_SavesNothing()
    {
        _mailProxy.IsDown = true;

        await Assert.ThrowsAsync<HttpRequestException>(() => _controller.Save(ActivityHistoryFixtures.SaveRequest()));

        _activityRepository.Histories.Should().BeEmpty();
    }

    [Fact]
    public async Task Save_WhenSavedAgain_KeepsTheLinkAndEntries()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await _controller.Sync(ActivityHistoryFixtures.Entries(1));
        var link = OpenLink();
        var createdAt = _timeProvider.Now;
        _timeProvider.Now += TimeSpan.FromHours(1);

        await _controller.Save(ActivityHistoryFixtures.SaveRequest());

        _activityRepository.Histories.Should().BeEquivalentTo([new ActivityHistory
        {
            DeviceId = DeviceId.ToString(),
            Iterations = 600_000,
            PartnerEmail = ActivityHistoryFixtures.PartnerEmail,
            LinkId = link.Id,
            CreatedAt = createdAt,
            UpdatedAt = _timeProvider.Now
        }]);
        _activityRepository.Entries.Should().ContainSingle();
    }

    [Fact]
    public async Task Save_WhenThePartnerChanges_StopsTheEarlierLinkAndKeepsEntries()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await _controller.Sync(ActivityHistoryFixtures.Entries(1));
        OpenLink();

        await _controller.Save(ActivityHistoryFixtures.SaveRequest(partnerEmail: "new@example.com"));

        await Assert.ThrowsAsync<NotFoundException>(() => _controller.Get());
        await Assert.ThrowsAsync<NotFoundException>(() => _controller.GetEntries(null));
        _mailProxy.Sent[^1].To.Should().Be("new@example.com");
        OpenLink();
        var response = await _controller.GetEntries(null);
        response.Entries.Should().ContainSingle();
    }

    [Fact]
    public async Task Save_WhenDeviceWasDeleted_ThrowsUnauthorized()
    {
        _requestContext.ConfigureDevice(Guid.NewGuid().ToString());

        await Assert.ThrowsAsync<UnauthorizedException>(() => _controller.Save(ActivityHistoryFixtures.SaveRequest()));

        _activityRepository.Histories.Should().BeEmpty();
    }

    [Fact]
    public async Task Delete_RemovesOnlyThisDevicesHistory()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await _controller.Sync(ActivityHistoryFixtures.Entries(1));
        _requestContext.ConfigureDevice(OtherDeviceId.ToString());
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        _requestContext.ConfigureDevice(DeviceId.ToString());

        await _controller.Delete();
        await _controller.Delete();

        _activityRepository.Histories.Should().ContainSingle().Which.DeviceId.Should().Be(OtherDeviceId.ToString());
        _activityRepository.Entries.Should().BeEmpty();
    }
}
