"use client";

import { useActionState } from "react";
import { requestUnlockCode, type RequestState } from "./actions";

const INITIAL: RequestState = { status: "idle", email: "" };

export function RequestForm() {
  const [state, action, pending] = useActionState(requestUnlockCode, INITIAL);
  const error = state.status === "error" ? state.message : undefined;

  return (
    <form action={action}>
      <label htmlFor="email" className="block font-medium">Your accountability partner&rsquo;s email</label>
      <p id="email-hint" className="mt-1 text-mist">Check that it&rsquo;s correct, and the same as the address saved in the app. Otherwise the code won&rsquo;t reach them or won&rsquo;t work.</p>
      <input
        id="email"
        name="email"
        type="email"
        required
        maxLength={254}
        autoComplete="off"
        autoCapitalize="none"
        spellCheck={false}
        defaultValue={state.email}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? "email-hint email-error" : "email-hint"}
        className="mt-4 block min-h-12 w-full rounded-xl border border-mist bg-tile-2 px-4 text-snow"
      />
      {error && <p id="email-error" role="alert" className="mt-3 text-snow">{error}</p>}
      <button
        type="submit"
        disabled={pending}
        className="mt-6 inline-flex min-h-11 w-full items-center justify-center rounded-full bg-violet px-6 py-2.5 font-medium text-white transition-colors hover:bg-violet-hover disabled:opacity-60 sm:w-auto"
      >
        {pending ? "Sending…" : "Send the code"}
      </button>
      <div role="status">
        {state.status === "sent" && !pending && (
          <p className="mt-6 text-mist">
            Code sent to <strong className="font-semibold break-words text-snow">{state.email}</strong>. Ask them to share it
            with you, then paste it into the app. If they didn&rsquo;t get it, check the address above.
          </p>
        )}
      </div>
    </form>
  );
}
