import Link from "next/link";
import type { ReactNode } from "react";
import { PLAY_URL } from "@/content/site";

export function Container({ children, className = "" }: { children: ReactNode; className?: string }) {
  return <div className={`mx-auto w-full max-w-[68rem] px-5 sm:px-8 ${className}`}>{children}</div>;
}

export function ButtonLink({
  href,
  children,
  variant = "primary",
}: {
  href: string;
  children: ReactNode;
  variant?: "primary" | "quiet";
}) {
  const style =
    variant === "primary"
      ? "bg-violet text-white hover:bg-violet-hover"
      : "bg-tile-2 text-snow hover:bg-line";
  const className = `inline-flex min-h-11 items-center justify-center rounded-full px-6 py-2.5 text-center font-medium transition-colors ${style}`;
  return href.startsWith("/") ? (
    <Link href={href} className={className}>{children}</Link>
  ) : (
    <a href={href} className={className}>{children}</a>
  );
}

export function PlayButton() {
  return <ButtonLink href={PLAY_URL}>Get it on Google Play</ButtonLink>;
}

/** Apple-style inline link with a chevron. */
export function MoreLink({ href, children }: { href: string; children: ReactNode }) {
  return (
    <Link href={href} className="inline-flex min-h-11 items-center gap-1 text-lilac hover:underline">
      {children}
      <svg aria-hidden viewBox="0 0 8 14" className="h-2.5 w-2 fill-none stroke-current stroke-2">
        <path d="m1 1 6 6-6 6" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    </Link>
  );
}

export function PageHeader({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <Container className="pt-20 pb-14 text-center sm:pt-28 sm:pb-20">
      <h1 className="headline-xl">{title}</h1>
      {children && <div className="lede mx-auto mt-6 max-w-2xl">{children}</div>}
    </Container>
  );
}

export function Tile({ children, className = "" }: { children: ReactNode; className?: string }) {
  return <div className={`rise overflow-hidden rounded-tile bg-tile p-7 sm:p-10 ${className}`}>{children}</div>;
}

export function DownloadBand({ title = "Block it today. Keep it blocked." }: { title?: string }) {
  return (
    <section className="py-24 text-center sm:py-32">
      <Container>
        {/* eslint-disable-next-line @next/next/no-img-element */}
        <img src="/shield.png" alt="" width={84} height={100} className="mx-auto mb-8 h-24 w-auto" />
        <h2 className="headline-lg">{title}</h2>
        <p className="lede mx-auto mt-4 max-w-xl">For phones and tablets with Android 6.0 or later.</p>
        <div className="mt-8"><PlayButton /></div>
      </Container>
    </section>
  );
}
