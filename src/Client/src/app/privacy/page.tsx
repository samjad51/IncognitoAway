import type { Metadata } from "next";
import { Container, PageHeader } from "@/components/ui";
import { SITE } from "@/content/site";

export const metadata: Metadata = {
  title: "Privacy policy",
  description: "What Keep It Blocked stores on your phone, and what the optional web filter sends to a filter service.",
  alternates: { canonical: "/privacy" },
};

export default function Privacy() {
  return (
    <>
      <PageHeader title="Privacy policy">Last updated January 2027</PageHeader>
      <Container className="prose-ia max-w-[46rem]! pb-28 text-mist">
        <p>
          This policy covers the Keep It Blocked app for Android and this website. Both are run by {SITE.company}, which is bound
          by the Privacy Act 1988 (Cth).
        </p>
        <p>
          <strong>
            The app has no accounts, ads or analytics. It only sends us information if you turn on email alerts for an accountability partner, or choose to view activity on the web.
          </strong>
        </p>
        <p>
          When you enter an accountability partner&rsquo;s unlock code, the app downloads our public key to check it. The code
          isn&rsquo;t sent.
        </p>

        <h2>What stays on your phone</h2>
        <ul>
          <li>Your settings, app password, blocked sites and blocked apps.</li>
          <li>
            If Activity is on: videos and music played, files downloaded and incognito tabs opened in supported browsers. You can
            delete this record or turn it off. It stays on your phone unless you turn on View on the web.
          </li>
        </ul>

        <h2>Viewing activity on the web</h2>
        <p>
          This is off until you turn it on under Activity. While it&rsquo;s on, new activity is encrypted on the phone with a key
          made from your app password, then sent to us. That covers videos and music played, files downloaded and incognito
          tabs opened. It&rsquo;s decrypted in the browser where the password is entered. The password itself isn&rsquo;t sent to us.
        </p>
        <p>
          The app also sends us your accountability partner&rsquo;s email address, and we email them a link to your activity. Anyone with
          both the link and your app password can see it. Anyone with only the link can download the encrypted copy and try to guess the password. The link lasts a year, unless you turn this off or change your partner first.
          You can send the email again from the app. Only add someone who has agreed to be your partner.
        </p>
        <p>
          We store your partner&rsquo;s email address and the encrypted activity. We can
          see how much activity there is and when it was sent. The protection depends on your password, so choose one that&rsquo;s hard
          to guess.
        </p>
        <p>
          The phone also checks in about every 6 hours, with an ID that identifies your copy of the app. The ID is part of the link to
          your activity, and is combined with your password to make the key. To limit how many emails are sent, we keep a scrambled form of your partner&rsquo;s address for about a day. We delete each entry 30 days after it&rsquo;s sent, or when you delete it in the app. If you change your app password, activity that was already sent can still be opened with the old one until it&rsquo;s deleted. We delete everything
          when you turn this off, or remove your app password or partner, or after the app hasn&rsquo;t checked in for 30 days. Deleting needs the
          phone to have a connection. After you turn it off, we keep only the ID, for up to 30 days after the app last checked in, unless you also use partner alerts.
          Emails already sent stay in your partner&rsquo;s inbox.
        </p>

        <h2>What the web filter sends</h2>
        <p>
          The web filter is off until you turn it on. While it&rsquo;s on, the addresses of the websites and services your phone
          uses are sent to the filter service you choose, so it can block adult sites. The same applies to the locked filter in
          Strict protection.
        </p>
        <p>
          The filter service doesn&rsquo;t see the pages you view or anything you type into them. It&rsquo;s run by another company,
          under its own privacy policy: CleanBrowsing by default, or AdGuard, Control D, Cloudflare or a server you enter.
        </p>

        <h2>Accountability partner alerts</h2>
        <p>If you turn on email alerts for your accountability partner in the app, it sends us:</p>
        <ul>
          <li>your partner&rsquo;s email address, and the name you enter for the person who uses the phone</li>
          <li>an ID that identifies your copy of the app, and your time zone</li>
          <li>
            when protection stops working or is turned off, when the way to turn it off changes, and when an unlock code is
            created. This says which setting was changed, such as SafeSearch, the filter type you chose, or pictures and
            videos on Reddit or X. It never names the sites or apps you&rsquo;ve chosen to block, or the address of a custom filter.
          </li>
          <li>a regular check-in, about every 6 hours, so we can tell if the app has been uninstalled or stopped.</li>
        </ul>
        <p>
          We use this to email your partner. We first ask them to accept, and don&rsquo;t send alerts unless they do. They can stop
          at any time using the link in our emails. Only add someone who has agreed to be your partner.
        </p>
        <p>
          We keep a record of these events for 90 days, even if your partner hasn&rsquo;t accepted or has stopped the emails. We
          also record when we told them about each one, and when we told them that the app stopped checking in. We delete this, and the details above, when you remove
          your partner or after the app hasn&rsquo;t checked in for 30 days. If you remove your partner or turn off their email alerts in the app, we keep only the ID, for up
          to 30 days after the app last checked in. If you change partner, we delete the record and start
          again. Emails already sent stay in your partner&rsquo;s inbox. We also keep your IP address in server logs for up to a month, to run the
          service and prevent misuse.
        </p>

        <h2>Permissions</h2>
        <ul>
          <li><strong>Notification access</strong> finds incognito tabs. Only notifications from supported browsers are checked.</li>
          <li><strong>VPN</strong> runs the web filter on your phone. Your browsing isn&rsquo;t routed through our servers.</li>
          <li><strong>Accessibility access</strong> shows which app was opened, and the title of the screen, so blocked apps can be covered. For uninstall protection, the settings screens that would turn it off are covered too. While the web filter is on, it also sees what&rsquo;s tapped in a browser&rsquo;s settings, so the DNS setting that skips the filter can be covered. You can turn this off. It can&rsquo;t see what you type, and none of this is stored or sent.</li>
          <li><strong>Device admin</strong> stops the app being uninstalled, if you allow it for uninstall protection. It can&rsquo;t lock or erase your phone.</li>
        </ul>

        <h2>If you set it up on someone else&rsquo;s phone</h2>
        <p>Tell them it&rsquo;s there and what it records. You&rsquo;re responsible for having the right to install it.</p>

        <h2>Contacting us and password recovery</h2>
        <p>
          If you email us, we use your message and address to reply. If you ask for a password reset code, we use
          the phone ID you send to make a code that only works on that phone. It&rsquo;s a random ID that the app makes, and it
          changes when the password does. If you send a Google Play order number, we check it against our sales records.
        </p>

        <h2>Requesting an unlock code</h2>
        <p>
          If you request an unlock code on this website, we use the email address you enter to send the code to your accountability
          partner. The address is also included in the code. To limit how many codes are sent, we keep a scrambled form of the
          address for about a day. Only enter the address of someone who has agreed to be your partner.
        </p>

        <h2>This website</h2>
        <p>This website doesn&rsquo;t use analytics or advertising cookies. Our hosting provider may keep standard server logs.</p>

        <h2>Your rights and changes</h2>
        <p>
          You can ask to see or correct personal information we hold about you. If this policy changes, we&rsquo;ll update this
          page. For either, or any question, email <a href={`mailto:${SITE.email}`}>{SITE.email}</a>.
        </p>
      </Container>
    </>
  );
}
