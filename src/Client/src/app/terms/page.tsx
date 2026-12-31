import type { Metadata } from "next";
import Link from "next/link";
import { Container, PageHeader } from "@/components/ui";
import { SITE } from "@/content/site";

export const metadata: Metadata = {
  title: "Terms of use",
  description: "The terms that apply when you use Keep It Blocked.",
  alternates: { canonical: "/terms" },
};

export default function Terms() {
  return (
    <>
      <PageHeader title="Terms of use" />
      <Container className="prose-ia max-w-[46rem]! pb-28 text-mist">
        <p>
          These terms apply to Keep It Blocked, developed by {SITE.company} (&ldquo;the developer&rdquo;). By using the app, you
          agree to them and to the <Link href="/privacy">privacy policy</Link>.
        </p>
        <h2>No guarantee</h2>
        <p>
          The developer has put their best efforts into making Keep It Blocked work correctly, but does not guarantee that
          incognito tabs, websites or apps will always be blocked. The developer is not liable for any damages, losses or harm that
          may occur through the use of this application, or from the information it may display.
        </p>
        <h2>Release</h2>
        <p>
          You release the owner of this application to the fullest extent permitted by law from any and all claims arising out of
          or related to the use of material or information made available through it.
        </p>
        <h2>Copyright</h2>
        <p>
          The app and its contents, unless stated otherwise, are subject to copyright, which is automatic in Australia, and are
          owned by the developer. Using the app does not grant you any intellectual property rights in it or its contents.
        </p>
        <h2>Changes</h2>
        <p>These terms and the privacy policy may change at any time.</p>
        <h2>Contact</h2>
        <p>Questions? Email <a href={`mailto:${SITE.email}`}>{SITE.email}</a>.</p>
      </Container>
    </>
  );
}
