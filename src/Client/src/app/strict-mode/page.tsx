import type { Metadata } from "next";
import { ButtonLink, Container, MoreLink, PageHeader } from "@/components/ui";
import { STRICT_EMAIL_URL } from "@/content/site";

// The Google Play version of the app links here ("Get Strict protection"), so this path must not change.
export const metadata: Metadata = {
  title: "Strict protection",
  description: "Lock the adult filter, remove incognito from Chrome and stop Keep It Blocked being uninstalled.",
  alternates: { canonical: "/strict-mode" },
};

const COMPARISON = [
  ["Adult filter", "Can be turned off in Android’s settings", "Locked on, and other VPNs can’t be set up"],
  ["Your blocked sites", "Blocked in every app and browser", "Blocked in Chrome"],
  ["Incognito in Chrome", "Tabs are closed when they open", "Removed from Chrome’s menu"],
  ["Incognito in other supported browsers", "Tabs are closed when they open", "Tabs are closed when they open"],
  ["Blocked apps", "Covered by a block screen", "Can’t be opened at all"],
  ["SafeSearch", "On by default, on six search sites", "Always on for Google in Chrome"],
  ["YouTube Restricted Mode", "Optional, in every app and browser", "Always on in Chrome"],
  ["Hide pictures and videos on Reddit and X", "Yes", "No"],
  ["Uninstalling", "Optional protection that makes it much harder", "Blocked"],
  ["Needs", "Android 6.0 or later", "Android 10 or later, and a computer for setup"],
];

export default function StrictMode() {
  return (
    <>
      <PageHeader title="Strict. Set once, locked in.">
        The strongest protection level. Android itself enforces it, so it can&rsquo;t be switched off in settings.
      </PageHeader>

      <Container>
        <section>
          <h2 className="headline-lg">Basic or Strict</h2>
          <div className="mt-8 overflow-hidden rounded-tile bg-tile">
            <table className="w-full text-left text-sm sm:text-[1.0625rem]">
              <thead>
                <tr className="border-b border-line text-lg">
                  <td className="px-3 py-4 sm:p-5 pl-5 sm:pl-8" />
                  <th scope="col" className="px-3 py-4 sm:p-5 font-semibold">Basic</th>
                  <th scope="col" className="px-3 py-4 sm:p-5 font-semibold text-lilac">Strict</th>
                </tr>
              </thead>
              <tbody>
                {COMPARISON.map(([name, basic, strict]) => (
                  <tr key={name} className="border-b border-line align-top last:border-0">
                    <th scope="row" className="w-1/3 px-3 py-4 sm:p-5 font-medium pl-5 sm:pl-8">{name}</th>
                    <td className="px-3 py-4 sm:p-5 text-mist">{basic}</td>
                    <td className="px-3 py-4 sm:p-5">{strict}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <section className="grid gap-10 py-24 md:grid-cols-[2fr_3fr] md:gap-16 sm:py-32">
          <div>
            <h2 className="headline-lg">Get Strict</h2>
            <p className="mt-4 text-mist">
              Google Play doesn&rsquo;t allow apps with this level of control, so Strict comes as a separate version. Email us
              and we&rsquo;ll help you get it.
            </p>
            <p className="mt-4 text-mist">Settings aren&rsquo;t shared between the two versions, so you&rsquo;ll set up your blocks again.</p>
            <div className="mt-6"><ButtonLink href={STRICT_EMAIL_URL}>Email us for Strict</ButtonLink></div>
          </div>
          <div>
            <h3 className="headline-md">Setting it up</h3>
            <p className="mt-3 text-mist">About 5 minutes. You&rsquo;ll need a computer with adb installed and a USB cable.</p>
            <div className="prose-ia mt-6">
              <ol>
                <li>Back up the phone.</li>
                <li>Install the Strict version of Keep It Blocked and set an app password.</li>
                <li>Turn on Developer options and USB debugging, then connect the phone to the computer.</li>
                <li>
                  Remove every account in Settings › Accounts, such as Google and Samsung. On Samsung, also remove Secure Folder
                  and Dual Messenger.
                </li>
                <li>
                  On the computer, run:
                  <code className="mt-3 block rounded-xl bg-tile-2 p-4">
                    adb shell dpm set-device-owner com.smajenterprise.incognitoaway.direct/com.smajenterprise.incognitoaway.feature.protection.receiver.AdminReceiver
                  </code>
                </li>
                <li>In the app, open Protection level, choose Strict and tap <strong>Apply Strict protection</strong>.</li>
                <li>Add your accounts back, then close and reopen Chrome.</li>
              </ol>
            </div>
          </div>
        </section>

        <section className="mb-24 rounded-tile border border-line p-7 sm:p-12">
          <h2 className="headline-md">Before you commit</h2>
          <p className="mt-4 text-mist">
            You can remove Strict at any time under Protection level, with your app password or an unlock code. After that, the
            app uninstalls normally. If you lose the password and can&rsquo;t recover it, the only other way out is a factory
            reset, so keep it somewhere safe.
          </p>
          <MoreLink href="/help#password">Password help</MoreLink>
        </section>
      </Container>
    </>
  );
}
