using System;
using KeepItBlocked.Api.Repositories;
using NSubstitute;

namespace KeepItBlocked.UnitTests.Fakes;

public static class RateLimitsRepositoryFakes
{
    public static IRateLimitsRepository Default => Substitute.For<IRateLimitsRepository>().Configure("", true);

    /// <summary>Allows or refuses uses of keys that start with <paramref name="keyPrefix"/>.</summary>
    public static IRateLimitsRepository Configure(this IRateLimitsRepository instance, string keyPrefix, bool isAllowed)
    {
        instance.TryUse(Arg.Is<string>(x => x != null && x.StartsWith(keyPrefix)), Arg.Any<int>(), Arg.Any<TimeSpan>()).Returns(isAllowed);
        return instance;
    }
}
