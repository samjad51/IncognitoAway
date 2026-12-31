# Incognito Away web client

The marketing and support site for Incognito Away. Next.js (App Router), TypeScript and Tailwind CSS.

```sh
npm install
npm run dev     # http://localhost:3000
npm run lint
npm run build
```

## Where things are

- `src/content/site.ts`: links, contact details, navigation and the supported browser list
- `src/content/faq.tsx`: FAQ content, adapted from the Android app's `strings.xml`. Update both together.
- `src/app/globals.css`: colours and type styles
- `src/components/Phone.tsx`: the phone illustrations, redrawn from the app's dark theme

The Android app links to `/strict-mode`, so that path must not change.

The Android app also opens `/request-unlock-code` and fetches `/api/jwks`, so those paths must not change either.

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
