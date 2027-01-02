"use client";

import { useState, type SubmitEvent } from "react";
import { Tile } from "@/components/ui";
import { ACTIVITY_EMAIL_SUBJECT } from "@/content/site";
import { decryptEntry, deriveKey, type ActivityEntry } from "@/lib/activity-crypto";
import type { ActivityHistory } from "@/lib/api";
import { loadActivity, type PageResult } from "./actions";

type Entry = ActivityEntry & { id: string };
type EncryptedEntry = { id: string; ciphertext: string };
/** `locked` is what no password entered so far has decrypted. */
type Activity = { entries: Entry[]; locked: EncryptedEntry[] };
type Failure = Extract<PageResult, { error: string }>["error"] | "wrong-password";

const ERRORS: Record<Failure, string> = {
  "wrong-password": "No activity opens with that password. Use the app password from the phone, not a temporary one. If it was changed recently, try the previous one.",
  "not-found": `This link doesn’t work any more. Search your email for a newer one called “${ACTIVITY_EMAIL_SUBJECT}”.`,
  unavailable: "We can’t load this right now. Please try again later.",
};

const FILTERS: { label: string; type?: ActivityEntry["type"] }[] = [
  { label: "All" },
  { label: "Videos and music", type: "MultiMedia" },
  { label: "Downloads", type: "Download" },
  { label: "Incognito", type: "IncognitoTab" },
];

type Props = { token: string; history: ActivityHistory };

/** Keeps passwords, keys and decrypted activity in memory only, and never sends a password. */
export function ActivityViewer({ token, history }: Props) {
  const [activity, setActivity] = useState<Activity>();

  /** Shows whatever the password decrypts, as well as anything that's already shown. */
  async function unlock(password: string): Promise<Failure | undefined> {
    const current = activity ?? (await loadAll(token));
    if ("error" in current) return current.error;
    const { entries, locked } = await decryptAll(history, password, current.locked);
    if (current.locked.length > 0 && entries.length === 0) return "wrong-password";
    setActivity({ entries: [...current.entries, ...entries].sort((a, b) => b.at - a.at), locked });
  }

  if (!activity) {
    return (
      <PasswordForm
        label="App password"
        hint="The activity is encrypted with the phone’s app password. It’s decrypted in this browser, and the password isn’t sent to us."
        onUnlock={unlock}
      />
    );
  }
  const count = activity.locked.length;
  return (
    <>
      {count > 0 && (
        <div className="mb-10">
          <PasswordForm
            key={count}
            label="Other app password"
            hint={`${count} ${count === 1 ? "entry uses" : "entries use"} a different app password. If it was changed in the last 30 days, enter the other one to see ${count === 1 ? "it" : "them"} too.`}
            onUnlock={unlock}
          />
        </div>
      )}
      <ActivityList entries={activity.entries} />
    </>
  );
}

type PasswordFormProps = { label: string; hint: string; onUnlock: (password: string) => Promise<Failure | undefined> };

function PasswordForm({ label, hint, onUnlock }: PasswordFormProps) {
  const [password, setPassword] = useState("");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<string>();

  async function submit(event: SubmitEvent<HTMLFormElement>) {
    event.preventDefault();
    setPending(true);
    setError(undefined);
    try {
      const failure = await onUnlock(password);
      if (failure) setError(ERRORS[failure]);
    } catch {
      setError(ERRORS.unavailable);
    }
    setPending(false);
  }

  return (
    <Tile>
      <form onSubmit={submit}>
        <label htmlFor="password" className="block font-medium">{label}</label>
        <p id="password-hint" className="mt-1 text-mist">{hint}</p>
        {/* No name, so the browser can't submit it. */}
        <input
          id="password"
          type="password"
          required
          autoComplete="off"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? "password-hint password-error" : "password-hint"}
          className="mt-4 block min-h-12 w-full rounded-xl border border-mist bg-tile-2 px-4 text-snow"
        />
        {error && <p id="password-error" role="alert" className="mt-3 text-snow">{error}</p>}
        <button
          type="submit"
          disabled={pending}
          className="mt-6 inline-flex min-h-11 w-full items-center justify-center rounded-full bg-violet px-6 py-2.5 font-medium text-white transition-colors hover:bg-violet-hover disabled:opacity-60 sm:w-auto"
        >
          {pending ? "Unlocking…" : "Show activity"}
        </button>
      </form>
    </Tile>
  );
}

async function loadAll(token: string): Promise<Activity | { error: Failure }> {
  const locked: EncryptedEntry[] = [];
  let after: string | undefined;
  do {
    const result = await loadActivity(token, after);
    if ("error" in result) return result;
    locked.push(...result.page.entries);
    after = result.page.nextAfter;
  } while (after);
  return { entries: [], locked };
}

async function decryptAll({ deviceId, iterations }: ActivityHistory, password: string, encrypted: EncryptedEntry[]): Promise<Activity> {
  const key = await deriveKey(password, deviceId, iterations);
  const entries: Entry[] = [];
  const locked: EncryptedEntry[] = [];
  await Promise.all(
    encrypted.map(async (entry) => {
      try {
        entries.push({ id: entry.id, ...(await decryptEntry(key, deviceId, entry.id, entry.ciphertext)) });
      } catch {
        locked.push(entry);
      }
    }),
  );
  return { entries, locked };
}

function ActivityList({ entries }: { entries: Entry[] }) {
  const [filter, setFilter] = useState(FILTERS[0]);
  const visible = entries.filter((entry) => !filter.type || entry.type === filter.type);
  const days = Map.groupBy(visible, (entry) => new Date(entry.at).toLocaleDateString(undefined, { dateStyle: "full" }));

  return (
    <>
      <div className="flex flex-wrap gap-2">
        {FILTERS.map((option) => (
          <button
            key={option.label}
            type="button"
            aria-pressed={option === filter}
            onClick={() => setFilter(option)}
            className={`min-h-11 rounded-full px-5 font-medium transition-colors ${option === filter ? "bg-violet text-white" : "bg-tile-2 text-snow hover:bg-line"}`}
          >
            {option.label}
          </button>
        ))}
      </div>
      <p className="mt-6 text-mist">New activity can take a few minutes to appear. It&rsquo;s kept here for 30 days.</p>
      {visible.length === 0 && <Tile className="mt-6"><p className="text-mist">No activity yet.</p></Tile>}
      {[...days].map(([day, dayEntries]) => (
        <section key={day} className="mt-10">
          <h2 className="mb-3 font-semibold">{day}</h2>
          <Tile>
            <ul className="divide-y divide-line">
              {dayEntries.map((entry) => <EntryRow key={entry.id} entry={entry} />)}
            </ul>
          </Tile>
        </section>
      ))}
    </>
  );
}

function EntryRow({ entry }: { entry: Entry }) {
  const { title, detail, href } = describe(entry);
  return (
    <li className="flex items-baseline justify-between gap-4 py-4 first:pt-0 last:pb-0">
      <div className="min-w-0">
        <p className="font-medium break-words">{title}</p>
        <p className="break-words text-mist">
          {href ? <a href={href} target="_blank" rel="noopener noreferrer" className="text-lilac underline">{detail}</a> : detail}
        </p>
      </div>
      <time dateTime={new Date(entry.at).toISOString()} className="shrink-0 text-mist">
        {new Date(entry.at).toLocaleTimeString(undefined, { timeStyle: "short" })}
      </time>
    </li>
  );
}

function describe({ type, title, body, extras }: Entry): { title: string; detail: string; href?: string } {
  if (type === "MultiMedia") return { title: title || "Media played", detail: body, href: webAddress(body) };
  if (type === "Download") return { title: title || "File downloaded", detail: "Download" };
  return extras === "wasBlocked"
    ? { title: "Incognito tab closed", detail: "Closed automatically" }
    : { title: "Incognito tab stayed open", detail: "Tab blocking was off or outside its hours" };
}

/** Undefined unless the text is a website's address. */
function webAddress(text: string): string | undefined {
  const address = /^https?:\/\//i.test(text) ? text : `https://${text}`;
  if (/\s/.test(address) || !URL.canParse(address)) return undefined;
  const url = new URL(address);
  return url.hostname.includes(".") ? url.href : undefined;
}
