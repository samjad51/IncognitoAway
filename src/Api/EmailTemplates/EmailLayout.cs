using System.Net;

namespace KeepItBlocked.Api.EmailTemplates;

/// <summary>The colours match src/Client/src/app/globals.css.</summary>
internal static class EmailLayout
{
    public const string Snow = "#f5f5f7";
    public const string Mist = "#a9a4b0";
    public const string Line = "#2f2a36";
    public const string Violet = "#8f35bd";
    public const string Lilac = "#d6a4f5";
    public const string RaisedTile = "#1f1b24";
    private const string Ink = "#000000";
    private const string Tile = "#141217";

    private const string WebsiteUrl = "https://keepitblocked.com";

    /// <param name="heading">Plain text.</param>
    /// <param name="preview">Plain text that inboxes show after the subject.</param>
    /// <param name="content">HTML.</param>
    public static string Render(string heading, string preview, string content)
    {
        return $$"""
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width,initial-scale=1">
            <meta name="color-scheme" content="dark">
            <meta name="supported-color-schemes" content="dark">
            <meta name="format-detection" content="telephone=no,date=no,address=no,email=no">
            <title>{{WebUtility.HtmlEncode(heading)}}</title>
            <style>:root{color-scheme:dark}</style>
            </head>
            <body style="margin:0;padding:0;background:{{Ink}};-webkit-text-size-adjust:100%">
            <div style="display:none;max-height:0;overflow:hidden;opacity:0">{{WebUtility.HtmlEncode(preview)}}</div>
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" bgcolor="{{Ink}}" style="background:{{Ink}}"><tr>
            <td align="center" style="padding:36px 16px 40px;font-family:-apple-system,BlinkMacSystemFont,Inter,'Helvetica Neue',Arial,sans-serif;letter-spacing:-0.01em">
            <!--[if mso]><table role="presentation" width="560" align="center"><tr><td><![endif]-->
            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="max-width:560px">
            <tr><td align="center" style="padding:0 0 24px">
            <img src="{{WebsiteUrl}}/shield.png" alt="" height="56" style="display:block;height:56px;width:auto;border:0;margin:0 auto 10px">
            <a href="{{WebsiteUrl}}" style="font-size:17px;line-height:24px;font-weight:600;color:{{Snow}};text-decoration:none">Keep It Blocked</a>
            </td></tr>
            <tr><td bgcolor="{{Tile}}" style="background:{{Tile}};border-radius:28px;padding:32px 28px;text-align:left">
            <h1 style="margin:0;font-size:28px;line-height:32px;font-weight:600;letter-spacing:-0.022em;color:{{Snow}}">{{WebUtility.HtmlEncode(heading)}}</h1>
            {{content}}
            </td></tr>
            <tr><td align="center" style="padding:24px 12px 0;font-size:13px;line-height:20px;color:{{Mist}}">
            Sent by <a href="{{WebsiteUrl}}" style="color:{{Mist}};text-decoration:underline">Keep It Blocked</a>, a blocker for adult websites on Android.<br>
            <a href="{{WebsiteUrl}}/privacy" style="color:{{Mist}};text-decoration:underline">Privacy policy</a>
            </td></tr>
            </table>
            <!--[if mso]></td></tr></table><![endif]-->
            </td></tr></table>
            </body>
            </html>
            """;
    }
}
