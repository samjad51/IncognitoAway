# Keep It Blocked API

ASP.NET Core on .NET 10, with PostgreSQL. It runs on AWS Lambda from a Docker image. See `infrastructure/README.md` to deploy it.

## Running

```sh
docker compose up -d --wait   # from the repo root: Postgres on 5434, Mailpit on 8026
cd src/Api
dotnet run                    # http://localhost:5080
```

- Swagger: http://localhost:5080/swagger
- Emails: http://localhost:8026. Mailpit catches them all and never delivers any.
- Migrations are applied when the API starts.

To see a silence email without waiting a day, run `PartnerAlertsOptions__SilenceMinutes=3 dotnet run`.

## Endpoints

| Endpoint | Used by | Bearer token |
|---|---|---|
| `POST /partner-alerts` | Android app, every 6 hours and after events | Made by the phone |
| `GET /partner-alerts/invitation` | Website | The one in the partner's link |
| `PUT /partner-alerts/invitation` | Website | The one in the partner's link |
| `POST /unlock-codes` | Website | None |
| `GET /unlock-codes/keys` | Android app | None |
| `GET /health/live` | | None |

Released apps call the first and fifth, so those paths must not change.

## Silent phones

A partner is emailed when a phone hasn't checked in for 24 hours. The check runs every 15 minutes: from a timer on your
computer, and from a separate scheduled Lambda function on AWS (`Jobs/`). If the checks themselves stop for over an hour,
phones get another 24 hours once they start again, so our downtime isn't reported as theirs.

## Database

```sh
dotnet ef migrations add MyMigrationName --output-dir Repositories/Migrations
dotnet ef migrations script --idempotent --output ./script.sql
```

## Unlock code keys

`POST /unlock-codes` emails a signed code to the accountability partner. Codes are never logged.

- `UnlockCodeOptions:PrivateKeyJwk` is the private key, as JSON. Locally it's in user secrets, and on AWS it's an SSM
  parameter. Keep a backup: it can't be recovered. Never commit it.
- `Configuration/Constants/UnlockPublicKeys.cs` has the public keys.
- The Android app has the public key built in (`UnlockKeys.kt`), for when it can't reach the API.

To change the key:

1. Back up the old key, run `dotnet user-secrets remove UnlockCodeOptions:PrivateKeyJwk`, then
   `node tools/generate-unlock-key.mjs` from the repo root.
2. Add the new public key to `UnlockPublicKeys.cs` and to the app. Keep the old one in both.
3. Release both, and give people time to update.
4. Set the new private key in production. After 24 hours, remove the old public key from both.

If the private key leaks, skip the wait: replace it and remove the old public key from `UnlockPublicKeys.cs` straight away.
Phones that can reach the API stop accepting the old key, but older versions of the app still accept it while offline.
