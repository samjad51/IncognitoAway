import type { FaqItem } from "@/content/faq";

/** Native disclosure widgets: they work without JavaScript, and the browser's find-in-page can open them. */
export function FaqList({ items }: { items: FaqItem[] }) {
  return (
    <div className="border-t border-line">
      {items.map(({ id, question, answer }) => (
        <details key={id} id={id} className="group border-b border-line">
          <summary className="flex min-h-16 cursor-pointer list-none items-center justify-between gap-6 py-5 text-lg font-semibold hover:text-lilac">
            {question}
            <svg aria-hidden viewBox="0 0 14 8" className="w-3.5 shrink-0 fill-none stroke-lilac stroke-2 transition-transform group-open:rotate-180">
              <path d="m1 1 6 6 6-6" strokeLinecap="round" strokeLinejoin="round" />
            </svg>
          </summary>
          <div className="prose-ia max-w-[42rem] pb-7 text-mist">{answer}</div>
        </details>
      ))}
    </div>
  );
}
