using System.Collections.Generic;
using System.Linq;
using System.Net;

namespace KeepItBlocked.Api.EmailTemplates;

public record Email(string To, string Subject, string Text, string Html)
{
    internal static Email Build(string to, string subject, IReadOnlyList<Part> parts)
    {
        var text = string.Join("\n\n", parts.Select(part => part.Text)) + "\n";
        var html = EmailLayout.Render(subject, parts[0].Text, string.Concat(parts.Select(part => part.Html)));

        return new Email(to, subject, text, html);
    }

    internal record Part(string Text, string Html)
    {
        public static implicit operator Part(string paragraph)
        {
            return new Part(paragraph, Paragraph(EmailLayout.Snow, 17, Encode(paragraph)));
        }

        public static Part Note(string paragraph)
        {
            return new Part(paragraph, Paragraph(EmailLayout.Mist, 15, Encode(paragraph)));
        }

        public static Part List(IReadOnlyList<(string Label, string Text)> items)
        {
            var rows = items.Select((item, index) =>
                $"""
                 <tr><td style="padding:14px 18px;{(index == 0 ? "" : $"border-top:1px solid {EmailLayout.Line};")}">
                 <div style="font-size:13px;line-height:18px;color:{EmailLayout.Mist}">{Encode(item.Label)}</div>
                 <div style="font-size:16px;line-height:23px;color:{EmailLayout.Snow}">{Encode(item.Text)}</div>
                 </td></tr>
                 """);

            return new Part(
                string.Join("\n", items.Select(item => $"- {item.Label}: {item.Text}")),
                Box(string.Concat(rows)));
        }

        public static Part Button(string label, string url)
        {
            return new Part($"{label}:\n{url}",
                $"""
                 <table role="presentation" cellpadding="0" cellspacing="0" border="0" style="margin:28px 0 0"><tr>
                 <td bgcolor="{EmailLayout.Violet}" style="border-radius:999px;background:{EmailLayout.Violet}">
                 <a href="{Encode(url)}" style="display:inline-block;padding:13px 26px;font-size:17px;line-height:22px;font-weight:500;color:#ffffff;text-decoration:none">{Encode(label)}</a>
                 </td></tr></table>
                 """);
        }

        public static Part Link(string label, string url)
        {
            return new Part($"{label}:\n{url}", Paragraph(EmailLayout.Mist, 15,
                $"""<a href="{Encode(url)}" style="color:{EmailLayout.Lilac};text-decoration:underline">{Encode(label)}</a>"""));
        }

        public static Part Code(string code)
        {
            return new Part(code, Box(
                $"""
                 <tr><td style="padding:18px;font-family:ui-monospace,'SF Mono',Menlo,Consolas,monospace;font-size:14px;line-height:21px;letter-spacing:0;color:{EmailLayout.Lilac};word-break:break-all;overflow-wrap:anywhere;-webkit-user-select:all;user-select:all">{Encode(code)}</td></tr>
                 """));
        }

        private static string Paragraph(string color, int size, string html)
        {
            return $"""<p style="margin:16px 0 0;font-size:{size}px;line-height:1.47;color:{color}">{html}</p>""";
        }

        private static string Box(string rows)
        {
            return $"""
                    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="{EmailLayout.RaisedTile}" style="margin:20px 0 0;background:{EmailLayout.RaisedTile};border-radius:16px;table-layout:fixed">{rows}</table>
                    """;
        }

        private static string Encode(string text)
        {
            return WebUtility.HtmlEncode(text);
        }
    }
}
