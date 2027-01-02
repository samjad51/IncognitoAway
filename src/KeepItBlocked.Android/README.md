# Keep It Blocked (Android)

Closes incognito tabs, filters adult and chosen websites, and blocks chosen apps. Written in Kotlin with Jetpack Compose and Material 3. Supports Android 6.0 (API 23) and later.

## Flavours

The app ships as two versions, built from the same code:

| | `play` | `direct` |
|---|---|---|
| Distributed on | Google Play | Outside Google Play |
| Protection levels | One | Basic and Strict |
| Device Owner code | None | Yes |
| Application ID | `com.smajenterprise.incognitoaway` | `com.smajenterprise.incognitoaway.direct` |
| `BuildConfig.STRICT_MODE` | `false` | `true` |

The IDs differ so that Google Play can't update a `direct` install to the `play` version, which would remove the admin receiver from a phone in Strict. It also means both can be installed on one phone. Settings aren't shared between them.

## Running

You need the Android SDK (platform 36, build tools 36.1.0) and a JDK that can run Gradle. Gradle uses a Java 21 toolchain for its daemon.

### Android Studio

Open **Build > Select Build Variant**, choose `playDebug` or `directDebug` for the `app` module, then run.

### Command line

| Task | `play` | `direct` |
|---|---|---|
| Install debug on a connected device | `./gradlew installPlayDebug` | `./gradlew installDirectDebug` |
| Build a debug APK | `./gradlew assemblePlayDebug` | `./gradlew assembleDirectDebug` |
| Unit tests | `./gradlew testPlayDebugUnitTest` | `./gradlew testDirectDebugUnitTest` |
| Lint | `./gradlew lintPlayDebug` | `./gradlew lintDirectDebug` |
| Release build | `./gradlew bundlePlayRelease` | `./gradlew assembleDirectRelease` |

To open the app from the command line:

```sh
# play
adb shell am start -n com.smajenterprise.incognitoaway/.LauncherActivity

# direct: the class name is written in full, because the ID differs from the code's package
adb shell am start -n com.smajenterprise.incognitoaway.direct/com.smajenterprise.incognitoaway.LauncherActivity
```

### Accountability partner alerts

Debug builds use the API on your computer, at `http://localhost:5080`. Start it as described in `src/Api/README.md`, run the website with `npm run dev` in `src/Client`, then run `adb reverse tcp:5080 tcp:5080`. Emails appear at http://localhost:8025. Release builds use `API_BASE_URL` in `app/build.gradle`.

Release builds also need the production API's key, which is `/keep-it-blocked/x-api-key` in its SSM. Add it to `~/.gradle/gradle.properties`, outside the repo:

```properties
keepItBlockedApiKey=<key>
```

APKs are written to `app/build/outputs/apk/<flavour>/<build type>/` and bundles to `app/build/outputs/bundle/<variant>/`.

Release signing isn't configured in Gradle, so command-line release builds are unsigned. Sign them with **Build > Generate Signed App Bundle or APK** in Android Studio.

### Setting up Strict (`direct` only)

Strict needs Android 10 or later, and the app must be made Device Owner from a computer:

1. Back up the phone, turn on USB debugging and connect it.
2. Install the `direct` version.
3. Remove every account from the phone, and any extra users or profiles such as Samsung Secure Folder.
4. Run `tools/setup-device-owner.sh`, or `tools/setup-device-owner.ps1` on Windows.
5. In the app, set an app password, then open **Protection level**, choose **Strict** and apply it.
6. Add the accounts back.

To undo it, use **Remove Strict protection** on the same screen. While Strict is on, the app can't be uninstalled. If the password is lost, the only other way out is a factory reset.

## Project structure

There is one Gradle module, `app`. Kotlin code is under `java/com/smajenterprise/incognitoaway/` in each source set.

```
app/src/
├── main/          Shared by both flavours
├── play/          Versions of DeviceOwnerManager and StrictFeature that do nothing beyond Basic
├── direct/        Strict: DeviceOwnerManager, AdminReceiver, the Protection level screen,
│                  their manifest entries, and Strict help text
├── test/          Unit tests, run against each flavour
└── androidTest/   Instrumented tests
tools/             Device Owner setup scripts for the direct flavour
```

Inside `main`:

```
app/                      Launcher activity and navigation
core/                     Shared code: logging, models, network, preferences, security, UI, utilities, background work
feature/
├── about/                About screen
├── activitylog/          Log of downloads, media and incognito tabs
├── appblocking/          Blocks chosen apps, using an accessibility service at Basic
├── auth/                 Login and the secret dial code
├── blocklist/            Block list screen: sites, apps and categories in one place
├── dashboard/            Home screen
├── health/               Checks protection is working, and alerts
├── help/                 Help and FAQ
├── lock/                 Lock screen: unlock method, partner, uninstall protection and app password
├── onboarding/           First-run setup
├── partneralerts/        Tells the API what to email the accountability partner, and checks in
├── protection/           What each protection level does, and the filter type picker
├── settings/             Settings screen
├── tabblocking/          Closes incognito tabs
└── webfilter/            Website filter, using an on-device VPN
```

Features are split into `data`, `domain`, `ui`, `service` and `receiver` packages as needed. `core` must not import from `feature`.

## Working with the flavours

- **Keep device admin code in `src/direct`.** Anything using `DevicePolicyManager`, the admin receiver or Strict setup must stay out of `main` and `play`.
- **Shared behaviour goes in `ProtectionPolicies`** (`main`). It defines what happens at Basic, and the `direct` version of `DeviceOwnerManager` overrides it for Strict.
- **`DeviceOwnerManager` and `StrictFeature` exist in both flavours.** If `main` starts using a new member of either, add it to both versions, or to `ProtectionPolicies`.
- **For small differences in shared screens**, check `BuildConfig.STRICT_MODE`.
- **Text in `main` must make sense without Strict.** To change it for `direct`, override the string in `app/src/direct/res/values/strings.xml`.
- **Build both flavours before committing**, because a change can compile in one and break the other.

### Where things go

- **Settings** go in `AppPreferences`, as `var name by preferences.boolean()` and so on. They're saved under the property's name.
- **Screens** extend `ScreenActivity`, which has `prefs` and `showMessage`. Use `ScreenColumn`, `SettingsRow`, `AppSheet` and the rest of `core/ui/components` before writing new layouts.
- **Background work** uses `withWorkManager`, and anything sent to the API goes through `ApiClient`.
- **Logging** goes through `AppLog`. Sites and apps may only be logged with `d` and `i`, which release builds leave out. Never log what a notification says.
- **Supported browsers** are listed in `Browsers`, and the words they use for incognito in `IncognitoWords`.

### Names that must not change

Android stores these names on users' phones, so once a version is released, renaming or moving the classes breaks existing installs:

- `feature.tabblocking.service.NotificationListener`: notification access
- `LauncherActivity` (the manifest alias): whether the app icon is hidden
- `feature.appblocking.service.AppBlockService`: accessibility access
- `feature.health.service.HealthCheckWorker`: scheduled health checks
- `feature.activityweb.service.ActivitySyncWorker`: scheduled uploads of activity
- `feature.partneralerts.service.PartnerSyncWorker`: scheduled check-ins. If they stop, partners are told the app may have been uninstalled
- `feature.protection.receiver.AdminReceiver`: Device Owner (`direct` only)

Both application IDs are also permanent once released.
