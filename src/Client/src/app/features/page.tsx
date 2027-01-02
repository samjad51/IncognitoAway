import type { Metadata } from "next";
import { Container, DownloadBand, MoreLink, PageHeader } from "@/components/ui";
import { BROWSERS } from "@/content/site";

export const metadata: Metadata = {
  title: "Features",
  description: "Block adult websites and any site you choose, keep SafeSearch on, close incognito tabs, block apps, and stop it all being turned off.",
  alternates: { canonical: "/features" },
};

const FEATURES = [
  {
    id: "web-filter",
    title: "Web filter",
    intro: "Blocks adult sites in every app and browser, in incognito too, on Wi-Fi and mobile data.",
    points: [
      ["Choice of filter", "The recommended filter blocks adult, scam and malware sites. Others add ads, drugs, or VPN and proxy sites. You can also use your own NextDNS or Control D profile."],
      ["Your blocked sites", "Add any website. The whole site is blocked."],
      ["SafeSearch", "On from the start in Google, Bing, DuckDuckGo, Brave Search, Startpage and Yandex."],
      ["YouTube Restricted Mode", "Hide videos that may be mature. It also turns off comments on all YouTube videos."],
      ["Harder to get around", "Well-known DNS services are blocked, and Chrome’s secure DNS setting is covered with a block screen."],
      ["Pictures and videos", "Hide media on Reddit and X while posts and replies keep working."],
    ],
  },
  {
    id: "tab-blocking",
    title: "Incognito blocking",
    intro: "Closes incognito and private tabs as soon as they open.",
    points: [
      ["Schedule", "Block all day, or only during hours you set, such as 9 pm to 7 am."],
      ["Closed tab message", "Show your own message when a tab is closed, with a vibration if you like."],
      ["Any language", "Recognises incognito tabs in the languages Chrome supports, not only English."],
    ],
  },
  {
    id: "app-blocking",
    title: "App blocking",
    intro: "Covers the apps you choose with a block screen when they’re opened.",
    points: [
      ["Popular apps first", "TikTok, Reddit, Instagram, Snapchat, Discord and others are one tap away. Block the app, its website, or both."],
      ["Set the hours", "Block an app or website all day, or only at certain times, such as TikTok from 9 am to 5 pm."],
      ["Unsupported browsers", "Browsers whose incognito tabs can’t be closed, such as Samsung Internet and Firefox, are blocked unless you turn this off."],
      ["Stays blocked", "Updating or reinstalling an app doesn’t unblock it."],
      ["Your own message", "Write what the block screen says, such as “Go for a walk instead”."],
    ],
  },
  {
    id: "activity",
    title: "Activity",
    intro: "A record of what was played, downloaded or opened privately in supported browsers.",
    points: [
      ["Separate from the browser", "Clearing the browser’s history doesn’t clear this."],
      ["Kept on the phone", "It stays there unless you choose to view it on the web. Record always, during scheduled hours, or never."],
      ["View it on the web", "Turn this on and we’ll email your accountability partner a link. It opens in any browser with your app password, which encrypts the activity before it leaves the phone."],
    ],
  },
  {
    id: "staying-on",
    title: "Staying on",
    intro: "Adding protection is instant. Disabling it takes more.",
    points: [
      ["App password", "Needed to turn anything off or unblock it."],
      ["3-day delay", "Swap the password for an unlock code that only starts working three days after you create it."],
      ["Accountability partner", "Someone you trust can give you an unlock code without the 3-day wait. You can make theirs the only codes that work, and choose to email them if protection stops."],
      ["Protection alerts", "Be told if something stops working: on the phone, by email to your accountability partner, or both."],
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
        {FEATURES.map(({ id, title, intro, points }) => (
          <section key={id} id={id} className="grid gap-8 border-t border-line py-14 md:grid-cols-[2fr_3fr] md:gap-16 md:py-20">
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
          <h2 className="headline-md">Browsers supported by incognito blocking</h2>
          <ul className="mt-6 grid gap-x-8 gap-y-2 text-mist sm:grid-cols-2 lg:grid-cols-3">
            {BROWSERS.map((b) => <li key={b}>{b}</li>)}
          </ul>
          <p className="mt-6">
            The web filter works in every browser. If you&rsquo;re setting up a child&rsquo;s phone, use the Block list to block
            browsers that aren&rsquo;t on this list.
          </p>
          <MoreLink href="/strict-mode">Lock it all in place with Strict</MoreLink>
        </section>
      </Container>
      <DownloadBand />
    </>
  );
}
