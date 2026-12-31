using System.Collections.Generic;
using System.Net.Http;
using System.Threading.Tasks;
using KeepItBlocked.Api.EmailTemplates;
using KeepItBlocked.Api.Proxies;

namespace KeepItBlocked.UnitTests.Fakes;

public class FakeMailProxy : IMailProxy
{
    public List<Email> Sent { get; } = [];
    public bool IsDown { get; set; }

    public Task SendEmail(Email email)
    {
        if (IsDown)
        {
            throw new HttpRequestException("Mail is down");
        }

        Sent.Add(email);
        return Task.CompletedTask;
    }
}
