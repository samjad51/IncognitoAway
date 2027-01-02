import type { ReactNode } from "react";

const SHIELD =
  "M12 1.5C10.4 2.9 6.6 3.4 3.1 2.6C2.1 6.6 2.2 10.4 3 13.5C4.8 19.6 8.3 21.6 12 22.8C15.7 21.6 19.2 19.6 21 13.5C21.8 10.4 21.9 6.6 20.9 2.6C17.4 3.4 13.6 2.9 12 1.5Z";

export function PhoneFrame({ children, label }: { children: ReactNode; label: string }) {
  return (
    <div
      role="img"
      aria-label={label}
      className="mx-auto w-full max-w-[19.5rem] rounded-[3rem] border border-white/20 bg-[#0b0a0d] p-2.5 shadow-[0_0_0_1px_#000,0_40px_80px_-20px_rgb(0_0_0/0.9)]"
    >
      <div aria-hidden className="relative h-[37rem] overflow-hidden rounded-[2.4rem] bg-[#161518] text-left">
        <div className="absolute top-3 left-1/2 z-10 size-3 -translate-x-1/2 rounded-full bg-black" />
        <div className="flex items-center justify-between px-6 pt-2.5 text-[0.7rem] font-medium">
          <span>9:41</span>
          <span className="h-2.5 w-5 rounded-[3px] border border-white/60 p-px"><span className="block h-full w-3/4 rounded-[1px] bg-white/80" /></span>
        </div>
        {children}
      </div>
    </div>
  );
}

const ROWS = [
  ["Adult sites", "In every app and browser"],
  ["Incognito tabs", "Closed automatically"],
  ["Sites and apps", "5 items on your block list"],
  ["3-day delay", "Uninstall protection is on"],
];

/** The app's home screen, redrawn from its dark theme. */
export function HomeScreen() {
  return (
    <PhoneFrame label="The Keep It Blocked home screen, with adult sites, incognito tabs and 5 chosen sites and apps blocked, and the 3-day delay on">
      <p className="px-5 pt-6 text-xl font-bold">Keep It Blocked</p>
      <div className="relative mx-3 mt-4 overflow-hidden rounded-3xl bg-plum p-5">
        <svg viewBox="0 0 24 24" className="absolute -top-4 -right-5 size-24 fill-none stroke-edge stroke-[0.5] opacity-80">
          <path d={SHIELD} />
        </svg>
        <p className="text-[0.7rem] font-medium text-white/80">Protection</p>
        <p className="mt-10 text-2xl font-bold">You&rsquo;re protected</p>
        <p className="mt-1.5 text-xs leading-snug text-white/80">
          Adult sites are blocked. Incognito tabs are closed.
        </p>
      </div>
      <div className="mx-3 mt-3 rounded-3xl bg-[#222024] px-4">
        {ROWS.map(([title, summary]) => (
          <div key={title} className="flex items-center gap-3 border-b border-white/10 py-3.5 last:border-0">
            <div className="flex-1">
              <p className="text-[0.82rem] font-semibold">{title}</p>
              <p className="text-[0.68rem] leading-snug text-[#b9b4be]">{summary}</p>
            </div>
            <svg viewBox="0 0 24 24" className="size-4 fill-none stroke-[#7fd6a0] stroke-[2.5]">
              <path d="M5 12.5l4.5 4.5L19 7.5" strokeLinecap="round" strokeLinejoin="round" />
            </svg>
          </div>
        ))}
      </div>
    </PhoneFrame>
  );
}

/** A browser where an incognito tab opens and is closed again. Loops, unless reduced motion is on. */
export function TabDemo() {
  return (
    <div role="img" aria-label="A new incognito tab opens in a browser and is closed straight away" className="w-full">
      <div aria-hidden className="relative h-72 overflow-hidden rounded-2xl border border-line bg-[#0b0a0d]">
        <div className="flex h-11 items-end gap-1 bg-tile-2 px-3 text-xs">
          <span className="rounded-t-lg bg-[#0b0a0d] px-4 py-2 text-snow">News</span>
          <span className="demo-tab rounded-t-lg bg-plum px-4 py-2 text-white">New incognito tab</span>
        </div>
        <div className="space-y-3 p-6">
          <div className="h-5 w-3/5 rounded bg-tile-2" />
          <div className="h-3 w-full rounded bg-tile-2" />
          <div className="h-3 w-11/12 rounded bg-tile-2" />
          <div className="h-3 w-4/5 rounded bg-tile-2" />
        </div>
        <div className="demo-page absolute inset-x-0 top-11 bottom-0 grid place-items-center bg-[#241030] px-6 text-center text-lg font-semibold">
          You&rsquo;ve gone incognito
        </div>
        <div className="demo-toast absolute inset-x-4 bottom-4 flex items-center gap-3 rounded-2xl bg-[#2b292e] p-4 text-sm">
          <svg viewBox="0 0 24 24" className="size-6 shrink-0 fill-violet stroke-edge stroke-[1.5]"><path d={SHIELD} /></svg>
          Incognito tab closed
        </div>
      </div>
    </div>
  );
}

/** What someone sees when they open a blocked app. */
export function BlockScreen() {
  return (
    <div role="img" aria-label="The block screen, which reads: TikTok is blocked" className="mx-auto w-full max-w-64">
      <div aria-hidden className="grid h-72 content-center justify-items-center gap-4 rounded-t-[2.2rem] border border-b-0 border-white/20 bg-[#3a164f] px-6 text-center">
        <svg viewBox="0 0 24 24" className="size-14 fill-violet stroke-edge stroke-1"><path d={SHIELD} /></svg>
        <p className="text-2xl font-bold">TikTok is blocked</p>
        <span className="rounded-full bg-edge px-4 py-2 text-xs font-semibold text-[#00323d]">Go to home screen</span>
      </div>
    </div>
  );
}
