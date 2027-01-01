using System;
using System.Collections.Generic;
using System.Threading.Tasks;
using KeepItBlocked.Api.Configuration.Constants;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Exceptions;
using KeepItBlocked.Api.Extensions;
using KeepItBlocked.Api.Proxies;
using KeepItBlocked.Api.Repositories;
using KeepItBlocked.Dtos.UnlockCodes;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.JsonWebTokens;
using Microsoft.IdentityModel.Tokens;

namespace KeepItBlocked.Api.Services;

public class UnlockCodesService
{
    // The Android app checks this too (PartnerToken.kt), so change them together.
    private const string PartnerClaim = "accountability-partner";

    private const int CodesPerAddressPerDay = 5;
    private static readonly TimeSpan ValidFor = TimeSpan.FromHours(24);

    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<TokenSigningOptions> _options;
    private readonly TimeProvider _timeProvider;

    public UnlockCodesService(
        IRateLimitsRepository rateLimitsRepository,
        IMailProxy mailProxy,
        IOptions<TokenSigningOptions> options,
        TimeProvider timeProvider)
    {
        _rateLimitsRepository = rateLimitsRepository;
        _mailProxy = mailProxy;
        _options = options;
        _timeProvider = timeProvider;
    }

    /// <summary>Emails the partner a code that unlocks any device with this partner for the next 24 hours.</summary>
    public async Task Send(CreateUnlockCodeRequest request)
    {
        var partnerEmail = request.PartnerEmail.NormaliseEmail();
        var code = CreateCode(_options.Value, partnerEmail, _timeProvider.GetUtcNow(), ValidFor);

        if (!await _rateLimitsRepository.TryUse($"unlock-code:{partnerEmail}", CodesPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            throw new TooManyRequestsException();
        }

        await _mailProxy.SendEmail(UnlockCodeEmails.UnlockCode(partnerEmail, code));
    }

    /// <summary><paramref name="partnerEmail"/> must be in its normalised form.</summary>
    public static string CreateCode(TokenSigningOptions options, string partnerEmail, DateTimeOffset now, TimeSpan validFor)
    {
        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = options.Issuer,
            Audience = TokenAudiences.UnlockCode,
            IssuedAt = now.UtcDateTime,
            Expires = (now + validFor).UtcDateTime,
            Claims = new Dictionary<string, object> { [PartnerClaim] = partnerEmail },
            SigningCredentials = options.GetSigningCredentials()
        });
    }
}
