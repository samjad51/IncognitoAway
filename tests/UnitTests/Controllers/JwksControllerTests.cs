using System.Linq;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Controllers;
using KeepItBlocked.Dtos.UnlockCodes;
using Xunit;

namespace KeepItBlocked.UnitTests.Controllers;

public class JwksControllerTests
{
    [Fact]
    public void GetKeys_ReturnsPublicKeysOnly()
    {
        var response = new JwksController().GetKeys();

        response.Keys.Should().BeEquivalentTo(UnlockPublicKeys.All);
        typeof(PublicJsonWebKey).GetProperties().Select(x => x.Name).Should().NotContain("D");
    }
}
