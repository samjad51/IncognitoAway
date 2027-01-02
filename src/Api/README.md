# Keep It Blocked API

ASP.NET Core on .NET 10, with PostgreSQL. It runs on AWS Lambda from a Docker image. See `infrastructure/README.md` to deploy it.

## Running

```sh
docker compose up -d --wait   # from the repo root: Postgres on 5434, Mailpit on 8025, ElasticMQ on 9324, Aspire dashboard on 18888
cd src/Api
dotnet run                    # http://localhost:5080
```

- Swagger: http://localhost:5080/swagger
- Emails: http://localhost:8025. Mailpit catches them all and never delivers any.
- Queues: http://localhost:9325 (ElasticMQ, a local SQS). Its queues are set up in `elasticmq.conf`, and are emptied when it restarts.
- Logs, traces and metrics: http://localhost:18888 (Aspire dashboard). They're only kept until it restarts. If you run the API
  from Rider with its OpenTelemetry receiver on, they're also in Rider's OpenTelemetry tool window.
- Migrations aren't applied when the API starts. Run `dotnet ef database update` first, and after pulling new ones.

To see a silence email without waiting a day, run `PartnerAlertsOptions__SilenceMinutes=3 dotnet run`. To see event emails
sooner, set `PartnerAlertsOptions__GroupEventsMinutes=1`.

## Endpoints

| Endpoint | Used by | Bearer token |
|---|---|---|
| `POST /devices` | Android app, before its first check-in | None |
| `POST /devices/sync` | Android app, every 6 hours and after events | The one from `POST /devices` |
| `PUT /devices/partner` (or `POST`) | Android app, when the partner or the user's name changes | The one from `POST /devices` |
| `GET /devices/partner` | Android app, after each check-in, for the partner's answer | The one from `POST /devices` |
| `DELETE /devices/partner` | Android app, when the partner is removed | The one from `POST /devices` |
| `POST /partner-alerts/resend-partner-invitation` | Android app, to send the invitation again | The one from `POST /devices` |
| `GET /partner-alerts/invitation` | Website | The one in the partner's link |
| `PUT /partner-alerts/invitation` | Website | The one in the partner's link |
| `POST /unlock-codes` | Website | None |
| `GET /jwks` | Android app | None |
| `GET /health/live` | | None |

The paths that the Android app uses must not change once it's released.

## Device tokens

`POST /devices` saves a device and returns a JWT with its ID as `sub`. Controllers read it from `IRequestContext.DeviceId`.
The links in a partner's emails hold a JWT with the partner's ID, signed with the same key but for a different audience. It
stops working when the partner is changed or removed.
Tokens don't expire. To revoke one, delete the device: the API then answers 401, and the app registers again.

They're signed with the [signing keys](#signing-keys).

## Silent devices

A partner is emailed when a device hasn't checked in for 24 hours. The check runs every 6 hours, so the email
comes 24 to 30 hours after the last check-in. It runs from a timer on your
computer, and from a separate scheduled Lambda function on AWS (`Jobs/`). If the checks themselves stop for over 7 hours,
devices get another 24 hours once they start again, so our downtime isn't reported as theirs.

## Events

A check-in with a category or detail that the API doesn't know is refused. To add one, deploy the API before releasing the
app, and never remove or rename one that a released app sends.

Events from a device that has a partner are saved in `DeviceEvents`, but only emailed if the partner has accepted. Ones from
before that aren't emailed later. `NotifiedAt` is when the partner was emailed. Silence is saved too once it's been emailed, which is how the API knows not to email about
it twice. Events are deleted 90 days after the API receives them, or sooner if the partner is changed or removed.

Events are grouped, so a partner gets one email for everything received in the 5 minutes after the first one
(`PartnerAlertsOptions:GroupEventsMinutes`). Each check-in with unsent events queues a message holding the device's ID. When it
arrives 5 minutes later, all of the device's unsent events are emailed if the oldest is due, and otherwise nothing happens. On AWS
the queue is SQS, which starts `Jobs/PartnerEventsNotifierLambda.cs`. On your computer it's ElasticMQ, read by
`Jobs/PartnerEventsNotifierBackgroundService.cs`. If an email fails, it's tried 5 times. After that, the device's next check-in or the next scheduled check tries again. Changing or removing the partner
emails them the waiting events straight away.

## Partner accounts

ASP.NET Core Identity's tables are in place for a future partner portal, and `Partner.UserId` links a partner to their
account. Nothing creates accounts yet, and there's no sign-in.

## Database

```sh
dotnet ef migrations add MyMigrationName --output-dir Repositories/Migrations
dotnet ef database update
dotnet ef migrations script --idempotent --output ./script.sql
```

## Signing keys

`tokenSigningOptions` signs device tokens, partner links and the unlock codes that `POST /unlock-codes` emails to the
accountability partner. Codes are never logged.

- `signingKeys` is one string: a JSON array of private keys, as JWKs with a `kid`. They can be P-256 (ES256) or RSA of at least 2048 bits
  (RS256). P-256 makes much shorter unlock codes. The first one signs, and tokens signed by any of them
  are accepted. Locally they're in user secrets, and on AWS they're an SSM parameter holding the same string. Each
  environment should have its own. Keep a backup: they can't be recovered. Never commit them.
- `issuer` is the API's address, set in each environment's `appsettings` file. The Android app only accepts unlock codes whose
  issuer is its own `API_BASE_URL`.
- `GET /jwks` serves the public half of every key.
- The Android app has production's public key built in (`UnlockKeys.kt`), for when it can't reach the API.

### Codes from support

If someone is locked out because their partner's email is wrong or can't be reached, `tests/IntegrationTests/Admin/SupportTests.cs`
creates a code that works for 3 days. It's skipped unless `SUPPORT_PARTNER_EMAIL` is set. Use the address exactly as it's
saved in the app's settings, including any mistake in it. From the repo root:

```bash
SUPPORT_PARTNER_EMAIL="partner@example.com" \
SUPPORT_SIGNING_KEYS="$(aws ssm get-parameter --with-decryption --name /keep-it-blocked/TokenSigningOptions/SigningKeys --query Parameter.Value --output text)" \
dotnet test tests/IntegrationTests --filter "FullyQualifiedName~SupportTests" --logger "console;verbosity=detailed"
```

The code unlocks every phone with that partner, and can't be cancelled. Check who's asking first: a partner's own user may
be trying to get around them.

### Password resets

If someone forgets their app password, the app sends them to `/forgot-app-password` on the website, which asks them to email us the
ID that the app shows. The same file creates a code that lets them choose a new password:

```bash
SUPPORT_PHONE_ID="K7QM-2XHD" \
SUPPORT_SIGNING_KEYS="$(aws ssm get-parameter --with-decryption --name /keep-it-blocked/TokenSigningOptions/SigningKeys --query Parameter.Value --output text)" \
dotnet test tests/IntegrationTests --filter "FullyQualifiedName~SupportTests" --logger "console;verbosity=detailed"
```

It works once, on that phone only, for 3 days. It doesn't replace an unlock code. Check who's asking first: on a child's phone, the
ID is shown to the child too.

### Changing the key

1. Create a key. Locally, `node tools/generate-signing-key.mjs` adds one to the end of the array in user secrets.
2. Add it to the **end** of the array in production, so it's published but doesn't sign yet.
3. Add its public half to `UnlockKeys.kt`, keep the old one there too, and give people time to update the app.
4. Move the new key to the **start** of the array. Keep the old one, because device tokens and partner links don't expire.

If a private key leaks, remove it from the array straight away. Every device then registers again, and partners have to accept
again and are emailed that the old device went silent. Devices that can reach the API stop accepting its unlock codes, but
older versions of the app still accept them while offline.
