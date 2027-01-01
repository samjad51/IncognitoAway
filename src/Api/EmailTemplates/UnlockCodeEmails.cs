using static KeepItBlocked.Api.EmailTemplates.Email;

namespace KeepItBlocked.Api.EmailTemplates;

public static class UnlockCodeEmails
{
    public static Email UnlockCode(string to, string code)
    {
        return Build(to, "Someone asked you for a Keep It Blocked unlock code",
        [
            "Someone who added your address in Keep It Blocked asked for a code that turns off protection on their phone.",
            "Talk to them first. If you agree, send them this code. It works for 24 hours.",
            Part.Code(code),
            Part.Note("If you don't agree, or don't know who asked, ignore this email. The code does nothing unless you share it.")
        ]);
    }
}
