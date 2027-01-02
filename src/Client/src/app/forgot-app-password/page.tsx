import type { Metadata } from "next";
import { Suspense } from "react";
import { ButtonLink, Container, PageHeader, Tile } from "@/components/ui";
import { SITE } from "@/content/site";

export const metadata: Metadata = {
  title: "Forgot your app password?",
  description: "Get a code that lets you choose a new Keep It Blocked app password.",
  alternates: { canonical: "/forgot-app-password" },
};

/** The form that the Android app shows (PasswordResets.kt). */
const PHONE_ID = /^[A-Z0-9]{4}-[A-Z0-9]{4}$/;

export default function ForgotAppPasswordPage({ searchParams }: PageProps<"/forgot-app-password">) {
  return (
    <>
      <PageHeader title="Forgot your app password?">
        Email us and we&rsquo;ll send you a code that lets you choose a new one.
      </PageHeader>
      <Container className="max-w-[46rem]! pb-28">
        <Tile>
          <Suspense fallback={<p className="text-mist">Loading…</p>}>
            <Request searchParams={searchParams} />
          </Suspense>
        </Tile>
        <div className="prose-ia mt-12 text-mist">
          <h2>How it works</h2>
          <ol>
            <li>Email us the phone&rsquo;s ID. If you bought the app on Google Play, add your order number, which looks like <code>GPA.1234-5678-9012-34567</code>.</li>
            <li>We&rsquo;ll check your request and reply with a reset code. A person does this, so it can take a little while.</li>
            <li>In the app, tap Forgot password?, paste the code and choose a new password.</li>
          </ol>
          <p>
            The code works once, on that phone only, for 3 days. If you use the 3-day delay or an accountability partner,
            you&rsquo;ll still need an unlock code to turn anything off.
          </p>
        </div>
      </Container>
    </>
  );
}

async function Request({ searchParams }: Pick<PageProps<"/forgot-app-password">, "searchParams">) {
  const { phone } = await searchParams;
  const phoneId = typeof phone === "string" && PHONE_ID.test(phone) ? phone : undefined;
  return (
    <>
      {phoneId ? (
        <p>Your phone&rsquo;s ID is <strong className="font-semibold">{phoneId}</strong>.</p>
      ) : (
        <p>You&rsquo;ll need your phone&rsquo;s ID. In the app, tap Forgot password? to see it.</p>
      )}
      <div className="mt-6"><ButtonLink href={emailLink(phoneId)}>Email us</ButtonLink></div>
      <p className="mt-6 text-mist">Or write to <strong className="font-semibold break-words text-snow">{SITE.email}</strong> and include the ID.</p>
    </>
  );
}

function emailLink(phoneId = "") {
  const body = `Please send me a password reset code.\n\nPhone ID: ${phoneId}\nGoogle Play order number (if you have one): `;
  return `mailto:${SITE.email}?subject=${encodeURIComponent("Keep It Blocked: Password reset")}&body=${encodeURIComponent(body)}`;
}
