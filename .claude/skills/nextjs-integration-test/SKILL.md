---
name: nextjs-integration-test
description: Write or modify Next.js client integration tests. Use when adding or editing tests under src/Client/tests
model: sonnet
---

# Next.js Integration Testing Guide

**Not set up in this repo yet.** The first test needs to add Vitest, MSW and React Testing Library to
`src/Client`, with the config described below. API calls are in `src/Client/src/lib/api.ts`, and there is no service
account. The report examples are from Awaami.

## Testing Philosophy

We write **sociable tests** mirroring the .NET approach (`dotnet-unit-test` skill): the test enters through the real entry point and runs the real implementation of everything in between, mocking only the infrastructure boundary.

For the client, the entry point is the **page Server Component** (or `generateMetadata`). The real server actions and service classes run underneath; the .NET API is mocked at the HTTP boundary with **MSW**.

```
Page (entry point)                    ← invoked directly, rendered with RTL
    └── Server Action (real)
            └── Service (real, fetch)
                    └── .NET API      ← mocked with MSW
```

| .NET API tests | Client tests |
|---|---|
| Controller (entry point) | Page Server Component / `generateMetadata` |
| Real Service classes | Real server actions + `src/lib/api.ts` |
| Mocked `IRepository` (NSubstitute) | MSW handlers (`fakes/ApiServerFakes.ts`) |
| `/Fakes/` fluent configuration | `ReportsApiFakes.configureGetByIdForSuccess(report)` |
| `/Fixtures/` factories | `fixtures/` — `ReportDetailFixtures.default({ ...overrides })` |
| `.Received()` verification | `ApiServerReceived.getReportRequests()` |
| Base test class | `<Page>TestsBase.tsx` harness per page |

## Framework Stack

- **Vitest** — test runner (jsdom environment)
- **MSW** — mocks the .NET API at the HTTP boundary (`msw/node`)
- **React Testing Library** — rendering and assertions

Config lives in `src/Client/vitest.config.ts`: jsdom, `TZ=UTC` (deterministic `date-fns` output), and fake env vars (`API_BASE_URL=http://api.test`). `tests/integration/setup.ts` wires jest-dom, MSW lifecycle, and RTL cleanup.

## Harness Pattern (base test class analog)

Each page gets a `<Page>TestsBase.tsx` that invokes the async Server Component directly and renders the result:

```tsx
export async function renderReportDetailPage(id: string): Promise<RenderResult> {
    const page = await ReportDetailPage({ params: Promise.resolve({ id }) });
    return render(page);
}
```

Next's control-flow interrupts (`notFound()`, `permanentRedirect()`) throw digest errors — assert them with the harness helpers:

```tsx
await expectNotFound(() => renderReportDetailPage(id));          // NEXT_HTTP_ERROR_FALLBACK;404
await expectPermanentRedirect(() => renderReportDetailPage(id), '/reports/slug'); // NEXT_REDIRECT ... 308
```

## Fakes Pattern

MSW handlers with fluent configuration in `tests/integration/fakes/ApiServerFakes.ts`. Handlers that are part of the standard dependency graph (e.g. service-account authentication succeeding) are **default handlers** in `setupServer(...)`; per-test behaviour is layered with `apiServer.use(...)`:

```ts
export const ReportsApiFakes = {
    configureGetByIdForSuccess(report: ReportDetail) {
        apiServer.use(http.get(`${API_BASE_URL}/reports/:reportId`, ({ request }) => {
            getReportRequests.push({ headers: request.headers, body: undefined });
            return HttpResponse.json(report);
        }));
    },
    configureGetByIdForNotFound() { /* 404 */ },
};
```

`setup.ts` runs the server with `onUnhandledRequest: 'error'` — any request without a matching handler fails the test. Configure every dependency a test exercises explicitly.

Captured requests are the `.Received()` analog:

```ts
const [request] = ApiServerReceived.getReportRequests();
expect(request.headers.get('authorization')).toBe(`Bearer ${JwtFixtures.serviceAccountToken}`);
```

## Fixtures Pattern

Factories in `tests/integration/fixtures/` return the shape **the API would return**, with `Partial<T>` overrides:

```ts
ReportDetailFixtures.default({ description: undefined })
ReportDetailFixtures.privateWithSensitiveData()   // named variants for key scenarios
```

- Fixed ids/timestamps live in exported constants (`ReportFixtureValues`) referenced by both fixtures and assertions.
- JWTs are built structurally valid (`JwtFixtures`) so real decoding code paths run against them.
- All timestamps UTC; with `TZ=UTC` the formatted-date assertions are stable.

## Assertion Patterns

**Full object comparison** — assert whole objects with `toEqual` instead of field-by-field (the `BeEquivalentTo` analog). Applies to `generateMetadata` results and parsed JSON-LD:

```ts
expect(metadata).toEqual({ title: ..., description: ..., alternates: {...}, openGraph: {...}, twitter: {...} });
```

**Consolidate pass-through tests** — one test asserting a whole rendered section, not one test per field.

**Negative leak assertions** — for redaction logic, feed the fake API sensitive data and assert it never reaches the DOM (`queryByText(/SENSITIVE/)` → `not.toBeInTheDocument()`).

## Gotchas

- The service-account token is cached at **module level** in `serviceAccount.ts`. Within one test file, the first successful auth caches the token for all later tests — put auth-failure scenarios first in the file (or in their own file) and note why with a comment.
- `generateMetadata` and the page both call the action; MSW default/`use` handlers persist for the whole test, so repeated calls are fine.
- These tests run the real page + action + services in jsdom, not Next's server runtime: routing/streaming/`not-found.tsx` rendering are only covered via the thrown digests.

## Directory Structure

```
src/Client/tests/integration/
├── setup.ts                     # MSW lifecycle, jest-dom, RTL cleanup
├── fakes/ApiServerFakes.ts      # MSW server + fluent configuration + captured requests
├── fixtures/                    # Test data factories (ReportDetailFixtures, JwtFixtures)
└── <Page>Tests/                 # e.g. ReportDetailPageTests/
    ├── <Page>TestsBase.tsx      # render harness + digest assertion helpers
    ├── View...Tests.test.tsx    # one file per scenario group
    ├── NotFoundTests.test.tsx
    └── ...
```

## Running Tests

```bash
cd src/Client
npm test           # vitest run
npm run test:watch
```
