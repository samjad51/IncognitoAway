# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Keep It Blocked blocks incognito tabs, adult websites and chosen apps on Android. This monorepo has the Android app, a .NET API, a Next.js website, and AWS CDK infrastructure.

It used to be called Incognito Away. The website and API are now on `keepitblocked.com`. The old name remains in the Android package and application IDs, and in the unlock code audience. These must not change, because installed apps depend on them.

## Repository Structure

```
src/
├── Api/           # .NET 10 ASP.NET Core API (PostgreSQL, EF Core), hosted on AWS Lambda
├── Client/        # Next.js 16 website (React 19, TypeScript, Tailwind). See its AGENTS.md
├── KeepItBlocked.Android/  # Android app (Kotlin, Jetpack Compose). See its README.md
└── Dtos/          # The API's request and response types
infrastructure/    # AWS CDK stacks (C#)
tests/
├── UnitTests/
├── IntegrationTests/   # Need `docker compose up -d`
└── api-collections/    # Bruno requests
tools/
```

## Build and Run Commands

```bash
docker compose up -d --wait              # Postgres on 5434, Mailpit on 8025, ElasticMQ on 9324, Aspire dashboard on 18888
cd src/Api && dotnet run                 # API (localhost:5080, /swagger)
cd src/Client && npm run dev             # Website (localhost:3000)
cd src/KeepItBlocked.Android && ./gradlew installPlayDebug && adb reverse tcp:5080 tcp:5080

dotnet test                              # From the repo root
cd src/Client && npm run lint && npm run build
cd src/KeepItBlocked.Android && ./gradlew testPlayDebugUnitTest testDirectDebugUnitTest

cd infrastructure && cdk synth --context environment=development
```

## Architecture Notes

- **API layering**: Controller → Service → Repository. Controllers are thin. Services own business logic, DTO mapping and validation. Repositories handle data access and timestamps. Everything is registered in `DependencyConfiguration.cs`.
- **The website has no API routes or database.** Its server calls the API through `src/Client/src/lib/api.ts`. Browsers never call the API directly.
- **Lambda**: nothing runs between requests, so don't rely on background services or memory shared between requests. Scheduled work goes in `src/Api/Jobs`, with a schedule in `LambdaApiStack.cs`.
- **Settings**: `appsettings.*.json`, user secrets locally, and SSM parameters under `/keep-it-blocked` on AWS.
- **API key**: on AWS, API Gateway refuses requests without the right `X-API-Key` header (`LambdaApiStack.cs`). The app, website and Bruno send it. Not checked locally.
- **Email**: Mailpit locally, SES on AWS.
- **Queue**: ElasticMQ locally (`elasticmq.conf`), SQS on AWS.
- **Telemetry**: OpenTelemetry locally, to Rider and the Aspire dashboard (`TelemetryConfiguration.cs`). CloudWatch and X-Ray on AWS.
- **Kept in step by hand**: event names (`PartnerEvent.kt`, `SyncDeviceRequest.cs`, `DeviceEvent.cs` and `DeviceEventExtensions.cs`), name and email rules, unlock code claims (`PartnerToken.kt`, `UnlockCodesService.cs` and `TokenAudiences.cs`), password reset code claims (`PasswordResetToken.kt`, `PasswordResetCodes.cs` and `TokenAudiences.cs`), the phone ID's form (`PasswordResets.kt`, `PasswordResetCodes.cs` and `forgot-app-password/page.tsx`), the API's address (`API_BASE_URL` in the app's `build.gradle` and `tokenSigningOptions:issuer` in `appsettings.*.json`), the public key (`UnlockKeys.kt` and production's `tokenSigningOptions:signingKeys`), the encryption of activity (`ActivityCrypto.kt`, `ActivityEntries.kt`, `activity-crypto.ts` and `ActivityHistoryFormat.cs`), and the subject of the activity link email (`ActivityLinkEmails.cs`, `ActivityWebView.kt` and `site.ts`).
- **Package versions**: Centralized in `Directory.Packages.props`.
- **Privacy**: sites visited and app names must never be sent to the API in a form it can read. The only exception to sending them at all is activity history, which the app encrypts with the app password if View on the web is on. If what's sent or stored changes, update the privacy policy, FAQ and `privacy_answer` together.

## Code Comments

- Only write comments and XML docs that describe what the subject actually does.
- Don't include design decisions or commentary about iterations made during development.
- Don't write redundant comments that restate the name, signature or code. If the code is already clear, leave the comment out.
- Keep them direct and concise.

# General Rules
* For .NET, never do boxed in awaits - such as do not do `(await GetValues).ToList()`. Do this on 2 separate lines instead.

* Never do if statements without braces in .NET. Always use braces, even for single-line statements.
