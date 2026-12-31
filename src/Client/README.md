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

Password recovery is still handled by smajenterprise.com.
