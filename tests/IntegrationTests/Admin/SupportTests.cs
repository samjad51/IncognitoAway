using System;
using System.Collections.Generic;
using System.Net.Http;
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
    private const string PhoneIdVariable = "SUPPORT_PHONE_ID";
    private const string SigningKeysVariable = "SUPPORT_SIGNING_KEYS";
    private static readonly TimeSpan ValidFor = TimeSpan.FromDays(3);

    private readonly ITestOutputHelper _output;

    public SupportTests(ITestOutputHelper output)
    {
        _output = output;
    }

    public static bool HasPartnerEmail => !string.IsNullOrWhiteSpace(Environment.GetEnvironmentVariable(PartnerEmailVariable));
    public static bool HasPhoneId => !string.IsNullOrWhiteSpace(Environment.GetEnvironmentVariable(PhoneIdVariable));

    /// <summary>Prints an unlock code for the partner, after checking that devices will accept it.</summary>
    [Fact(Skip = $"Admin only. Set {PartnerEmailVariable} to run it.", SkipUnless = nameof(HasPartnerEmail))]
    public async Task CreateUnlockCode()
    {
        var partnerEmail = Environment.GetEnvironmentVariable(PartnerEmailVariable)!.NormaliseEmail();
        partnerEmail.Should().MatchRegex(@"^[^\s@]+@[^\s@]+\.[^\s@]+$");
        var options = GetOptions();
        var now = DateTimeOffset.UtcNow;

        var code = UnlockCodesService.CreateCode(options, partnerEmail, now, ValidFor);
        await ShouldBeAccepted(code, TokenAudiences.UnlockCode, options);
        _output.WriteLine($"Unlock code for {partnerEmail}, until {now + ValidFor:d MMM yyyy, h:mm tt} UTC:");
        _output.WriteLine(code);
    }

    /// <summary>Prints a code that replaces a phone's app password, after checking that the phone will accept it.</summary>
    [Fact(Skip = $"Admin only. Set {PhoneIdVariable} to run it.", SkipUnless = nameof(HasPhoneId))]
    public async Task CreatePasswordResetCode()
    {
        var phoneId = PasswordResetCodes.NormalisePhoneId(Environment.GetEnvironmentVariable(PhoneIdVariable)!);
        phoneId.Should().NotBeNull($"{PhoneIdVariable} should look like K7QM-2XHD");
        var options = GetOptions();
        var now = DateTimeOffset.UtcNow;

        var code = PasswordResetCodes.Create(options, phoneId!, now, ValidFor);
        await ShouldBeAccepted(code, TokenAudiences.PasswordReset, options);

        _output.WriteLine($"Password reset code for phone {phoneId}, until {now + ValidFor:d MMM yyyy, h:mm tt} UTC:");
        _output.WriteLine(code);
    }

    private static async Task ShouldBeAccepted(string code, string audience, TokenSigningOptions options)
    {
        using var client = new HttpClient();
        var publishedKeys = await client.GetStringAsync($"{options.Issuer}/jwks", TestContext.Current.CancellationToken);
        var result = await new JsonWebTokenHandler().ValidateTokenAsync(code, new TokenValidationParameters
        {
            IssuerSigningKeys = new JsonWebKeySet(publishedKeys).Keys,
            ValidIssuer = options.Issuer,
            ValidAudience = audience
        });
        result.IsValid.Should().BeTrue("the key must be one that the API publishes, or devices reject the code");
    }

    private static TokenSigningOptions GetOptions()
    {
        var keys = Environment.GetEnvironmentVariable(SigningKeysVariable);
        keys.Should().NotBeNullOrEmpty($"{SigningKeysVariable} signs the code");

        var configuration = new ConfigurationBuilder()
            .SetBasePath(AppContext.BaseDirectory)
            .AddJsonFile("appsettings.Aws.Production.json")
            .AddInMemoryCollection([KeyValuePair.Create<string, string?>("tokenSigningOptions:signingKeys", keys)])
            .Build();

        return configuration.GetSection("tokenSigningOptions").Get<TokenSigningOptions>()!;
    }
}
