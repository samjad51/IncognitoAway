import type { Metadata } from "next";
import { Container, DownloadBand, MoreLink, PageHeader } from "@/components/ui";
import { BROWSERS } from "@/content/site";

export const metadata: Metadata = {
  title: "Features",
  description: "Incognito tab blocking, web filtering, app blocking, activity and the settings that keep them on.",
  alternates: { canonical: "/features" },
};

const FEATURES = [
  {
    title: "Tab blocking",
    intro: "Closes incognito and private tabs as soon as they open.",
    points: [
      ["Schedule", "Block all day, or only during hours you set, such as 9 pm to 7 am."],
      ["Closed tab message", "Show your own message when a tab is closed, with a vibration if you like."],
      ["Any language", "Recognises incognito tabs in the languages Chrome supports, not only English."],
    ],
  },
  {
    title: "Web filtering",
    intro: "Blocks adult sites in every app and browser, on Wi-Fi and mobile data.",
    points: [
      ["Your blocked sites", "Add any website. The whole site is blocked."],
      ["Choice of filter", "Adult content only, or add ads, drugs, or VPN and proxy sites. You can also use your own NextDNS or Control D profile."],
      ["SafeSearch", "Keep it on in Google, Bing, YouTube, DuckDuckGo, Brave Search and Yandex."],
      ["Pictures and videos", "Hide media on Reddit and X while posts and replies keep working."],
    ],
  },
  {
    title: "App blocking",
    intro: "Covers the apps you choose with a block screen when they’re opened.",
    points: [
      ["Popular apps first", "TikTok, Reddit, Instagram, Snapchat, Discord and others are listed at the top."],
      ["Stays blocked", "Updating or reinstalling an app doesn’t unblock it."],
      ["Your own message", "Write what the block screen says, such as “Go for a walk instead”."],
    ],
  },
  {
    title: "Activity",
    intro: "A record of what was played, downloaded or opened privately in supported browsers.",
    points: [
      ["Separate from the browser", "Clearing the browser’s history doesn’t clear this."],
      ["Kept on the phone", "It’s never sent anywhere. Record always, during scheduled hours, or never."],
    ],
  },
  {
    title: "Staying on",
    intro: "Adding protection is instant. Disabling it takes more.",
    points: [
      ["App password", "Needed to turn anything off or unblock it."],
      ["3-day delay", "Swap the password for an unlock code that only starts working three days after you create it."],
      ["Accountability partner", "Someone you trust is emailed if protection stops, is turned off or the app is uninstalled. They can also hold your unlock codes, and you can make theirs the only codes that work."],
      ["Protection alerts", "A notification on the phone if something stops working."],
    ],
  },
];

export default function Features() {
  return (
    <>
      <PageHeader title="Everything it blocks. And how it stays that way.">
        Use one feature or all of them. Each can be switched on separately.
      </PageHeader>
      <Container>
        {FEATURES.map(({ title, intro, points }) => (
          <section key={title} className="grid gap-8 border-t border-line py-14 md:grid-cols-[2fr_3fr] md:gap-16 md:py-20">
            <div>
              <h2 className="headline-lg">{title}</h2>
              <p className="mt-4 text-lg text-mist">{intro}</p>
            </div>
            <dl className="space-y-7 md:pt-3">
              {points.map(([term, detail]) => (
                <div key={term}>
                  <dt className="text-xl font-semibold">{term}</dt>
                  <dd className="mt-1 text-mist">{detail}</dd>
                </div>
              ))}
            </dl>
          </section>
        ))}
        <section id="browsers" className="rounded-tile bg-tile p-7 sm:p-12">
          <h2 className="headline-md">Browsers supported by tab blocking</h2>
          <ul className="mt-6 grid gap-x-8 gap-y-2 text-mist sm:grid-cols-2 lg:grid-cols-3">
            {BROWSERS.map((b) => <li key={b}>{b}</li>)}
          </ul>
          <p className="mt-6">
            The web filter works in every browser. If you&rsquo;re setting up a child&rsquo;s phone, use the Apps screen to block
            browsers that aren&rsquo;t on this list.
          </p>
          <MoreLink href="/strict-mode">Lock it all in place with Strict</MoreLink>
        </section>
      </Container>
      <DownloadBand />
    </>
  );
}
