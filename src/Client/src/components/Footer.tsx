import Link from "next/link";
import { FOOTER, SITE } from "@/content/site";

export function Footer() {
  return (
    <footer className="border-t border-line bg-tile text-sm text-mist">
      <div className="mx-auto max-w-[68rem] px-5 py-12 sm:px-8">
        <div className="grid grid-cols-2 gap-8 sm:grid-cols-3">
          {FOOTER.map(({ title, links }) => (
            <div key={title}>
              <h2 className="font-semibold text-snow">{title}</h2>
              <ul className="mt-2">
                {links.map(({ href, label }) => (
                  <li key={label}>
                    {href.startsWith("/") ? (
                      <Link href={href} className="inline-block py-1.5 hover:text-snow hover:underline">{label}</Link>
                    ) : (
                      <a href={href} className="inline-block py-1.5 hover:text-snow hover:underline">{label}</a>
                    )}
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>
        <p className="mt-10 border-t border-line pt-6">
          Made by {SITE.company}. Google Play, Android and Chrome are trademarks of Google LLC. Other names belong to their owners.
        </p>
      </div>
    </footer>
  );
}
