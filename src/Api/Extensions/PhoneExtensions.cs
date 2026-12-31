using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Models;

namespace KeepItBlocked.Api.Extensions;

public static class PhoneExtensions
{
    public static PartnerRecipient ToRecipient(this Phone phone, string webClientBaseUrl)
    {
        return new PartnerRecipient(
            phone.PartnerEmail,
            phone.Name,
            $"{webClientBaseUrl}/partner-alerts?token={phone.LinkToken}");
    }
}
