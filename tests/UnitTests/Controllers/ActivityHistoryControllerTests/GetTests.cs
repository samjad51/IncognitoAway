using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Dtos.ActivityHistory;
using KeepItBlocked.UnitTests.Fakes;
using KeepItBlocked.UnitTests.Fixtures;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.ActivityHistoryControllerTests;

public class GetTests : ActivityHistoryControllerTestsBase
{
    [Fact]
    public async Task Get_ReturnsOnlyWhatIsNeededToDecrypt()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await SendAndOpenLink();

        var response = await _controller.Get();

        response.Should().BeEquivalentTo(new GetActivityHistoryResponse
        {
            DeviceId = DeviceId.ToString(), Iterations = 600_000
        });
    }

    [Fact]
    public async Task Get_WhenHistoryWasDeleted_ThrowsNotFound()
    {
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await SendAndOpenLink();
        await _controller.Delete();

        await Assert.ThrowsAsync<NotFoundException>(() => _controller.Get());
        await Assert.ThrowsAsync<NotFoundException>(() => _controller.GetEntries(null));
    }

    [Fact]
    public async Task GetEntries_ReturnsEveryEntryInPages()
    {
        var request = ActivityHistoryFixtures.Entries(501);
        await _controller.Save(ActivityHistoryFixtures.SaveRequest());
        await SendAndOpenLink();
        await _controller.Sync(request);

        var first = await _controller.GetEntries(null);
        var second = await _controller.GetEntries(first.NextAfter);

        first.Entries.Should().HaveCount(500);
        first.NextAfter.Should().Be(first.Entries[^1].Id);
        second.NextAfter.Should().BeNull();
        first.Entries.Concat(second.Entries).Should().BeEquivalentTo(request.Entries);
    }
}
