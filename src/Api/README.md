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
- Migrations aren't applied when the API starts. Run `dotnet ef database update` first, and after pulling new ones.

To see a silence email without waiting a day, run `PartnerAlertsOptions__SilenceMinutes=3 dotnet run`.

## Endpoints

| Endpoint | Used by | Bearer token |
|---|---|---|
| `POST /devices` | Android app, before its first check-in | None |
| `POST /partner-alerts` | Android app, every 6 hours and after events | The one from `POST /devices` |
| `POST /partner-alerts/invitation` | Android app, to send the invitation again | The one from `POST /devices` |
| `GET /partner-alerts/invitation` | Website | The one in the partner's link |
| `PUT /partner-alerts/invitation` | Website | The one in the partner's link |
| `POST /unlock-codes` | Website | None |
| `GET /jwks` | Android app | None |
| `GET /health/live` | | None |

The Android app calls the first three and `GET /jwks`, so those paths must not change once it's released.

## Device tokens

`POST /devices` saves a device and returns a JWT with its ID as `sub`. Controllers read it from `IRequestContext.DeviceId`.
Tokens don't expire. To revoke one, delete the device: the API then answers 401, and the app registers again.

`DeviceTokenOptions:SigningKey` signs them, and is at least 32 characters. Locally it's in `appsettings.Development.json`,
and on AWS it's an SSM parameter. If it changes, every device registers again, partners have to accept again, and they're
emailed that the old device went silent.

## Silent devices

A partner is emailed when a device hasn't checked in for 24 hours. The check runs every 6 hours, so the email
comes 24 to 30 hours after the last check-in. It runs from a timer on your
computer, and from a separate scheduled Lambda function on AWS (`Jobs/`). If the checks themselves stop for over 7 hours,
devices get another 24 hours once they start again, so our downtime isn't reported as theirs.

## Events

Every alert emailed to a partner is also saved in `DeviceEvents`, including silence. Events are deleted after 90 days,
or sooner if the partner is changed or removed. Nothing is saved for partners who haven't accepted.

## Partner accounts

ASP.NET Core Identity's tables are in place for a future partner portal, and `Device.PartnerUserId` links a device to its
partner's account. Nothing creates accounts yet, and there's no sign-in.

## Database

```sh
dotnet ef migrations add MyMigrationName --output-dir Repositories/Migrations
dotnet ef database update
dotnet ef migrations script --idempotent --output ./script.sql
```

## Unlock code keys

`POST /unlock-codes` emails a signed code to the accountability partner. Codes are never logged.

- `UnlockCodeOptions:PrivateKeyJwk` is the private key, as JSON. Locally it's in user secrets, and on AWS it's an SSM
  parameter. Keep a backup: it can't be recovered. Never commit it.
- `Configuration/Constants/UnlockPublicKeys.cs` has the public keys, served at `GET /jwks`. It must include the private
  key's public half, or devices reject the codes. The API doesn't check this.
- `unlockCodeOptions:issuer` in `appsettings.json` must match `PartnerToken.kt`.
- The Android app has the public key built in (`UnlockKeys.kt`), for when it can't reach the API.

To change the key:

1. Back up the old key, run `dotnet user-secrets remove UnlockCodeOptions:PrivateKeyJwk`, then
   `node tools/generate-unlock-key.mjs` from the repo root.
2. Add the new public key to `UnlockPublicKeys.cs` and to the app. Keep the old one in both.
3. Release both, and give people time to update.
4. Set the new private key in production. After 24 hours, remove the old public key from both.

If the private key leaks, skip the wait: replace it and remove the old public key from `UnlockPublicKeys.cs` straight away.
Devices that can reach the API stop accepting the old key, but older versions of the app still accept it while offline.
