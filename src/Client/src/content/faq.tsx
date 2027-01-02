import Link from "next/link";
import type { ReactNode } from "react";
import { ACTIVITY_EMAIL_SUBJECT, BROWSERS, DIAL_CODE } from "./site";

export type FaqItem = { id: string; question: string; answer: ReactNode };
export type FaqGroup = { id: string; title: string; items: FaqItem[] };

// Adapted from the help text in the Android app (res/values/strings.xml). Keep the two in step.
export const FAQ: FaqGroup[] = [
  {
    id: "basics",
    title: "The basics",
    items: [
      {
        id: "what-is-it",
        question: "What does Keep It Blocked do?",
        answer: (
          <p>
            Its web filter blocks adult sites, and any sites you choose, in every app and browser. It can also close incognito
            tabs as soon as they open, and block apps such as TikTok or Reddit. It&rsquo;s made for parents setting up a
            child&rsquo;s phone, and for anyone who wants to block content on their own.
          </p>
        ),
      },
      {
        id: "browsers",
        question: "Which browsers does it work with?",
        answer: (
          <>
            <p>The web filter blocks adult sites in every browser and app.</p>
            <p>Closing incognito tabs works in:</p>
            <ul>{BROWSERS.map((b) => <li key={b}>{b}</li>)}</ul>
            <p>
              Incognito tabs in other browsers, such as Firefox or Samsung Internet, aren&rsquo;t closed. Instead,
              those browsers are blocked, once the app has accessibility access. You can turn this off on the Web filter screen.
            </p>
          </>
        ),
      },
      {
        id: "more-browsers",
        question: "Will incognito blocking support more browsers?",
        answer: (
          <p>
            We&rsquo;d like to add more. The app can only close incognito tabs in browsers that show a notification it can
            recognise, and other browsers don&rsquo;t do that yet. Until then, those browsers are blocked unless you turn
            that off in the Block list, so only supported ones can be used.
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
    id: "blocking",
    title: "Blocking sites and apps",
    items: [
      {
        id: "web-filter",
        question: "What does the web filter block?",
        answer: (
          <>
            <p>
              The recommended filter blocks adult sites, and known scam and malware sites. Open Block list › Adult sites to choose one that
              also blocks ads, sites about drugs, or sites with some adult content, such as Reddit. You can add your own sites to
              any of them.
            </p>
            <p>
              It works in every app and browser, including incognito tabs, on Wi-Fi and mobile data. It&rsquo;s off until you turn
              it on. No filter catches everything, so if a site gets through, add it to your blocked sites.
            </p>
          </>
        ),
      },
      {
        id: "block-sites",
        question: "How do I block a specific website?",
        answer: (
          <p>
            Open Block list, tap Add a site or app and type its address, for example reddit.com. The whole site is
            blocked in every app and browser while the web filter is on.
          </p>
        ),
      },
      {
        id: "block-apps",
        question: "How do I block an app?",
        answer: (
          <p>
            Open Block list, tap Add a site or app and search for the app, or choose it from the apps on your phone. It stays installed, but a block screen covers it when it&rsquo;s opened. It stays
            blocked if it&rsquo;s updated or reinstalled.
          </p>
        ),
      },
      {
        id: "block-hours",
        question: "Can I block an app or website only at certain times?",
        answer: (
          <>
            <p>
              Yes. When you block it, choose <strong>Only at certain times</strong> and set when blocking starts and stops, for
              example TikTok from 9 am to 5 pm. The hours are the same every day. To change them later, tap it in your Block
              list. Adding hours is instant, but blocking for fewer hours needs approval, just like unblocking. If a website is already open
              when its hours start, it may keep working for a short while.
            </p>
            <p>
              The hours only apply while your phone sets its time and time zone automatically. If either is set by hand,
              everything on your list is blocked all day, so changing the clock can&apos;t get around the hours.
            </p>
          </>
        ),
      },
      {
        id: "block-media",
        question: "Can I use Reddit or X without the pictures and videos?",
        answer: (
          <p>
            Yes. Open Block list, tap Add a site or app, pick Reddit or X, and choose <strong>Only pictures and videos</strong>. The web filter needs
            to be on. Posts and replies still work. Profile pictures are hidden too, but pictures from other sites may still
            show.
          </p>
        ),
      },
      {
        id: "safesearch",
        question: "Can it keep SafeSearch on?",
        answer: (
          <p>
            Yes. It&rsquo;s on from the start with the web filter, and you can turn it off. It covers Google, Bing,
            DuckDuckGo, Brave Search, Startpage and Yandex. Yahoo Search, Kagi, xPrivo and Fynd are
            blocked instead, because they have no safe version we can use.
          </p>
        ),
      },
      {
        id: "youtube-restricted-mode",
        question: "Can it restrict YouTube?",
        answer: (
          <p>
            Yes. YouTube Restricted Mode has its own switch, separate from SafeSearch. Find it on the Web filter screen, or by picking YouTube in the Block list. It hides
            videos that may be mature, and some ordinary ones. It also turns off comments on all YouTube videos.
          </p>
        ),
      },
      {
        id: "browser-dns",
        question: "Can a browser’s own DNS setting get around the filter?",
        answer: (
          <p>
            The web filter blocks well-known DNS services, so most won&rsquo;t work.{" "}
            <strong>Block browser DNS settings</strong> also covers Chrome&rsquo;s secure DNS setting with a block screen. It&rsquo;s
            on from the start, and needs accessibility access. This makes it much harder, but a private DNS server that was already set up can still get through. Strict protection turns
            the setting off in Chrome. If pages won&rsquo;t load in a browser, turn off Block browser DNS settings for a moment, then turn
            off Use secure DNS in the browser&rsquo;s settings.
          </p>
        ),
      },
      {
        id: "other-vpn",
        question: "Can I use another VPN at the same time?",
        answer: (
          <p>
            Not with the web filter. The filter works as a VPN, and Android only allows one at a time, so turning on another VPN
            stops the filter. Tab blocking and app blocking aren&rsquo;t affected.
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
              When you open an incognito tab, your browser shows a notification. Keep It Blocked looks for that notification, so
              it knows a tab is open and can close it straight away.
            </p>
            <p>
              It only uses notifications from supported browsers. It ignores notifications from all your other apps, such as
              messages and email.
            </p>
          </>
        ),
      },
      {
        id: "accessibility-access",
        question: "Why does app blocking need accessibility access?",
        answer: (
          <>
            <p>
              It&rsquo;s how the app knows a blocked app has been opened, so it can cover it with a block screen. For
              uninstall protection, it also covers the settings screens that would turn it off. While the web
              filter is on, it also sees what you tap in a browser&rsquo;s settings, so it can cover the DNS setting that skips the
              filter. You can turn this off. Otherwise, it only sees
              which app is opened and the title of the screen. It can&rsquo;t see what you type, and it never stores or sends which apps you open.
            </p>
            <p>
              If Android says <strong>Restricted setting</strong> when you turn it on, open Settings › Apps › Keep It Blocked,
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
              Your app password and blocked sites and apps stay on your phone, and so does your activity history unless you turn on View on the web. If you turn on the web filter, the
              addresses of the websites and services your phone uses are checked by the filter service you choose, so it can
              block adult sites. The service doesn&rsquo;t see the pages you view or anything you type.
            </p>
            <p>
              If you turn on email alerts for your accountability partner, the app sends us their email, the name of the person who uses the phone, and when protection stops or is
              turned off, so we can email them. Alerts are off unless you turn them on in Lock. We&rsquo;re told which setting was changed, such
              as SafeSearch, the filter type, or pictures and videos on Reddit, but never names the sites or apps you&rsquo;ve chosen to block. We keep a record of this for 90 days. It never includes the sites you visit or the apps you use.
            </p>
            <p>
              If you turn on View on the web under Activity, new activity is encrypted with your app password and sent to us. We email
              a link to your accountability partner, who can see the activity in a browser if they have the app password. We store their email
              address, and can see how much activity there is and when it was sent. We delete each entry after 30 days, or when you delete it in the app. Changing your app password doesn&rsquo;t change what was already sent, which still opens with the old one.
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
            Android doesn&rsquo;t let apps read your browser history, so Keep It Blocked can&rsquo;t list every page. It can
            record videos and music played, files downloaded and incognito tabs opened in supported browsers. You can turn this
            off under Activity.
          </p>
        ),
      },
      {
        id: "activity-web",
        question: "Can I see activity from another device?",
        answer: (
          <>
            <p>
              Yes. In the app, open Activity, tap View on the web and turn it on. You can also turn it on in Lock, under your accountability partner. We&rsquo;ll email a link to the accountability partner
              saved in Lock (called Parent or guardian if the app is set up for someone else). They open it in any browser and enter the
              app password, which needs at least 12 characters.
            </p>
            <p>
              It shows activity recorded after you turned it on, for 30 days. The link lasts a year. If you change the app password,
              the link still works. New activity opens with the new password, and older activity still needs the old one. To delete
              the older activity from the web, turn View on the web off and on again.
            </p>
            <p>
              The app password opens the app too. Unless you use unlock codes, it can also turn off protection, so only share it with
              someone you trust.
            </p>
          </>
        ),
      },
      {
        id: "activity-link",
        question: "I can’t find the email with the link to view activity",
        answer: (
          <p>
            Search your email, including spam, for &ldquo;{ACTIVITY_EMAIL_SUBJECT}&rdquo;. If it isn&rsquo;t there, open Activity in
            the app on the phone, tap View on the web, then Send again. Earlier links keep working for a year, unless web viewing is turned off or
            the partner is changed.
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
              <li>Open Lock and choose Password, so nobody else can change your protection.</li>
              <li>Tap Fix it under Uninstall protection in Lock, so the app can&rsquo;t be uninstalled. It&rsquo;s on by default, but needs device admin and accessibility access.</li>
              <li>Turn on Always-on VPN if you use the web filter.</li>
              <li>Leave Alerts on this phone on in Settings, so you&rsquo;re told if something stops working.</li>
            </ul>
            <p>
              These make it much harder to turn off, but not impossible. For the strongest option, use <Link href="/strict-mode">Strict protection</Link>.
            </p>
          </>
        ),
      },
      {
        id: "partner-alerts",
        question: "What is an accountability partner told?",
        answer: (
          <>
            <p>
              Nothing, unless you turn on email alerts or View on the web. Adding someone in Lock under Accountability partner (called Parent or
              guardian if the app is set up for someone else) only lets them give you unlock codes.
            </p>
            <p>To tell them about problems too, turn on Email them alerts. If they accept, we email them when:</p>
            <ul>
              <li>protection stops working, or is turned off or reduced</li>
              <li>an unlock code is created on your phone, or the way to turn off protection changes</li>
              <li>they&rsquo;re removed or replaced as your partner</li>
              <li>the app hasn&rsquo;t checked in for 24 hours, which can mean it was uninstalled.</li>
            </ul>
            <p>
              A phone that&rsquo;s switched off or offline for a day can&rsquo;t check in either, so that last email doesn&rsquo;t
              always mean something is wrong.
            </p>
            <p>
              The email says which setting was changed, such as SafeSearch, the filter type, or pictures and videos on Reddit. If you
              unblock a site or app from your own list, it doesn&rsquo;t say which one.
            </p>
            <p>Alerts don&rsquo;t say which sites you visit or which apps you use. They can stop the alerts at any time, and you can turn them off in Lock.</p>
            <p>If you turn on View on the web under Activity, we also email them a link to your activity. They need your app password to see it.</p>
          </>
        ),
      },
      {
        id: "delay",
        question: "What is the 3-day delay?",
        answer: (
          <>
            <p>
              It gives you time to change your mind before you turn something off or unblock it. To turn it on, open
              Lock and choose 3-day delay.
            </p>
            <p>
              After that, when you want to turn something off, you create an unlock code and save it. It starts working 3 days
              later, then works for 24 hours on that phone only. Your app password won&rsquo;t skip the wait. You never need a
              code to turn protection on or block something new.
            </p>
            <p>
              You can also add an accountability partner in Lock. When you{" "}
              <Link href="/request-unlock-code">request an unlock code</Link>, we send it to them, and they decide whether to
              share it with you. It works straight away, for 24 hours.
            </p>
            <p>
              For the strictest option, choose Accountability partner only in Lock. Then 3-day codes don&rsquo;t
              work either.
            </p>
            <p>
              The delay covers changes made in the app. To stop the app being uninstalled, turn on Uninstall
              protection in Lock too. If its access is removed in Android&rsquo;s settings, your accountability partner is told if you&rsquo;ve turned on email alerts for them.
            </p>
          </>
        ),
      },
      {
        id: "schedule",
        question: "Can I block incognito tabs only at certain times?",
        answer: <p>Yes. Open Block list › Incognito tabs and set Scheduled hours, for example 9 pm to 7 am. Activity can follow the same hours. If your phone&apos;s time or time zone is set by hand, incognito tabs are blocked all day, so changing the clock can&apos;t get around the hours.</p>,
      },
      {
        id: "forgot-password",
        question: "I forgot my app password. What now?",
        answer: (
          <p>
            In the app, tap Forgot password?, then Get a reset code. We&rsquo;ll email you a code that lets you choose a new password.{" "}
            <Link href="/forgot-app-password">How it works</Link>.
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
