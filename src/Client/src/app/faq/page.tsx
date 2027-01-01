import type { Metadata } from "next";
import { FaqList } from "@/components/Faq";
import { ButtonLink, Container, PageHeader } from "@/components/ui";
import { FAQ } from "@/content/faq";

export const metadata: Metadata = {
  title: "FAQ",
  description: "What the web filter blocks, supported browsers, blocking sites and apps, privacy, and keeping protection on.",
  alternates: { canonical: "/faq" },
};

export default function FaqPage() {
  return (
    <>
      <PageHeader title="Good questions." />
      <Container className="pb-12">
        <nav aria-label="FAQ topics" className="mb-16 flex flex-wrap justify-center gap-3">
          {FAQ.map(({ id, title }) => (
            <a key={id} href={`#${id}`} className="inline-flex min-h-11 items-center rounded-full bg-tile-2 px-5 hover:bg-line">{title}</a>
          ))}
        </nav>
        {FAQ.map(({ id, title, items }) => (
          <section key={id} id={id} className="mb-20 grid gap-6 md:grid-cols-[1fr_2fr] md:gap-12">
            <h2 className="headline-md md:pt-4">{title}</h2>
            <FaqList items={items} />
          </section>
        ))}
        <div className="rounded-tile bg-tile px-7 py-14 text-center">
          <h2 className="headline-md">Something not working?</h2>
          <p className="mt-3 mb-6 text-mist">The help page has step-by-step fixes.</p>
          <ButtonLink href="/help">Go to Help</ButtonLink>
        </div>
      </Container>
    </>
  );
}
