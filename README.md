<h1 align="center">Siobi Launcher</h1>

<p align="center">
  Minimalist, fast Niagara-inspired Android launcher by <b>mrobis Studio</b>, built with Kotlin and Jetpack Compose<br />
  <sub>Fork of <a href="https://github.com/bonfiglioalessio/openLauncher">OpenLauncher</a> by bonfiglioalessio (GPL-3.0), itself forked and heavily redesigned from <a href="https://github.com/ykatchou/ylauncher">yLauncher</a> · Immersive wallpaper-first home · Dynamic wave alphabet rail · Ranked fuzzy search · Bottom media dock · Bahasa Indonesia</sub>
</p>

<p align="center">
  <a href="https://github.com/dawala-siob/openLauncher/releases/tag/terbaru"><img src="https://img.shields.io/badge/Release-terbaru-111111" alt="Latest Release" /></a>
  <a href="https://github.com/dawala-siob/openLauncher/actions/workflows/build-apk.yml"><img src="https://github.com/dawala-siob/openLauncher/actions/workflows/build-apk.yml/badge.svg" alt="Build & Release APK" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+" />
</p>

## Download

Grab the signed APK from the rolling [GitHub Release `terbaru`](https://github.com/dawala-siob/openLauncher/releases/tag/terbaru). The app also checks that release for updates in-app (Settings → System & Backup → Updates) and verifies the APK's SHA-256 and signing certificate before opening the installer.

> [!NOTE]
> Notification Access is optional and only required for the bottom media player widget and privacy-first in-memory notification count badges (no analytics, zero disk persistence; the only network use is the in-app updater).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="180" alt="Home screen" /><br /><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/screenshots/timeline.png" width="180" alt="Daily timeline & calendar view" /><br /><sub><b>Timeline</b></sub></td>
    <td align="center"><img src="docs/screenshots/drawer.png" width="180" alt="A–Z drawer and alphabet rail" /><br /><sub><b>A–Z Drawer</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/profiles.png" width="180" alt="Work and Private Space sections in the drawer" /><br /><sub><b>Work &amp; Private</b></sub></td>
    <td align="center"><img src="docs/screenshots/search.png" width="180" alt="Ranked fuzzy search" /><br /><sub><b>Fuzzy Search</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.png" width="180" alt="Settings" /><br /><sub><b>Settings</b></sub></td>
  </tr>
</table>

---

## Features

- **Wallpaper-first home screen** — transparent layout with adjustable wallpaper dimming, customizable clock styles and custom `.ttf`/`.otf` fonts, vertical favorites, folders, and pinned app shortcuts.
- **Wave alphabet rail & A–Z drawer** — one-handed edge scrubbing with GPU wave animation, adjustable vertical height, left-hand mode, recently installed list, and full Android edge Back gesture support.
- **Instant fuzzy search** — diacritic-aware prefix, initials, and subsequence app search with recent/frequent results, app shortcuts, built-in calculator, opt-in contacts search, and zero-permission web search handoff.
- **Home widgets & daily glance** — swipeable Android widget carousel (with optional monochrome styling), bottom-docked media player controls, and an integrated calendar & to-do timeline.
- **Siobi personalization** — built-in procedural mrobis Studio mountain wallpaper (dark/light, optional follow-theme), pure black-and-white Siobi theme, Siobi clock style, and one-tap quick-chip/folder presets.
- **Icons & theming** — built-in Outline icon pack, external icon pack (`appfilter.xml`) support, per-app icon overrides and custom labels, independent Home/drawer text sizes, and light/dark/system themes.
- **Work Profile & Private Space** — dedicated Work and Android 15+ Private Space drawer sections with monochrome badges, live pause/lock states, and zero persistence for Private Space apps.
- **Privacy-first notifications** — optional numeric badges, expandable inline notifications per surface, and Notification Hub powered by an in-memory `NotificationListenerService` with zero disk storage.
- **Gestures & drawer hygiene** — configurable horizontal swipes, swipe down for notifications, swipe up for Search, optional double-tap to lock, and hidden apps revealed only on exact search match.
- **Local backup & restore** — export and restore settings, favorites, folders, and optional to-dos via the system file picker with automatic Work Profile remapping.
- **Lightweight, multilingual & private** — ~1.7 MB R8-minified APK, no ads or analytics, and full English, Italian, Spanish, and Indonesian (Bahasa Indonesia) localization. The `INTERNET` permission is used only by the in-app updater to check for and download new releases from this fork; downloaded APKs are verified by SHA-256 and signing certificate before the system installer opens.

---

## Building & Testing

Requires **JDK 25** (e.g. Android Studio's bundled JBR) and the **Android SDK** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`).

```bash
git clone git@github.com:dawala-siob/openLauncher.git
cd openLauncher

# Run all JVM unit tests
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
ANDROID_HOME="$HOME/Library/Android/sdk" \
./gradlew --no-daemon :app:testDebugUnitTest

# Build R8-minified & resource-shrunk release APK (~1.7 MB)
# Uses key.properties if present, otherwise signs with local debug keystore for in-place updates
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
./gradlew --no-daemon :app:assembleRelease

# Build debug APK
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
./gradlew --no-daemon :app:assembleDebug
```

If you have [`just`](https://github.com/casey/just) installed:

```bash
just test            # JVM unit tests
just build-release   # R8 release APK
just deploy-release  # Build release APK & adb install -r
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Jetpack Compose (`composeBom 2026.08.00`) · Material 3 · GPU `graphicsLayer` animations |
| Architecture | Single-Activity MVVM · `StateFlow` · `HomeViewModel` state machine |
| Persistence | Room `2.8.4` (v9: `favorite_apps`, `search_history`, `todo_tasks`, `home_folders`, `folder_apps`, `home_shortcuts`) · DataStore Preferences `1.2.1` |
| DI | Hilt `2.60.1` · KSP `2.3.11` |
| Navigation | Navigation Compose `2.9.8` (`home`, `settings`) |
| Toolchain | Kotlin `2.4.10` · AGP `9.3.2` · Gradle `9.7.1` · JDK 25 (JVM target 21) |
| Testing | JUnit 4 · MockK · Robolectric · Coroutines Test · Room Testing |

---

## Contributing

Contributions are welcome — bug reports, feature ideas, new translations, built-in Outline icon mappings, and performance improvements! See [`CONTRIBUTING.md`](CONTRIBUTING.md) for local setup instructions (JDK 25), architecture invariants, and the pull request workflow.

All pull requests run automated CI checks ([`PR Checks`](.github/workflows/pr-check.yml)) and require maintainer approval before merging into `main`.

---

## License & Credits

Licensed under the [GNU General Public License v3.0](LICENSE).

Siobi Launcher by mrobis Studio is a fork of [OpenLauncher](https://github.com/bonfiglioalessio/openLauncher) by Alessio Bonfiglio, which was forked from [yLauncher](https://github.com/ykatchou/ylauncher) by Yoann Katchourine and inspired by [Niagara Launcher](https://play.google.com/store/apps/details?id=bitpit.launcher). The application ID remains `io.github.bonfiglioalessio.openlauncher` so existing installs keep updating in place.
