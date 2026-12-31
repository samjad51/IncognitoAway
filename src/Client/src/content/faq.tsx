import Link from "next/link";
import type { ReactNode } from "react";
import { BROWSERS, DIAL_CODE, RECOVER_URL, SITE } from "./site";

export type FaqItem = { id: string; question: string; answer: ReactNode };
export type FaqGroup = { id: string; title: string; items: FaqItem[] };

const email = <a href={`mailto:${SITE.email}`}>{SITE.email}</a>;

// Adapted from the help text in the Android app (res/values/strings.xml). Keep the two in step.
export const FAQ: FaqGroup[] = [
  {
    id: "basics",
    title: "The basics",
    items: [
      {
        id: "what-is-it",
        question: "What does Incognito Away do?",
        answer: (
          <p>
            It closes incognito tabs as soon as they open. You can also turn on a web filter that blocks adult sites and
            sites you choose, and block apps such as TikTok or Reddit. It&rsquo;s made for parents setting up a child&rsquo;s
            phone, and for anyone who wants to block content on their own.
          </p>
        ),
      },
      {
        id: "browsers",
        question: "Which browsers does it work with?",
        answer: (
          <>
            <p>Tab blocking works with:</p>
            <ul>{BROWSERS.map((b) => <li key={b}>{b}</li>)}</ul>
            <p>The web filter works in every browser and app.</p>
          </>
        ),
      },
      {
        id: "more-browsers",
        question: "Will more browsers be supported?",
        answer: (
          <p>
            Yes, when it becomes possible. Other browsers don&rsquo;t currently show when a private tab is open in a way the
            app can detect. Until then, you can block those browsers under App Blocking.
          </p>
        ),
      },
      {
        id: "devices",
        question: "Which phones can I use it on?",
        answer: (
          <p>
            Any phone or tablet with Android 6.0 or later. <Link href="/strict-mode">Strict protection</Link> needs Android 10
            or later. There&rsquo;s no iPhone or desktop version yet.
          </p>
        ),
      },
    ],
  },
  {
    id: "privacy",
    title: "Privacy and permissions",
    items: [
      {
        id: "notification-access",
        question: "Why does it need notification access?",
        answer: (
          <>
            <p>
              Browsers show a notification while an incognito tab is open. Incognito Away uses that notification to find the
              tab and close it.
            </p>
            <p>Only notifications from supported browsers are checked. Notifications from your other apps are never read.</p>
          </>
        ),
      },
      {
        id: "accessibility-access",
        question: "Why does app blocking need accessibility access?",
        answer: (
          <>
            <p>
              It&rsquo;s how the app knows a blocked app has been opened, so it can cover it with a block screen. It only sees
              which app is opened. It can&rsquo;t read what&rsquo;s on your screen or what you type, and nothing is stored or
              sent anywhere.
            </p>
            <p>
              If Android says <strong>Restricted setting</strong> when you turn it on, open Settings › Apps › Incognito Away,
              tap the menu in the top corner and choose <strong>Allow restricted settings</strong>.
            </p>
          </>
        ),
      },
      {
        id: "data",
        question: "What leaves my phone?",
        answer: (
          <>
            <p>
              Your activity record, settings and block lists stay on your phone. If you turn on the web filter, the addresses
              of the sites and services your phone looks up go to the DNS filter you choose, so it can block adult sites. It
              doesn&rsquo;t see the pages you view or anything you type.
            </p>
            <p>The <Link href="/privacy">privacy policy</Link> has the details.</p>
          </>
        ),
      },
      {
        id: "activity",
        question: "Why doesn’t Activity show every website visited?",
        answer: (
          <p>
            Android doesn&rsquo;t let other apps read browser history. What Incognito Away can record is videos and music
            played, files downloaded and incognito tabs opened in supported browsers. You can turn this off under Tab Blocking.
          </p>
        ),
      },
    ],
  },
  {
    id: "blocking",
    title: "Blocking sites and apps",
    items: [
      {
        id: "block-sites",
        question: "How do I block a specific website?",
        answer: (
          <p>
            Open Web Filtering and add it under <strong>Your blocked sites</strong>, for example reddit.com. Its subdomains are
            blocked too. It stays blocked in every app and browser while the web filter is on.
          </p>
        ),
      },
      {
        id: "block-apps",
        question: "How do I block an app?",
        answer: (
          <p>
            Pick it in the App Blocking tab. It stays installed, but a block screen covers it whenever it&rsquo;s opened. It
            stays blocked if it&rsquo;s updated or reinstalled.
          </p>
        ),
      },
      {
        id: "block-media",
        question: "Can I use Reddit or X without the pictures and videos?",
        answer: (
          <p>
            Yes. With the web filter on, turn on <strong>Block media</strong> under Pictures and videos. Posts and replies
            still work. Profile pictures are hidden too, and media hosted on other sites isn&rsquo;t blocked.
          </p>
        ),
      },
      {
        id: "safesearch",
        question: "Can it force SafeSearch?",
        answer: (
          <p>
            Yes, on Google, Bing, YouTube, DuckDuckGo, Brave Search and Yandex. Yahoo Search is blocked instead, because it
            can&rsquo;t be forced. YouTube uses Restricted Mode, which also hides comments and some ordinary videos.
          </p>
        ),
      },
      {
        id: "other-vpn",
        question: "Can I use another VPN at the same time?",
        answer: (
          <p>
            Not with the web filter. Android allows one VPN at a time and the filter uses it, so turning on another VPN stops
            the filter. Tab blocking and app blocking aren&rsquo;t affected.
          </p>
        ),
      },
    ],
  },
  {
    id: "staying-on",
    title: "Keeping protection on",
    items: [
      {
        id: "tampering",
        question: "How do I stop someone turning it off?",
        answer: (
          <>
            <ul>
              <li>Set an app password, so nobody else can change your protection.</li>
              <li>Turn on Always-on VPN if you use the web filter.</li>
              <li>Leave Protection alerts on, so you&rsquo;re told if something stops working.</li>
            </ul>
            <p>
              Android still lets anyone using the phone uninstall the app or remove its access in settings. To prevent that,
              use <Link href="/strict-mode">Strict protection</Link>.
            </p>
          </>
        ),
      },
      {
        id: "delay",
        question: "What is the 3-day delay?",
        answer: (
          <>
            <p>
              It gives you time to change your mind before you weaken your protection. Turn it on in Settings › Changing
              settings.
            </p>
            <p>
              To make a change, you create a token and save it. It starts working 3 days later, then works for 24 hours on that
              phone only. The app password can&rsquo;t be used instead. Adding protection never needs a token.
            </p>
            <p>
              The delay covers changes made in the app. It can&rsquo;t stop someone uninstalling it or removing its access in
              Android&rsquo;s settings.
            </p>
          </>
        ),
      },
      {
        id: "schedule",
        question: "Can I block incognito tabs only at certain times?",
        answer: <p>Yes. Set daily hours under Tab Blocking, for example 9 pm to 7 am. Activity can follow the same hours.</p>,
      },
      {
        id: "forgot-password",
        question: "I forgot my app password. What now?",
        answer: (
          <p>
            Have your Google Play order number ready and <a href={RECOVER_URL}>request a temporary password</a>. If that
            doesn&rsquo;t work, email {email}.
          </p>
        ),
      },
      {
        id: "hidden-icon",
        question: "I hid the app icon. How do I open the app?",
        answer: (
          <p>
            Dial <code>{DIAL_CODE}</code> in the Phone app, or visit the <Link href="/launch">launch page</Link> on that phone.
            The dial code may not work on every Samsung phone.
          </p>
        ),
      },
    ],
  },
];

const byId = new Map(FAQ.flatMap((g) => g.items).map((i) => [i.id, i]));

export function pickFaq(...ids: string[]): FaqItem[] {
  return ids.map((id) => {
    const item = byId.get(id);
    if (!item) throw new Error(`Unknown FAQ: ${id}`);
    return item;
  });
}
