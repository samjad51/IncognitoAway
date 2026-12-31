using System.Threading.Tasks;
using Amazon.SimpleEmail;
using Amazon.SimpleEmail.Model;
using KeepItBlocked.Api.Configuration.Options;
using KeepItBlocked.Api.EmailTemplates;
using Microsoft.Extensions.Options;

namespace KeepItBlocked.Api.Proxies;

public interface IMailProxy
{
    /// <summary>Throws if the email wasn't accepted for delivery.</summary>
    Task SendEmail(Email email);
}

/// <summary>Sends through Amazon SES.</summary>
public class MailProxy : IMailProxy
{
    private readonly IAmazonSimpleEmailService _sesClient;
    private readonly IOptions<SystemEmailOptions> _options;

    public MailProxy(IAmazonSimpleEmailService sesClient, IOptions<SystemEmailOptions> options)
    {
        _sesClient = sesClient;
        _options = options;
    }

    public async Task SendEmail(Email email)
    {
        await _sesClient.SendEmailAsync(new SendEmailRequest
        {
            Source = $"\"{_options.Value.FromName}\" <{_options.Value.FromAddress}>",
            Destination = new Destination { ToAddresses = [email.To] },
            Message = new Message
            {
                Subject = Utf8(email.Subject),
                Body = new Body { Text = Utf8(email.Text), Html = Utf8(email.Html) }
            }
        });
    }

    private static Content Utf8(string text)
    {
        return new Content { Charset = "UTF-8", Data = text };
    }
}
