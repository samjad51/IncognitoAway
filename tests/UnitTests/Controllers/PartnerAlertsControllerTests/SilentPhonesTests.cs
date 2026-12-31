using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Models;
using NSubstitute;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers.PartnerAlertsControllerTests;

public class SilentPhonesTests : PartnerAlertsControllerTestsBase
{
    [Fact]
    public async Task Check_WhenPhoneIsSilentFor24Hours_TellsPartnerOnce()
    {
        await SetUpConfirmedPartner();

        _timeProvider.Now += TimeSpan.FromHours(24) - TimeSpan.FromMinutes(1);
        await _silentPhonesService.Check();
        _mailProxy.Sent.Should().BeEmpty();

        _timeProvider.Now += TimeSpan.FromMinutes(1);
        await _silentPhonesService.Check();
        await _silentPhonesService.Check();
        _mailProxy.Sent.Should().ContainSingle().Which.Text.Should().Contain("hasn't checked in for 24 hours");
    }

    [Fact]
    public async Task Check_WhenPhoneChecksInAndGoesSilentAgain_TellsPartnerAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await _silentPhonesService.Check();

        await Sync();
        _timeProvider.Now += TimeSpan.FromHours(24);
        await _silentPhonesService.Check();

        _mailProxy.Sent.Should().HaveCount(2);
    }

    [Fact]
    public async Task Check_WhenEmailFails_TriesAgain()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(24);
        _mailProxy.IsDown = true;
        await _silentPhonesService.Check();

        _mailProxy.IsDown = false;
        await _silentPhonesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
    }

    [Fact]
    public async Task Check_AfterOurOwnDowntime_GivesPhonesTimeToCheckIn()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromHours(30);
        SetLastCheck(TimeSpan.FromHours(30), TimeSpan.FromDays(100));

        await _silentPhonesService.Check();

        _mailProxy.Sent.Should().BeEmpty();
        var saved = (SilenceCheck)_silenceChecksRepository.ReceivedCalls()
            .Last(x => x.GetMethodInfo().Name == nameof(_silenceChecksRepository.Save))
            .GetArguments().Single()!;
        saved.Should().BeEquivalentTo(new SilenceCheck { LastRunAt = _timeProvider.Now, RunningSince = _timeProvider.Now });
    }

    [Fact]
    public async Task Check_WhenPhoneIsSilentFor30Days_ForgetsIt()
    {
        await SetUpConfirmedPartner();
        _timeProvider.Now += TimeSpan.FromDays(30);

        await _silentPhonesService.Check();
        await _silentPhonesService.Check();

        _mailProxy.Sent.Should().ContainSingle();
        var phone = await _phonesRepository.GetByTokenHash(PhoneToken.Sha256());
        phone.Should().BeNull();
    }
}
