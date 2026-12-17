# Obinot v3.1 — Changelog
**Version:** `3.1` (`versionCode 7`)

---

## For Everyone

### ✨ Highlights
- **Obinot on iOS (first release).** The full app now runs on iPhone/iPad from the same Kotlin Multiplatform codebase: onboarding, recording, notes, history, settings, diagrams, backups and sharing. Distributed as an unsigned IPA on GitHub Releases — install it with AltStore, SideStore or your sideload tool.
- **Mermaid diagrams fixed.** Diagrams with bidirectional arrows (`A <--> B`) or `marker-start` markers no longer fail to render on Android (AndroidSVG threw `SVGParseException`); the Rust core now rewrites those markers into equivalents it understands. On iOS, labels are flattened to vector paths so text stays sharp at any zoom.
- **New app icon and splash.** Refreshed launcher icon (adaptive foreground + monochrome), transparent splash logo and updated store assets, centred and scaled to fit Android's adaptive-icon safe zone.

### 🔧 Improvements
- **Shared KMP core.** UI, ViewModels, Room data layer, AI providers, settings and backups moved into `:shared` and are used by both Android and iOS; Android keeps every existing feature.
- **Modernised Android stack:** Coil 3, Ktor + kotlinx.serialization for AI providers (Retrofit/Moshi removed), Room KMP + DataStore KMP, Kotlin 2.4.21.
- **Unified file pickers:** audio import/replace and profile photo selection go through one platform picker (SAF on Android, system picker on iOS).
- **Cleaner build:** removed the `baselineprofile` module and unused dependencies (camera, location, logging interceptor).

### 🐛 Bug Fixes
- **Fixed Android diagrams with bidirectional arrows** failing to render (`SVGParseException`).
- **Fixed the Android splash logo** showing an opaque black square; it is now transparent and centred.
- **Fixed the Android launcher icon** being too large for the adaptive-icon safe zone (it could be clipped by circular masks).
- **Fixed duplicate `ProfileAvatar` implementations** clashing between modules.

### ⚠️ Good to Know
- **License clarified:** Obinot's own code is now distributed under **Apache-2.0** (`LICENSE`, `NOTICE`); the original Binot code remains **MIT** (`LICENSE-MIT`).
- **iOS limits:** follows the system language (EN/ES/DE); Fast mode, live transcript, background recording, custom picker sheet and the in-app language override are not available on iOS yet.
- **iOS updates are manual** via the GitHub Releases link; Android one-tap updates are unchanged.

## For Developers
- **Versions:** Android `3.1` / `versionCode 7`; iOS `CFBundleShortVersionString 3.1` / `CFBundleVersion 7`.
- **Layout:** `:shared` KMP module (`commonMain`, `androidMain`, `iosMain`, `androidHostTest`, `iosSimulatorArm64Test`) + thin `:app` Android shell (manifest, signing, `cargoNdkBuild`).
- **Diagrams:** `rust/obinot-diagrams` adds `android_svg_compatible_markers`, a C ABI (`obinot_render_mermaid` / `obinot_free_string`) for iOS cinterop, and an iOS-only `text-paths` feature (`usvg 0.51` + embedded DejaVu Sans).
- **Build:** JDK 21, SDK API 37 and Rust + `cargo-ndk` for Android; iOS builds/tests run on Apple Silicon macOS (Codemagic `mac_mini_m2`, `ios-dev.yml`), targets `iosArm64` + `iosSimulatorArm64` only (no `iosX64` in Compose Multiplatform 1.13).
- **Tests:** `cargo test` (default and `--features text-paths`), `./gradlew :shared:iosSimulatorArm64Test`, Android host tests in `shared/src/androidHostTest`.
- **Release assets:** `Obinot-v3.1.0.apk` + `Obinot-v3.1.0-ios-unsigned.ipa`.
