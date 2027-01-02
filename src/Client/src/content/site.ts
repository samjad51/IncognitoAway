export const SITE = {
  name: "Keep It Blocked",
  url: "https://keepitblocked.com",
  description:
    "Block adult websites in every app and browser on Android. Add any site you choose, close incognito tabs and block apps, for your child’s phone or your own.",
  email: "smajenterprise@gmail.com",
  company: "Smaj Enterprise",
} as const;

export const PLAY_URL =
  "https://play.google.com/store/apps/details?id=com.smajenterprise.incognitoaway";

/** Password recovery still lives on the company site. Use the bare domain: www currently redirects to itself forever. */
export const RECOVER_URL = "https://smajenterprise.com/apps/incognitoaway/recover";

/** Opens the installed app from Chrome on Android, or Google Play if it isn't installed. */
export const LAUNCH_INTENT = `intent://LauncherActivity/#Intent;action=android.intent.action.VIEW;scheme=smaj;package=com.smajenterprise.incognitoaway;S.browser_fallback_url=${encodeURIComponent(PLAY_URL)};end`;

export const DIAL_CODE = "*#*#20017#*#*";

/** Must match ActivityLinkEmails.Subject in the API. */
export const ACTIVITY_EMAIL_SUBJECT = "Your link to view phone activity";

export const STRICT_EMAIL_URL = `mailto:${SITE.email}?subject=${encodeURIComponent("Keep It Blocked: Strict version")}`;

export const NAV = [
  { href: "/features", label: "Features" },
  { href: "/strict-mode", label: "Strict" },
  { href: "/faq", label: "FAQ" },
  { href: "/help", label: "Help" },
];

export const FOOTER = [
  {
    title: "App",
    links: [
      { href: "/features", label: "Features" },
      { href: "/strict-mode", label: "Strict protection" },
      { href: "/releases", label: "Release history" },
      { href: "/launch", label: "Open the app" },
    ],
  },
  {
    title: "Support",
    links: [
      { href: "/faq", label: "FAQ" },
      { href: "/help", label: "Help" },
      { href: "/help#password", label: "Forgot password" },
      { href: "/request-unlock-code", label: "Request an unlock code" },
      { href: `mailto:${SITE.email}`, label: "Email us" },
    ],
  },
  {
    title: "Legal",
    links: [
      { href: "/privacy", label: "Privacy policy" },
      { href: "/terms", label: "Terms of use" },
    ],
  },
];

export const BROWSERS = [
  "Google Chrome",
  "Microsoft Edge",
  "Brave",
  "Ecosia",
  "Iron Browser",
  "Yu Browser",
  "Start Internet Browser",
  "Chrome Beta",
  "Chrome Dev",
  "Chrome Canary",
];
