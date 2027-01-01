using System;
using System.Collections.Generic;
using System.Linq;
using FluentAssertions;
using KeepItBlocked.Api.Configuration;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.UnitTests.Fixtures;
using Microsoft.Extensions.Configuration;
using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.Options;
using Xunit;
using static KeepItBlocked.UnitTests.Fixtures.TokenSigningOptionsFixtures;

namespace KeepItBlocked.UnitTests.Configuration;

public class TokenSigningOptionsTests
{
    [Theory]
    [InlineData("{0}")]
    [InlineData(" {0} ")]
    [InlineData("{{\"keys\":{0}}}")]
    public void Options_ReadsKeysInOrder(string format)
    {
        var first = CreateRsaKey("first");
        var second = CreateKey("second");

        var options = GetOptions(string.Format(format, ToJson(first, second)));

        options.Issuer.Should().Be(Issuer);
        options.GetKeys().Select(x => (x.Kid, x.D)).Should().Equal(("first", first.D), ("second", second.D));
        options.GetSigningCredentials().Kid.Should().Be("first");
        options.GetSigningCredentials().Algorithm.Should().Be("RS256");
    }

    [Theory]
    [InlineData("\"d\"")]
    [InlineData("\"kid\"")]
    [InlineData("\"x\"")]
    [InlineData("\"EC\"")]
    [InlineData("\"P-256\"")]
    public void Options_WhenAKeyCannotBeUsed_ThrowsWithoutQuotingIt(string replaced)
    {
        var key = CreateKey();

        var exception = Assert.Throws<OptionsValidationException>(() => GetOptions(ToJson(key).Replace(replaced, "\"other\"")));

        exception.Message.Should().Contain("tokenSigningOptions:signingKeys").And.NotContain(key.D);
    }

    [Fact]
    public void Options_WhenAnRsaKeyIsTooShort_Throws()
    {
        Assert.Throws<OptionsValidationException>(() => GetOptions(ToJson(CreateRsaKey(bits: 1024))));
    }

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    [InlineData("[]")]
    [InlineData("{}")]
    public void Options_WhenThereAreNoKeys_Throws(string? signingKeys)
    {
        Assert.Throws<OptionsValidationException>(() => GetOptions(signingKeys));
    }

    [Fact]
    public void Options_WhenJsonIsMalformed_ThrowsWithoutQuotingIt()
    {
        var exception = Assert.Throws<InvalidOperationException>(() => GetOptions("[{\"d\":secret"));

        exception.ToString().Should().Contain("tokenSigningOptions:signingKeys").And.NotContain("secret");
    }

    private static TokenSigningOptions GetOptions(string? signingKeys)
    {
        var configuration = new ConfigurationBuilder().AddInMemoryCollection(new Dictionary<string, string?>
        {
            ["tokenSigningOptions:issuer"] = Issuer,
            ["tokenSigningOptions:signingKeys"] = signingKeys
        });

        return new ServiceCollection()
            .RegisterOptions(configuration.Build())
            .BuildServiceProvider()
            .GetRequiredService<IOptions<TokenSigningOptions>>()
            .Value;
    }
}
