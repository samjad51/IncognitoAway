import type { Metadata } from "next";
import { Suspense } from "react";
import { Container, PageHeader, Tile } from "@/components/ui";
import { getInvitation, type PartnerInvitation, type PartnerStatus } from "@/lib/api";
import { respondToAlerts } from "./actions";

export const metadata: Metadata = {
  title: "Phone protection alerts",
  robots: { index: false },
  referrer: "no-referrer", // the address contains the partner's secret link
};

/** Opening this page never changes anything, because email scanners open links. Only the buttons do. */
export default function PartnerAlertsPage({ searchParams }: PageProps<"/partner-alerts">) {
  return (
    <>
      <PageHeader title="Phone protection alerts" />
      <Container className="max-w-[46rem]! pb-28">
        <Tile>
          <Suspense fallback={<p className="text-mist">Loading…</p>}>
            <Response searchParams={searchParams} />
          </Suspense>
        </Tile>
      </Container>
    </>
  );
}

async function Response({ searchParams }: Pick<PageProps<"/partner-alerts">, "searchParams">) {
  const { token } = await searchParams;
  let invitation: PartnerInvitation | undefined;
  try {
    invitation = typeof token === "string" ? await getInvitation(token) : undefined;
  } catch (error) {
    console.error("[partner-alerts] Couldn't look up a link:", error);
    return <p className="text-mist">We can&rsquo;t load this right now. Please try your link again later.</p>;
  }
  if (!invitation || typeof token !== "string") {
    return (
      <p className="text-mist">
        This link doesn&rsquo;t work any more. Your address may have been removed in the app, or there may be a newer email with a new link.
      </p>
    );
  }
  return (
    <form action={respondToAlerts}>
      <input type="hidden" name="token" value={token} />
      <Message name={invitation.name} status={invitation.status} />
      <div className="mt-6 flex flex-wrap gap-3">
        {invitation.status !== "confirmed" && <Answer value="confirmed">{invitation.status === "pending" ? "Accept" : "Start alerts again"}</Answer>}
        {invitation.status !== "stopped" && <Answer value="stopped" quiet>{invitation.status === "pending" ? "Decline" : "Stop alerts"}</Answer>}
      </div>
    </form>
  );
}

function Message({ name, status }: { name: string; status: PartnerStatus }) {
  if (status === "confirmed") {
    return <p>You&rsquo;re getting email alerts about {name}&rsquo;s phone.</p>;
  }
  if (status === "stopped") {
    return <p>You won&rsquo;t get email alerts about {name}&rsquo;s phone. The app will show them that alerts are off.</p>;
  }
  return (
    <>
      <p className="font-medium">Your address was added to get alerts about {name}&rsquo;s phone.</p>
      <p className="mt-3 text-mist">
        If you accept, we&rsquo;ll email you when protection on their phone stops working or is turned off, when an unlock code is
        created, and when the app hasn&rsquo;t checked in for 24 hours. These alerts don&rsquo;t include the sites they visit or the apps they use.
        You can stop at any time.
      </p>
    </>
  );
}

function Answer({ value, quiet = false, children }: { value: "confirmed" | "stopped"; quiet?: boolean; children: string }) {
  const style = quiet ? "bg-tile-2 text-snow hover:bg-line" : "bg-violet text-white hover:bg-violet-hover";
  return (
    <button type="submit" name="answer" value={value} className={`inline-flex min-h-11 items-center justify-center rounded-full px-6 py-2.5 font-medium transition-colors ${style}`}>
      {children}
    </button>
  );
}
