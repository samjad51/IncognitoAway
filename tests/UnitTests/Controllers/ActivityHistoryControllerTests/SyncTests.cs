using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Models;
using KeepItBlocked.Dtos.ActivityHistory;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.ActivityHistoryControllerTests;

public class SyncTests : ActivityHistoryControllerTestsBase
{
    [Fact]
    public async Task Sync_WhenEntryIsSentTwice_SavesItOnceAndChecksIn()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        var entry = ActivityHistoryFixtures.Entry();
        var request = new SyncActivityRequest { Entries = [entry, entry] };
        _timeProvider.Now += TimeSpan.FromHours(6);

        await _controller.Sync(request);
        await _controller.Sync(request);

        _activityRepository.Entries.Should().BeEquivalentTo([new ActivityEntry
        {
            DeviceId = DeviceId.ToString(),
            Id = entry.Id.ToString(),
            Ciphertext = entry.Ciphertext,
            CreatedAt = _timeProvider.Now
        }]);
        var device = await _devicesRepository.GetById(DeviceId.ToString());
        device!.LastSeenAt.Should().Be(_timeProvider.Now);
    }

    [Fact]
    public async Task Sync_WhenEntriesAreDeleted_DeletesOnlyThisDevicesEntries()
    {
        var request = ActivityHistoryFixtures.Entries(2);
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await _controller.Sync(request);
        _requestContext.ConfigureDevice(OtherDeviceId.ToString());
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());

        await _controller.Sync(new SyncActivityRequest { DeletedIds = [request.Entries[0].Id] });
        _activityRepository.Entries.Should().HaveCount(2);

        _requestContext.ConfigureDevice(DeviceId.ToString());
        await _controller.Sync(new SyncActivityRequest { DeletedIds = [request.Entries[0].Id] });
        _activityRepository.Entries.Should().ContainSingle().Which.Id.Should().Be(request.Entries[1].Id.ToString());
    }

    [Fact]
    public async Task Sync_WhenHistoryIsNotSetUp_ThrowsNotFound()
    {
        await Assert.ThrowsAsync<NotFoundException>(() => _controller.Sync(ActivityHistoryFixtures.Entries(1)));

        _activityRepository.Entries.Should().BeEmpty();
    }

    [Fact]
    public async Task Sync_WhenThereAreOver5000Entries_DeletesTheOldest()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await _controller.Sync(ActivityHistoryFixtures.Entries(1));
        var oldest = _activityRepository.Entries.Single();
        _timeProvider.Now += TimeSpan.FromMinutes(1);

        await _controller.Sync(ActivityHistoryFixtures.Entries(5000));

        _activityRepository.Entries.Should().HaveCount(5000).And.NotContain(oldest);
    }
}
