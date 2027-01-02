using System;
using System.Linq;
using System.Net;
using FluentAssertions;
using KeepItBlocked.Api.EmailTemplates;
using Xunit;

namespace KeepItBlocked.UnitTests.EmailTemplates;

public class EmailTests
{
    private static readonly PartnerRecipient Recipient = new("a@example.com", "O'Neil", "https://example.test/partner-alerts?a=1&token=x");

    public static TheoryData<string> Names => ["confirmation", "events", "silence", "removed", "code", "activity"];

    [Theory]
    [MemberData(nameof(Names))]
    public void Html_SaysTheSameAsTheText(string name)
    {
        var email = Create(name);
        var html = WebUtility.HtmlDecode(email.Html);

        html.Should().Contain($">{email.Subject}</h1>");
        var phrases = email.Text
            .Split('\n', StringSplitOptions.RemoveEmptyEntries)
            .SelectMany(x => x.StartsWith("- ") ? x[2..].Split(": ", 2) : [x.TrimEnd(':')]);
        phrases.Should().AllSatisfy(x => html.Should().Contain(x));
    }

    [Fact]
    public void Html_EncodesNamesAndLinks()
    {
        var html = PartnerAlertEmails.Confirmation(Recipient with { Name = "<b>Alex</b>" }).Html;

        html.Should().NotContain("<b>").And.Contain("&lt;b&gt;Alex");
        html.Should().Contain("href=\"https://example.test/partner-alerts?a=1&amp;token=x\"");
    }

    private static Email Create(string name)
    {
        return name switch
        {
            "confirmation" => PartnerAlertEmails.Confirmation(Recipient),
            "events" => PartnerAlertEmails.Events(Recipient, [new PartnerNotification("The web filter stopped.", DateTimeOffset.UnixEpoch)]),
            "silence" => PartnerAlertEmails.Silence(Recipient, 24),
            "removed" => PartnerAlertEmails.Removed(Recipient.To, Recipient.Name),
            "activity" => ActivityLinkEmails.Link(Recipient.To, Recipient.Name, Recipient.Link),
            _ => UnlockCodeEmails.UnlockCode(Recipient.To, "eyJ.code.x")
        };
    }
}
