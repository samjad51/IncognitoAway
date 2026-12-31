import type { Metadata } from "next";
import { Container, PageHeader } from "@/components/ui";

export const metadata: Metadata = {
  title: "Release history",
  description: "What’s changed in each version of Keep It Blocked.",
  alternates: { canonical: "/releases" },
};

const RELEASES: { version: string; date?: string; changes: string[] }[] = [
  {
    version: "1.09",
    changes: [
      "New web filter for adult sites and sites you choose, with SafeSearch and media blocking",
      "New app blocking",
      "New 3-day delay for changing your settings",
      "New Strict protection, in a separate version outside Google Play",
      "Redesigned from the ground up, with light and dark themes",
    ],
  },
  {
    version: "1.07",
    date: "January 2018",
    changes: ["Tab blocking in every language Chrome supports, including Chinese and Arabic", "Improved support for Brave"],
  },
  {
    version: "1.05",
    date: "November 2017",
    changes: [
      "Support for Microsoft Edge, Brave, Ecosia, Start Internet Browser, Iron Browser and Yu Browser",
      "Fixed a problem opening parts of Settings on Android 4.4",
    ],
  },
  { version: "1.04", date: "September 2017", changes: ["Guidance for phones whose battery saver turns off accessibility access"] },
  {
    version: "1.03",
    date: "September 2017",
    changes: ["Activity logging for videos, music and downloads", "Open the app from the web when its icon is hidden", "45% smaller"],
  },
  { version: "1.02", date: "July 2017", changes: ["Tab blocking on phones that aren’t set to English"] },
  { version: "1.01", date: "June 2017", changes: ["Fixed scheduled blocking not starting when it should"] },
  { version: "1.0", changes: ["First release"] },
];

export default function Releases() {
  return (
    <>
      <PageHeader title="Release history" />
      <Container className="max-w-[52rem]! pb-24">
        {RELEASES.map(({ version, date, changes }) => (
          <section key={version} className="grid gap-4 border-t border-line py-9 sm:grid-cols-[1fr_2.5fr]">
            <div>
              <h2 className="text-2xl font-semibold">{version}</h2>
              {date && <p className="text-mist">{date}</p>}
            </div>
            <div className="prose-ia"><ul>{changes.map((c) => <li key={c}>{c}</li>)}</ul></div>
          </section>
        ))}
      </Container>
    </>
  );
}
