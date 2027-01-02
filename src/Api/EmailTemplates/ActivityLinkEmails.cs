using static KeepItBlocked.Api.EmailTemplates.Email;

namespace KeepItBlocked.Api.EmailTemplates;

public static class ActivityLinkEmails
{
    /// <summary>
    /// The website and app tell people to search for this, so it must match ACTIVITY_EMAIL_SUBJECT in site.ts and
    /// ActivityWebView.EMAIL_SUBJECT in the app.
    /// </summary>
    public const string Subject = "Your link to view phone activity";

    /// <param name="name">The phone user's name, if it's known.</param>
    public static Email Link(string to, string? name, string link)
    {
        var phone = name == null ? "a phone" : $"{name}'s phone";
        return Build(to, Subject,
        [
            $"Keep It Blocked is set up on {phone}, and your address was added to view its activity: videos and music played, files downloaded and incognito tabs opened.",
            "You'll need the app password from the phone. If you don't have it, ask the person who set up the app.",
            Part.Button("View activity", link),
            Part.Note("Keep this email. The link works for a year, unless web viewing is turned off or your address is changed in the app. If you lose it, search your inbox for the subject of this email, or ask for it to be sent again from Activity in the app."),
            Part.Note("If you don't know whose phone this is, ignore this email.")
        ]);
    }
}
