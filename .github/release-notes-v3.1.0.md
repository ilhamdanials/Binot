# Obinot v3.1 — Changelog

**Version:** `3.1` (`versionCode 7`)

## For Everyone

### ✨ Highlights
- **Mermaid diagrams fixed.** Diagrams that used bidirectional arrows (`A <--> B`) or any marker with `orient="auto-start-reverse"` failed to render on Android (AndroidSVG threw `SVGParseException`). The Rust core now rewrites those markers into equivalents AndroidSVG understands, so they draw correctly.
- **New app icon and splash.** Refreshed launcher icon (adaptive foreground + monochrome), a transparent splash logo and updated store assets, with the mark centred and scaled to fit Android's adaptive-icon safe zone.
- **Obinot on iOS (first release).** The same Compose UI now runs on iPhone/iPad from the shared Kotlin Multiplatform codebase. Short version in the iOS section below.

### 🔧 Improvements
- **Shared KMP core.** UI, ViewModels, Room data layer, AI providers, settings and backups moved into `:shared` (`commonMain`) and are used by both Android and iOS; Android keeps all its existing features.
- **Modernised Android stack:** Coil 3, Ktor + kotlinx.serialization for AI providers (Retrofit/Moshi removed), Room KMP + DataStore KMP, Kotlin 2.4.21.
- **One picker for everything:** audio import/replace and profile photo picking go through a single platform picker (SAF document picker on Android, system picker on iOS).
- **Cleaner build:** removed the `baselineprofile` module and unused dependencies (camera, location, logging interceptor, orphan code).

### 🐛 Bug Fixes
- Fixed Android diagrams failing to render on SVG markers using `orient="auto-start-reverse"` (bidirectional arrows and `marker-start` edges).
- Fixed the Android splash logo showing an opaque background (black square); it is now transparent and centred.
- Fixed the Android launcher icon being too large for the adaptive-icon safe zone (it could be clipped by circular masks).
- Fixed the duplicate `ProfileAvatar` implementations clashing between modules.

### 📱 iOS — first release
- Full app: onboarding, recording, notes, history, settings, diagrams, backups and sharing.
- Liquid-glass blur on the floating bar, onboarding footer and sheets; follows the system language (EN/ES/DE); local audio compression; native file pickers.
- Distributed as an **unsigned IPA** on GitHub Releases — install it with AltStore, SideStore or your sideload tool; updates are manual via the Releases link.
- Not available yet on iOS: Fast mode, live transcript, background recording service, custom picker sheet and the in-app language override.

### ⚠️ Good to Know
- **License clarified:** Obinot's own code is now distributed under **Apache-2.0** (`LICENSE`, `NOTICE`); the original Binot code remains **MIT** (`LICENSE-MIT`).
- **Android one-tap updates are unchanged**; iOS shows the unsigned-IPA notice instead of an APK flow.

## For Developers
- **Versions:** Android `3.1` / `versionCode 7`; iOS `CFBundleShortVersionString 3.1` / `CFBundleVersion 7`.
- **Layout:** `:shared` KMP module (`commonMain`, `androidMain`, `iosMain`, `androidHostTest`, `iosSimulatorArm64Test`) plus a thin `:app` Android shell (manifest, signing, `cargoNdkBuild`).
- **Diagrams:** `rust/obinot-diagrams` gained `android_svg_compatible_markers` (splits `auto-start-reverse` markers into an `orient="auto"` marker and a mirrored `-start` copy), a C ABI (`obinot_render_mermaid` / `obinot_free_string`) for iOS cinterop, and an iOS-only `text-paths` Cargo feature (`usvg 0.51` + embedded DejaVu Sans) that flattens `<text>` into `<path>`.
- **Build:** Android requires JDK 21, SDK API 37 and a Rust toolchain with `cargo-ndk`; iOS builds/tests run on Apple Silicon macOS (Codemagic `mac_mini_m2`, `ios-dev.yml`), targets `iosArm64` and `iosSimulatorArm64` only (Compose Multiplatform 1.13 has no `iosX64` artifacts).
- **Tests:** `cargo test` (default and `--features text-paths`), `./gradlew :shared:iosSimulatorArm64Test`, and Android host tests under `shared/src/androidHostTest`.
- **License files:** `LICENSE` (Apache-2.0), `LICENSE-MIT`, `NOTICE`; the Rust crate license changed from MIT to Apache-2.0.
- **Release assets:** `Obinot-v3.1.0.apk` + `Obinot-v3.1.0-ios-unsigned.ipa`.
