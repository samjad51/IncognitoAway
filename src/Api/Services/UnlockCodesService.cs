using System;
using System.Collections.Generic;
using System.Threading.Tasks;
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
    // The Android app checks these too (PartnerToken.kt), so change them together.
    private const string Audience = "incognito-away-unlock";
    private const string PartnerClaim = "accountability-partner";

    private const int CodesPerAddressPerDay = 5;
    private static readonly TimeSpan ValidFor = TimeSpan.FromHours(24);

    private readonly IRateLimitsRepository _rateLimitsRepository;
    private readonly IMailProxy _mailProxy;
    private readonly IOptions<UnlockCodeOptions> _options;
    private readonly TimeProvider _timeProvider;

    public UnlockCodesService(
        IRateLimitsRepository rateLimitsRepository,
        IMailProxy mailProxy,
        IOptions<UnlockCodeOptions> options,
        TimeProvider timeProvider)
    {
        _rateLimitsRepository = rateLimitsRepository;
        _mailProxy = mailProxy;
        _options = options;
        _timeProvider = timeProvider;
    }

    /// <summary>
    /// Emails the partner a code that unlocks any device with this partner for the next 24 hours. The code is never
    /// returned or logged, because only the partner should see it.
    /// </summary>
    public async Task Send(CreateUnlockCodeRequest request)
    {
        var partnerEmail = request.PartnerEmail.NormaliseEmail();
        var code = CreateCode(partnerEmail);

        if (!await _rateLimitsRepository.TryUse($"unlock-code:{partnerEmail}", CodesPerAddressPerDay, TimeSpan.FromDays(1)))
        {
            throw new TooManyRequestsException();
        }

        await _mailProxy.SendEmail(UnlockCodeEmails.UnlockCode(partnerEmail, code));
    }

    private string CreateCode(string partnerEmail)
    {
        var now = _timeProvider.GetUtcNow();
        var handler = new JsonWebTokenHandler { SetDefaultTimesOnTokenCreation = false };

        return handler.CreateToken(new SecurityTokenDescriptor
        {
            Issuer = _options.Value.Issuer,
            Audience = Audience,
            IssuedAt = now.UtcDateTime,
            Expires = (now + ValidFor).UtcDateTime,
            Claims = new Dictionary<string, object> { [PartnerClaim] = partnerEmail },
            SigningCredentials = new SigningCredentials(GetPrivateKey(), SecurityAlgorithms.EcdsaSha256)
        });
    }

    private JsonWebKey GetPrivateKey()
    {
        try
        {
            return new JsonWebKey(_options.Value.PrivateKeyJwk);
        }
        catch (ArgumentException)
        {
            // The parser's own message can quote the key.
            throw new InvalidOperationException("UnlockCodeOptions:PrivateKeyJwk isn't a valid JWK");
        }
    }
}
