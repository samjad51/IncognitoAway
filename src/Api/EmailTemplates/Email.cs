using System.Collections.Generic;
using System.Linq;
using System.Net;

namespace KeepItBlocked.Api.EmailTemplates;

public record Email(string To, string Subject, string Text, string Html)
{
    /// <summary>Builds the plain text and HTML versions from the same content.</summary>
    internal static Email Build(string to, string subject, IReadOnlyList<Part> parts)
    {
        var text = string.Join("\n\n", parts.Select(part => part.Text)) + "\n";
        var html = string.Concat(parts.Select(part => part.Html));

        return new Email(to, subject, text,
            $"""<div style="font-family:sans-serif;font-size:16px;line-height:1.5;max-width:560px">{html}</div>""");
    }

    internal record Part(string Text, string Html)
    {
        public static implicit operator Part(string paragraph)
        {
            return new Part(paragraph, $"<p>{Encode(paragraph)}</p>");
        }

        public static Part List(IReadOnlyList<string> items)
        {
            return new Part(
                string.Join("\n", items.Select(item => $"- {item}")),
                $"<ul>{string.Concat(items.Select(item => $"<li>{Encode(item)}</li>"))}</ul>");
        }

        public static Part Link(string label, string url)
        {
            return new Part($"{label}:\n{url}", $"""<p><a href="{Encode(url)}">{Encode(label)}</a></p>""");
        }

        public static Part Code(string code)
        {
            return new Part(code, $"""<p style="font-family:monospace;word-break:break-all">{Encode(code)}</p>""");
        }

        private static string Encode(string text)
        {
            return WebUtility.HtmlEncode(text);
        }
    }
}
