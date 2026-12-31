"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { NAV, PLAY_URL } from "@/content/site";

export function Nav() {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const close = () => setOpen(false);

  return (
    <header
      className="sticky top-0 z-50 border-b border-white/10 bg-black/75 backdrop-blur-xl backdrop-saturate-150"
      onKeyDown={(e) => e.key === "Escape" && close()}
    >
      <nav aria-label="Main" className="mx-auto flex h-14 max-w-[68rem] items-center justify-between px-5 sm:px-8">
        <Link href="/" onClick={close} className="flex min-h-11 items-center gap-2.5 font-semibold">
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src="/shield.png" alt="" width={20} height={24} className="h-6 w-auto" />
          Keep It Blocked
        </Link>

        <div className="flex items-center gap-2 sm:gap-7">
          <ul className="hidden items-center gap-7 text-sm sm:flex">
            {NAV.map(({ href, label }) => (
              <li key={href}>
                <Link
                  href={href}
                  aria-current={pathname === href ? "page" : undefined}
                  className="py-3 text-mist transition-colors hover:text-snow aria-[current=page]:text-snow"
                >
                  {label}
                </Link>
              </li>
            ))}
          </ul>
          <a href={PLAY_URL} className="rounded-full bg-violet px-4 py-1.5 text-sm font-medium text-white transition-colors hover:bg-violet-hover">
            Get the app
          </a>
          <button
            type="button"
            aria-expanded={open}
            aria-controls="mobile-menu"
            aria-label={open ? "Close menu" : "Open menu"}
            onClick={() => setOpen(!open)}
            className="-mr-2.5 grid size-11 place-items-center sm:hidden"
          >
            <svg aria-hidden viewBox="0 0 18 18" className="size-5 stroke-current stroke-[1.5]">
              <path d={open ? "m3 3 12 12M15 3 3 15" : "M1 6h16M1 12h16"} strokeLinecap="round" />
            </svg>
          </button>
        </div>
      </nav>

      <ul id="mobile-menu" hidden={!open} className="px-5 pb-6 sm:hidden">
        {NAV.map(({ href, label }) => (
          <li key={href}>
            <Link href={href} onClick={close} aria-current={pathname === href ? "page" : undefined} className="block py-2.5 text-2xl font-semibold">
              {label}
            </Link>
          </li>
        ))}
      </ul>
    </header>
  );
}
