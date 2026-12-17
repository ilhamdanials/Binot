# Obinot v3.1 — Changelog

**Version:** `3.1` (`versionCode 7`)

## For Everyone

### ✨ Highlights
- **Obinot on iOS.** The full Compose experience now runs on iPhone: onboarding, recording, notes, history, settings, diagrams, backups and sharing — shared with Android from the same codebase.
- **Liquid glass bars on iOS.** The floating bottom bar, onboarding footer and sheets now actually blur the content behind them, matching Android.
- **Diagrams with readable labels on iOS.** Mermaid labels are converted to vector outlines in Rust with an embedded font, so text renders crisply (including accents and emoji) and stays sharp when zoomed.
- **Audio compression works on iOS.** Recordings are re-encoded locally with the target bitrate before upload; long notes stay small.
- **Cleaner iOS specifics.** iOS follows the system language, the app icon fills the tile properly, status bar contrast follows the theme, and the update card links to GitHub Releases for a manual IPA update.

### 🔧 Improvements
- **Shared Settings everywhere.** Settings is a real tab on iOS and follows every theme/color style (Duo Mode, Material, AMOLED).
- **Smoother iOS recording start.** AVAudioSession setup runs off the main path and waveform/timer updates no longer recompose the whole screen.
- **Native file pickers on iOS.** Importing audio, replacing a note's audio and picking a profile photo all use the system picker.
- **One-tap updates on Android are unchanged**, while iOS shows the proper unsigned-IPA notice instead of an APK flow.
- **Removed orphan modules and dead code** (`baselineprofile`, unused file picker dependency).

### 🐛 Bug Fixes
- Fixed the occasional black background and dark icons on the iOS onboarding screen.
- Fixed iOS settings opening outside the main navigation and not following the active theme.
- Fixed iOS audio replace/import getting stuck on the custom Android-style picker sheet.
- Fixed diagram text missing or garbled on iOS.
- Fixed the iOS app icon looking too small inside the home screen tile.

### ⚠️ Good to Know
- **iOS language** follows the iPhone/iPad system language (English, Spanish, German); the in-app language override remains Android-only.
- **iOS updates** are distributed as an unsigned IPA on GitHub Releases; install it with AltStore, SideStore or your sideload tool.
- **iOS-only hidden options:** Fast mode, live transcript, background recording service and the custom picker sheet are not available on iOS yet.

## For Developers
- **Version:** Android `3.1` / `versionCode 7`; iOS `CFBundleShortVersionString 3.1` / `CFBundleVersion 7`.
- **iOS build:** signed/unsigned workflows now build Rust with `--features text-paths`; `usvg 0.51` flattens SVG text to paths for Skia/Coil using an embedded DejaVu Sans font.
- **Platform capabilities** (`PlatformCapabilities.kt` with Android/iOS actuals) drive feature availability so unsupported iOS options stay hidden.
- **Release assets:** `Obinot-v3.1.0.apk` plus `Obinot-v3.1.0-ios-unsigned.ipa` (built by Codemagic on `mac_mini_m2`).
