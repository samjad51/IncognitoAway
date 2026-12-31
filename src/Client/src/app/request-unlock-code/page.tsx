import type { Metadata } from "next";
import { Container, PageHeader, Tile } from "@/components/ui";
import { RequestForm } from "./RequestForm";

export const metadata: Metadata = {
  title: "Request an unlock code",
  description: "Send an Keep It Blocked unlock code to your accountability partner.",
  alternates: { canonical: "/request-unlock-code" },
};

export default function RequestUnlockCode() {
  return (
    <>
      <PageHeader title="Request an unlock code">
        We&rsquo;ll send it to your accountability partner. They decide whether to share it with you.
      </PageHeader>
      <Container className="max-w-[46rem]! pb-28">
        <Tile><RequestForm /></Tile>
        <div className="prose-ia mt-12 text-mist">
          <h2>How it works</h2>
          <ol>
            <li>Enter the email address saved under Accountability partner in the app&rsquo;s settings.</li>
            <li>Your partner gets the code. Ask them to share it with you.</li>
            <li>Paste it when the app asks for an unlock code. It works straight away, for 24 hours after you request it.</li>
          </ol>
          <p>
            Can&rsquo;t reach them? If you use the 3-day delay, you can still create a code in the app and wait 3 days. If you chose
            Accountability partner only, you need a code from your partner.
          </p>
        </div>
      </Container>
    </>
  );
}
