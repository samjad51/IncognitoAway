import type { Metadata } from "next";
import { Suspense } from "react";
import { Container, PageHeader, Tile } from "@/components/ui";
import { ACTIVITY_EMAIL_SUBJECT } from "@/content/site";
import { getActivityHistory, type ActivityHistory } from "@/lib/api";
import { ActivityViewer } from "./ActivityViewer";

export const metadata: Metadata = {
  title: "Phone activity",
  robots: { index: false },
  referrer: "no-referrer", // the address contains a secret link
};

export default function ActivityPage({ searchParams }: PageProps<"/activity">) {
  return (
    <>
      <PageHeader title="Phone activity" />
      <Container className="max-w-[46rem]! pb-28">
        <Suspense fallback={<Tile><p className="text-mist">Loading…</p></Tile>}>
          <Activity searchParams={searchParams} />
        </Suspense>
      </Container>
    </>
  );
}

async function Activity({ searchParams }: Pick<PageProps<"/activity">, "searchParams">) {
  const { token } = await searchParams;
  if (typeof token !== "string") return <FindLink title="Open the link we emailed you" />;
  let history: ActivityHistory | undefined;
  try {
    history = await getActivityHistory(token);
  } catch (error) {
    console.error("[activity] Couldn't look up a link:", error);
    return <Tile><p className="text-mist">We can&rsquo;t load this right now. Please try your link again later.</p></Tile>;
  }
  if (!history) return <FindLink title="This link doesn’t work any more" />;
  return <ActivityViewer token={token} history={history} />;
}

function FindLink({ title }: { title: string }) {
  return (
    <Tile>
      <h2 className="font-semibold">{title}</h2>
      <p className="mt-3 text-mist">
        Search your email, including spam, for <strong className="text-snow">&ldquo;{ACTIVITY_EMAIL_SUBJECT}&rdquo;</strong> and open the newest one.
      </p>
      <p className="mt-3 text-mist">
        Links last a year. They stop working sooner if web viewing is turned off or your address is changed in the app. To get a
        new email, open Activity in the app on the phone, tap View on the web, then Send again.
      </p>
    </Tile>
  );
}
