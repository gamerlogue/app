<p align="center">
  <img src="docs/assets/banner.png" alt="Gamerlogue — Track your game library" width="100%" />
</p>

<h1 align="center">Gamerlogue</h1>

<p align="center">
  A cross-platform game-library tracker built with <strong>Kotlin Multiplatform</strong> and <strong>Compose Multiplatform</strong> for Android, Desktop (JVM / GraalVM native), and Web (Wasm with JS fallback).
</p>

<p align="center">
  <a href="https://app.gamerlogue.maicol07.it">Web App</a> •
  <a href="https://github.com/gamerlogue/app/releases">Releases</a> •
  <a href="#features">Features</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#ios-maintainer-wanted">iOS: maintainer wanted</a> •
  <a href="#development">Development</a>
</p>

> [!IMPORTANT]
> **iOS maintainer wanted** — The code is already cross-platform: if you have a Mac and an Apple developer account, [help bring Gamerlogue to iPhone](#ios-maintainer-wanted).

---

## Features

- **Library tracking** — Track play status, completion, owned platforms, hours played, start/end dates, ratings, and reviews with fast filtering and sorting.
- **Rich game details** — Powered by IGDB metadata, plus critic scores (IGDB, Metacritic, OpenCritic), HowLongToBeat times, subscription catalogs, and DLCs.
- **Custom lists & tier lists** — Build ordered lists and reorderable, color-coded tier lists.
- **Calendar & events** — Browse upcoming releases, DLCs, and gaming events with local reminders.
- **Store & tracker sync** — Import and sync from 15 external services:
  - *PC & Console stores:* Steam, PlayStation, Xbox, GOG, Epic Games, Nintendo, Ubisoft
  - *Trackers & review sites:* Backloggery, Backloggd, HowLongToBeat, Grouvee, Infinite Backlog, Stash, Metacritic, OpenCritic
  - Background sync on a schedule with live progress notifications and sync history.
- **Social & community** — Follow players, explore the activity feed, react with likes/comments/emojis, manage private profiles, blocks, and reports.
- **Stats & Wrapped** — View library statistics and your yearly Wrapped recap.
- **Utilities & polish** — Material 3 theming with adaptive phone/tablet/desktop layouts, English & Italian localization, Android home screen widgets, deep links & store-link sharing (`app.gamerlogue.maicol07.it`), scheduled encrypted backups, and full JSON account export.
- **Self-hostable** — Point the app at your own Gamerlogue backend and IGDB proxy from **Settings → Advanced → Server**.

## Screenshots

| Discover | Game Detail | Library |
| :---: | :---: | :---: |
| <img src="docs/assets/screenshots/discover.png" alt="Discover" width="260" /> | <img src="docs/assets/screenshots/game_detail.png" alt="Game Detail" width="260" /> | <img src="docs/assets/screenshots/library.png" alt="Library" width="260" /> |

| Calendar | Linked Services | Stats |
| :---: | :---: | :---: |
| <img src="docs/assets/screenshots/calendar.png" alt="Calendar" width="260" /> | <img src="docs/assets/screenshots/linked_services.png" alt="Linked Services" width="260" /> | <img src="docs/assets/screenshots/stats.png" alt="Stats" width="260" /> |

## Installing on macOS

Requires a Mac with Apple silicon. Install or update from the terminal with [this script](scripts/install-macos.sh):

```sh
curl -fsSL https://raw.githubusercontent.com/gamerlogue/app/main/scripts/install-macos.sh | sh
```

If you download the `.dmg` from the [releases](https://github.com/gamerlogue/app/releases) instead, macOS blocks the first launch: the app is not notarized by Apple, so macOS cannot check it for malware. To allow it:

1. Drag Gamerlogue to **Applications**, open it, and dismiss the warning.
2. Open **System Settings → Privacy & Security**, scroll to **Security**, and click **Open Anyway** next to Gamerlogue.
3. Confirm with your password or Touch ID.

Or remove the quarantine flag from the terminal:

```sh
xattr -dr com.apple.quarantine /Applications/Gamerlogue.app
```

## iOS: maintainer wanted

**Gamerlogue for iOS needs someone to bring it to iPhone.** The code is already cross-platform: what's missing is someone to look after the iOS app. If you have a Mac and an Apple developer account, [volunteer on GitHub](https://github.com/gamerlogue/app/issues). There are two ways to help:

- **Development and publishing** — You build and maintain the iOS target, then publish it on the App Store.
- **Publishing only** — You sign and publish the builds on the App Store with every new release.

Until then, on iPhone and iPad, open the [web app](https://app.gamerlogue.maicol07.it) in Safari and add it to your Home Screen.

## Architecture

All UI and business logic live in `:sharedUI`; platform modules (`androidApp`, `desktopApp`, `webApp`) are thin launchers.

| Module | Target |
|---|---|
| `:sharedUI` | Shared Kotlin & Compose Multiplatform UI, state, networking, and sync |
| `:androidApp` | Android launcher, widgets, App Links, FCM push, Play Store & sideload builds |
| `:desktopApp` | Desktop launcher built on [Nucleus](https://nucleusframework.dev) (native windows, tray, updater, WebView) |
| `:webApp` | Browser launcher (Wasm with JS fallback via `composeCompatibilityBrowserDistribution`) |
| `:baselineprofile` | Android baseline profile generator |

Project conventions, architecture notes, and backend contracts are documented in [AGENTS.md](AGENTS.md) and [docs/CONTRACTS.md](docs/CONTRACTS.md).

## Development

### Requirements

- **JDK 21 or newer.** The JBR bundled with Android Studio works (`JAVA_HOME=<Android Studio>/jbr`). CI builds with Temurin 25.
- **Android SDK** with the platform in `androidCompileSdk` ([gradle.properties](gradle.properties)). Android Studio installs it and writes `sdk.dir` in `local.properties`.
- **Android Studio** or IntelliJ IDEA with the Android plugin. (Note: Android Studio 2026.2.2 breaks Gradle sync; stay on 2026.2.1 until fixed.)

### Setup

1. Clone the repository and open it in Android Studio; let Gradle sync finish.
2. Create `local.properties` in the root if the IDE did not, and set the environment:

   ```properties
   sdk.dir=<path to the Android SDK>
   # LOCAL enables verbose logging (HTTP headers included) and technical details in the error sheet.
   # PRODUCTION for release-like builds. Defaults to LOCAL.
   APP_ENV=LOCAL
   ```

3. *(Optional)* Configure Firebase for Android push notifications (see [below](#push-notifications-firebase)). The app builds and runs without it, just without push.

### Backend

The app talks to the Gamerlogue backend (`gamerlogue_web`) and to IGDB through it. Both URLs are runtime settings in **Settings → Advanced → Server**:

- **Default:** `http://10.0.2.2` on an Android emulator, `https://gamerlogue.maicol07.it` elsewhere.
- **IGDB:** follows `<server>/api/igdb` unless overridden.

To develop against a local backend:

- **Android emulator:** `10.0.2.2` is the host machine. The backend's Caddy must serve plain HTTP (`CADDY_HTTP_SERVER_ADDRESS` and `SSL_MODE: mixed` on the `laravel` service in `gamerlogue_web`), otherwise it redirects to HTTPS. On API 36+, the app also needs `ACCESS_LOCAL_NETWORK`: Gradle `install*Debug` tasks grant it via `adb` automatically.
- **Desktop and web:** set the server URL to the backend's local address in Settings.

### Push Notifications (Firebase)

Only the Android app receives push notifications, via Firebase Cloud Messaging:

1. Create (or open) a project in the [Firebase console](https://console.firebase.google.com/).
2. Add two Android apps: `it.maicol07.gamerlogue` (release) and `it.maicol07.gamerlogue.dev` (debug). FCM needs no SHA-1 fingerprint.
3. Download `google-services.json` into `androidApp/` (gitignored; the Google Services plugin is applied only when the file exists).
4. In CI, store its contents in the `GOOGLE_SERVICES_JSON` repository secret.
5. Generate a service account key in **Project settings → Service accounts** for `gamerlogue_web` (FCM HTTP v1 API). See Notification → Push in [docs/CONTRACTS.md](docs/CONTRACTS.md).

### Run & Build

| Target | Run | Package |
|---|---|---|
| Android | Run `androidApp`, or `./gradlew :androidApp:installBetaDebug` | `./gradlew :androidApp:assembleBetaDebug` (APK)<br>`./gradlew :androidApp:bundleRelease -PplayStore` (Play bundle, excludes `REQUEST_INSTALL_PACKAGES`) |
| Desktop | `./gradlew :desktopApp:run`<br>Hot reload: `./gradlew :desktopApp:hotRun --auto` | `packageGraalvmNsis` / `packageGraalvmDmg` / `packageGraalvmDeb` (requires C toolchain + JDK with `jpackage`) |
| Web | `./gradlew :webApp:wasmJsBrowserDevelopmentRun`<br>(or `jsBrowserDevelopmentRun`) | `./gradlew :webApp:composeCompatibilityBrowserDistribution` |

Android has two flavors, `beta` and `alpha` (differing only in the launcher icon); debug builds append `.dev` to the application ID so they install alongside releases.

### Checks

- **Tests:** `./gradlew :sharedUI:jvmTest` (single class: `--tests "it.maicol07.gamerlogue.services.WebResultTest"`)
- **Lint:** `./gradlew detektAll` (auto-correct a single task with `--auto-correct`, e.g. `:sharedUI:detektMainJvm --auto-correct`)

### Release

Releases are cut automatically by CI (`ci.yml`) using git-cliff (`cliff.toml`): every push to `main` opens or updates a release PR with the regenerated `CHANGELOG.md`. Merging it tags the release, builds every platform, and deploys the web app to GitHub Pages. Signed Android release builds read `ANDROID_KEYSTORE_PATH` (default `release.keystore`), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`.

## Credits

- **Icons:** [Gaming icons created by Flat Icons - Flaticon](https://www.flaticon.com/free-icons/gaming)
- **App icon:** generated with [Icon Kitchen](https://icon.kitchen/i/H4sIAAAAAAAAA11Sy07DMBD8l-VaKiepE7c3QIITJ3qi6mETb9wIJw5xAq2q_jtr94EgjizP7Hr25SN8oZ3Iw-oItXly1g2wgjtVZLxgBuUvl2OmSTFXm_WhJ6aaFg1FpwthBtQNdWPkXq6Apf3o-hhDBKVClZUU7JQElGnM84SRmAux-GMX86w4M6JcyjQyi2UWs5GllDIy8j9WUTdPy4XMI7OUieJfiUQolasimBcJFrmA0wywM5azzxLJgGuh_TgNTBxhvB5hh7YeXReqra4NSVHqLAkKpXnbYeyA_5yQL8xg3FFLGlY1Wk-hZ6_oP26w948mSCS1TNNQe--fI1HHLxLrZgxpwQu2NFhnpiDLfu7c0hrbxh7Y_vBI9E4U80Bt6DYwkYYVB_ZWoW26EKHiidAQB_RKfheUetd0I09nc4Q9rMQ8lTNg4fPhVm2xrElmHOXiVVy9wuHmdRnmaXvidFqnJxve1oZ7rAfXaI7bOM_7N5W8t1hF1Fs83PMb4c5tTz8mXxgekwIAAA)
