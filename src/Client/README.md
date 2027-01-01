# Keep It Blocked web client

The marketing and support site for Keep It Blocked. Next.js (App Router), TypeScript and Tailwind CSS.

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

The Android app also opens `/request-unlock-code`, and partners' emails link to `/partner-alerts`, so those paths must not
change either.

## API

The site has no API routes or database. `src/lib/api.ts` calls the API (`src/Api`) from the server, for the partner alerts and
unlock code pages. Start the API to use those two pages locally.

`API_BASE_URL` is the API's address. `.env.development` sets it for `npm run dev`, and it must be set where the site is hosted.

`API_KEY` must be set there too. It's the value of `/keep-it-blocked/x-api-key` in that environment's SSM. Any value works locally.

Password recovery is still handled by smajenterprise.com.
