import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import type { ReactNode } from "react";
import { ButtonLink, Container, PageHeader } from "@/components/ui";
import { ACTIVITY_EMAIL_SUBJECT, DIAL_CODE, RECOVER_URL, SITE } from "@/content/site";

export const metadata: Metadata = {
  title: "Help",
  description: "Keep the web filter on, fix incognito blocking, recover your password and open the app when its icon is hidden.",
  alternates: { canonical: "/help" },
};

const TOPICS: { id: string; title: string; body: ReactNode }[] = [
  {
    id: "filter",
    title: "The web filter stops after a restart",
    body: (
      <>
        <p>Android only starts the filter by itself if it&rsquo;s set as the Always-on VPN.</p>
        <ol>
          <li>Open Settings › Network › VPN. On Samsung, it&rsquo;s Settings › Connections › More connection settings › VPN.</li>
          <li>Tap the settings icon next to Keep It Blocked.</li>
          <li>Turn on <strong>Always-on VPN</strong>.</li>
        </ol>
        <p>
          Leave <strong>Block connections without VPN</strong> off. The filter only handles website lookups, so turning that on
          stops everything from loading.
        </p>
      </>
    ),
  },
  {
    id: "tabs",
    title: "Incognito tabs aren’t being closed",
    body: (
      <>
        <p>
          The browser&rsquo;s notifications are probably turned off. Keep It Blocked finds incognito tabs through the
          browser&rsquo;s notification, so without it there&rsquo;s nothing to detect.
        </p>
        <p>Open an incognito tab and swipe down. You should see a notification like this:</p>
        <Image
          src="/chrome-incognito-notification.png"
          alt="Chrome notification that reads: Close all incognito tabs"
          width={1064}
          height={210}
          sizes="(min-width: 768px) 28rem, 90vw"
          className="w-full max-w-md"
        />
        <p>If you don&rsquo;t:</p>
        <ol>
          <li>Open your phone&rsquo;s Settings, then Apps.</li>
          <li>Choose Chrome, or the browser you use.</li>
          <li>Tap Notifications and allow them.</li>
        </ol>
        <p>
          Still not working, and your phone isn&rsquo;t in English? Try switching its language to English. Also check that your
          browser is <Link href="/features#browsers">supported</Link>.
        </p>
      </>
    ),
  },
  {
    id: "access",
    title: "App blocking keeps switching off",
    body: (
      <>
        <p>
          Some phones turn off accessibility access to save battery. Samsung, Huawei, Oppo and Xiaomi phones are the most likely
          to do this.
        </p>
        <ol>
          <li>Open Keep It Blocked. If Home suggests turning off battery optimisation, tap Show me how and follow the steps.</li>
          <li>
            If it doesn&rsquo;t, open Settings › Apps › Keep It Blocked › Battery and check that it&rsquo;s set to Unrestricted. The
            name of this setting varies by phone.
          </li>
          <li>Open Keep It Blocked and tap Turn back on.</li>
        </ol>
      </>
    ),
  },
  {
    id: "password",
    title: "I forgot my app password",
    body: (
      <>
        <p>
          You can get a temporary password with your Google Play order number, which looks like{" "}
          <code>GPA.1234-5678-9012-34567</code>. Search your email for &ldquo;Google Play receipt Keep It Blocked&rdquo;, or look
          in your <a href="https://payments.google.com">Google payments history</a>.
        </p>
        <p><a href={RECOVER_URL}>Request a temporary password</a></p>
        <p>
          Once you&rsquo;re in, set a new password straight away. If your order number isn&rsquo;t recognised, email us. If you
          use the 3-day delay or an accountability partner, a temporary password opens the app, but you&rsquo;ll still need an unlock code to turn anything off.
        </p>
      </>
    ),
  },
  {
    id: "unlock-code",
    title: "My partner’s unlock code doesn’t work",
    body: (
      <>
        <ul>
          <li>Check that you copied the whole code. It&rsquo;s long, and has two full stops in it.</li>
          <li>Codes stop working 24 hours after you request them. <Link href="/request-unlock-code">Request a new one</Link>.</li>
          <li>The email address you enter on our website must be the one saved in the app&rsquo;s settings.</li>
          <li>Your phone needs to set its date and time automatically.</li>
        </ul>
        <p>If you use the 3-day delay, you can also create a code in the app and wait 3 days.</p>
      </>
    ),
  },
  {
    id: "partner-alerts",
    title: "My partner isn’t getting alerts",
    body: (
      <>
        <ul>
          <li>In the app&rsquo;s settings, check that Email them alerts is on under Accountability partner. It shows whether they&rsquo;ve accepted.</li>
          <li>Ask them to look for our email in their spam folder, open the link and choose Accept.</li>
          <li>Check that their address is correct, and that you&rsquo;ve entered your name.</li>
          <li>Your phone needs an internet connection to send alerts.</li>
        </ul>
        <p>
          If they were told your phone stopped checking in but the app is still installed, the phone was probably off, offline or
          saving battery.
        </p>
      </>
    ),
  },
  {
    id: "activity-link",
    title: "I can’t find my link to view activity",
    body: (
      <>
        <ul>
          <li>Search your email for <strong>&ldquo;{ACTIVITY_EMAIL_SUBJECT}&rdquo;</strong>. Check your spam folder too.</li>
          <li>It&rsquo;s sent to the address saved in the app, under Accountability partner or Parent or guardian in Lock.</li>
          <li>To send it again, open Activity in the app on the phone, tap View on the web, then Send again.</li>
        </ul>
        <p>
          The link lasts a year. It stops working sooner if web viewing is turned off or the address is changed in the app. You also
          need the phone&rsquo;s app password, not a temporary one.
        </p>
      </>
    ),
  },
  {
    id: "hidden",
    title: "I hid the app icon and can’t open the app",
    body: (
      <>
        <p>Do either of these on the phone:</p>
        <ul>
          <li>Open the Phone app and dial <code>{DIAL_CODE}</code>. This may not work on every Samsung phone.</li>
          <li>Visit the <Link href="/launch">launch page</Link> in Chrome.</li>
        </ul>
      </>
    ),
  },
];

export default function Help() {
  return (
    <>
      <PageHeader title="Let’s fix it." />
      <Container className="grid gap-12 pb-24 md:grid-cols-[1fr_2fr] md:gap-16">
        <nav aria-label="Help topics" className="self-start md:sticky md:top-24">
          <ul className="border-t border-line">
            {TOPICS.map(({ id, title }) => (
              <li key={id} className="border-b border-line">
                <a href={`#${id}`} className="block py-3.5 text-lilac hover:underline">{title}</a>
              </li>
            ))}
          </ul>
        </nav>
        <div className="space-y-20">
          {TOPICS.map(({ id, title, body }) => (
            <section key={id} id={id}>
              <h2 className="headline-md">{title}</h2>
              <div className="prose-ia mt-5 text-mist">{body}</div>
            </section>
          ))}
          <section className="rounded-tile bg-tile p-7 sm:p-10">
            <h2 className="headline-md">Still stuck?</h2>
            <p className="mt-3 mb-6 text-mist">
              Tell us your phone model, Android version and browser. We&rsquo;re at {SITE.email}.
            </p>
            <ButtonLink href={`mailto:${SITE.email}?subject=${encodeURIComponent("Keep It Blocked help")}`}>Email us</ButtonLink>
          </section>
        </div>
      </Container>
    </>
  );
}
