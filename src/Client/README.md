# Incognito Away web client

The marketing and support site for Incognito Away. Next.js (App Router), TypeScript and Tailwind CSS.

```sh
npm install
npm run dev     # http://localhost:3000
npm run mail    # fake mail server: prints the emails that npm run dev sends
npm test
npm run lint
npm run build
```

## Where things are

- `src/content/site.ts`: links, contact details, navigation and the supported browser list
- `src/content/faq.tsx`: FAQ content, adapted from the Android app's `strings.xml`. Update both together.
- `src/app/globals.css`: colours and type styles
- `src/components/Phone.tsx`: the phone illustrations, redrawn from the app's dark theme

The Android app links to `/strict-mode`, so that path must not change.

The Android app also opens `/request-unlock-code`, fetches `/api/jwks` and posts to `/api/partner-alerts`, so those paths must
not change either.

## Accountability partner alerts

Phones with a partner check in at `/api/partner-alerts` every 6 hours, and whenever something happens that the partner should
know about. `src/lib/partner-alerts` emails the partner once they've accepted. The server looks for phones that haven't checked
in for 24 hours every 15 minutes (`src/instrumentation.ts`).

| Variable | Use |
|---|---|
| `SMTP_URL` | Mail server, such as `smtps://user:password@host` |
| `MAIL_FROM` | Sender |
| `SITE_URL` | Start of the links in emails. Defaults to the live site. |
| `PARTNER_SILENCE_MINUTES` | Replaces the 24 hours, for testing. Ignored in production. |

`.env.development` sets the first three for `npm run dev`.

**Before release:**

- Replace `MemoryStore` in `store.ts` with a real database. A restart loses every phone, so partners have to accept again, and
  a phone that was uninstalled before the restart is never reported.
- Until then, run a single long-running server. On serverless hosting, the store isn't shared and the timer doesn't run.
- When moving to a database, check phones from a scheduled job, and allow for the server's own downtime so partners aren't told
  that every phone went quiet.
- Set up a real mail server, and verify the domain for sending.
- Make sure the proxy in front of the site sets `x-forwarded-for` itself, because the limit on new partners relies on it.

## Unlock code keys

`/request-unlock-code` signs a code for the user's accountability partner. For now the code is only written to the server
console (`src/lib/send-unlock-code.ts`). Logged codes work, so treat the logs as sensitive.

- `UNLOCK_CODE_PRIVATE_JWK` is the private key, as JSON. It's in `.env.local` for development, and must be set to the same
  key in production. Keep a backup: it can't be recovered. Never commit it.
- `src/lib/unlock-keys.ts` has the public keys, served at `/api/jwks`.
- The Android app has the public key built in (`UnlockKeys.kt`), for when it can't reach the site.

To change the key:

1. Back up and remove the old key from `.env.local`, then run `node scripts/generate-unlock-key.mjs`.
2. Add the new public key to `unlock-keys.ts` and to the app. Keep the old one in both.
3. Release both, and give people time to update.
4. Set the new private key in production. After 24 hours, remove the old public key from both.

If the private key leaks, skip the wait: replace it and remove the old public key from `unlock-keys.ts` straight away.
Phones that can reach the site stop accepting the old key, but older versions of the app still accept it while offline.

Password recovery is still handled by smajenterprise.com.
