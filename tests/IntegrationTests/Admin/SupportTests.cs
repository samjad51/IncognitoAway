using System;
using System.Linq;
using System.Threading.Tasks;
using FluentAssertions;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Services;
using Microsoft.Extensions.Configuration;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;
using Xunit;

namespace KeepItBlocked.IntegrationTests.Admin;

/// <summary>Tasks for the support team, run by hand. See "Codes from support" in src/Api/README.md.</summary>
public class SupportTests
{
    private const string PartnerEmailVariable = "SUPPORT_PARTNER_EMAIL";
    private static readonly TimeSpan ValidFor = TimeSpan.FromDays(3);

    private readonly ITestOutputHelper _output;

    public SupportTests(ITestOutputHelper output)
    {
        _output = output;
    }

    public static bool HasPartnerEmail => !string.IsNullOrWhiteSpace(Environment.GetEnvironmentVariable(PartnerEmailVariable));

    /// <summary>Prints an unlock code for the partner, after checking that devices will accept it.</summary>
    [Fact(Skip = $"Admin only. Set {PartnerEmailVariable} to run it.", SkipUnless = nameof(HasPartnerEmail))]
    public async Task CreateUnlockCode()
    {
        var partnerEmail = Environment.GetEnvironmentVariable(PartnerEmailVariable)!.NormaliseEmail();
        partnerEmail.Should().MatchRegex(@"^[^\s@]+@[^\s@]+\.[^\s@]+$");
        var options = GetOptions();
        var now = DateTimeOffset.UtcNow;

        var code = UnlockCodesService.CreateCode(options, partnerEmail, now, ValidFor);

        var result = await new JsonWebTokenHandler().ValidateTokenAsync(code, new TokenValidationParameters
        {
            IssuerSigningKeys = UnlockPublicKeys.All.Select(x => new JsonWebKey { Kty = "EC", Crv = "P-256", Kid = x.Kid, X = x.X, Y = x.Y }),
            ValidIssuer = options.Issuer,
            ValidAudience = UnlockCodesService.Audience
        });
        result.IsValid.Should().BeTrue("the private key must match one in UnlockPublicKeys.cs, or devices reject the code");

        _output.WriteLine($"Unlock code for {partnerEmail}, until {now + ValidFor:d MMM yyyy, h:mm tt} UTC:");
        _output.WriteLine(code);
    }

    private static UnlockCodeOptions GetOptions()
    {
        var configuration = new ConfigurationBuilder()
            .SetBasePath(AppContext.BaseDirectory)
            .AddJsonFile("appsettings.json")
            .AddUserSecrets(typeof(UnlockCodesService).Assembly)
            .AddEnvironmentVariables()
            .Build();

        var options = configuration.GetSection("unlockCodeOptions").Get<UnlockCodeOptions>();
        options?.PrivateKeyJwk.Should().NotBeNullOrEmpty("UnlockCodeOptions:PrivateKeyJwk signs the code");
        return options!;
    }
}
