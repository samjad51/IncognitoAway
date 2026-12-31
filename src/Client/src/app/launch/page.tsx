import type { Metadata } from "next";
import { ButtonLink, Container, MoreLink } from "@/components/ui";
import { DIAL_CODE, LAUNCH_INTENT } from "@/content/site";

export const metadata: Metadata = {
  title: "Open the app",
  description: "Hidden the app icon? Open Keep It Blocked from this page on your Android phone.",
  alternates: { canonical: "/launch" },
};

export default function Launch() {
  return (
    <Container className="py-20 text-center sm:py-32">
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img src="/shield.png" alt="" width={100} height={120} className="mx-auto mb-8 h-30 w-auto" />
      <h1 className="headline-lg">Open Keep It Blocked</h1>
      <p className="lede mx-auto mt-4 max-w-lg">
        Use this on the Android phone where the app is installed, even if its icon is hidden.
      </p>
      <div className="mt-8"><ButtonLink href={LAUNCH_INTENT}>Open the app</ButtonLink></div>
      <p className="mx-auto mt-12 max-w-md text-mist">
        Nothing happened? Try this page in Chrome, or dial <span className="whitespace-nowrap text-snow">{DIAL_CODE}</span> in the
        Phone app. If the app isn&rsquo;t installed, the button opens Google Play.
      </p>
      <MoreLink href="/help#hidden">More help</MoreLink>
    </Container>
  );
}
