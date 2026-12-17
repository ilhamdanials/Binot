# iOS builds: simulator (free) y release firmada (TestFlight)

## Build de simulador (gratis, sin cuenta Apple)

El workflow `.github/workflows/ios-dev.yml` corre en un matrix de runners **Apple Silicon**
(`macos-latest`, `macos-15`, `macos-26`; `fail-fast: false`) y:

- Ejecuta los tests KMP de iOS (`:shared:iosSimulatorArm64Test`: Room/FTS4, BackupCodec, ranking…).
- Compila y testea el crate Rust (`rust/obinot-diagrams`) y construye las librerías estáticas
  para iOS (`aarch64-apple-ios` y `aarch64-apple-ios-sim`) antes de Gradle, para que el
  cinterop de Mermaid quede enlazado.
- Genera el proyecto Xcode con XcodeGen (`iosApp/project.yml`).
- Compila `Obinot.app` para simulador con `CODE_SIGNING_ALLOWED=NO`.
- Sube el `.app` como artifact durante 7 días.

> Nota: los runners Intel (`macos-15-intel`/`macos-26-intel`) están excluidos a propósito:
> Compose Multiplatform 1.13 ya no publica artefactos `iosX64` y un host x64 no puede
> ejecutar `iosSimulatorArm64Test`. El módulo `:shared` solo define `iosArm64` e
> `iosSimulatorArm64`.

Los runners macOS de GitHub Actions son gratuitos en repos públicos. En repos privados consumen cuota de minutos (macOS tiene multiplicador).

Para probar en un iPhone real hace falta firma. Sin Apple Developer Program solo se puede
compilar localmente desde Xcode con un Apple ID gratuito y correr en **tu propio** dispositivo
(perfil de 7 días). Para compartir con testers por TestFlight o Ad Hoc se necesita
**Apple Developer Program** (normalmente ~99 USD/año).

## IPA sin firmar (AltStore / SideStore / sideload, gratis)

`ios-dev.yml` también compila la app para dispositivo en `Release` con la firma desactivada
(`CODE_SIGNING_ALLOWED=NO`), empaqueta `Payload/Obinot.app` en un `.ipa` y lo sube como
artifact **`obinot-unsigned-ipa-<os>`** (retención 30 días). Para instalarlo:

1. Descargar `Obinot-unsigned.ipa` del run en GitHub Actions.
2. Instalarlo con AltStore/SideStore (re-firma con tu Apple ID gratuito), Sideloadly o
   cualquier herramienta de sideload. En iOS 17+ desde Mac/iOS también sirve `ideviceinstaller`
   tras re-firmar; sin firma no arranca en un dispositivo real.
3. Renovar la firma cada 7 días (límite de Apple ID gratuito) salvo que uses SideStore con
   un servidor de re-firma.

Se genera una copia por cada pata del matrix (`macos-latest`, `macos-15`, `macos-26`): usa la
que termine primero.

### Plan B: Codemagic (`codemagic.yaml`)
Con el repositorio conectado en codemagic.io, el workflow `ios-unsigned` (Mac mini M2,
cubierto por las 250 min/mes gratis del plan personal) genera el mismo IPA sin
firmar. **No ejecuta tests a propósito**: esos minutos son de pago/limitados, mientras que
GitHub Actions es gratis en repos públicos y ya corre `:shared:iosSimulatorArm64Test` y
`cargo test`. Sí construye las librerías estáticas de Rust para iOS antes de Xcode (igual que
`ios-dev.yml`, con `--features text-paths`) para que el render de Mermaid quede enlazado. El
workflow `ios-simulator` produce el `.app` de simulador para App Preview.

Para publicar el IPA junto al APK en un release: subir el IPA a la rama
`release-ios-assets` en `release-assets/Obinot-<tag>-ios-unsigned.ipa` antes de empujar el
tag `vX.Y.Z`; `.github/workflows/release.yml` lo descarga y lo adjunta al release.

> Nota: el workflow `ios-dev.yml` de GitHub Actions está deshabilitado manualmente porque la
> cola de runners macOS gratuitos es demasiado larga; por eso los builds iOS se lanzan a mano
> en Codemagic (los tres workflows usan `mac_mini_m2` para aprovechar las 250 min/mes gratis).

## Release firmada y TestFlight

`.github/workflows/ios-release.yml` se dispara con tags `v*.*.*`. Si faltan los secrets de firma,
el workflow termina con un warning y no intenta subir nada.

### Secrets requeridos

| Secret | Contenido |
|---|---|
| `APPLE_TEAM_ID` | Team ID de 10 caracteres (Apple Developer → Membership) |
| `IOS_CERT_P12_BASE64` | Certificado **Apple Distribution** exportado como `.p12`, en base64 |
| `IOS_CERT_PASSWORD` | Password del `.p12` |
| `IOS_PROVISIONING_PROFILE_BASE64` | `.mobileprovision` de App Store, en base64 |
| `IOS_PROFILE_SPECIFIER` | Nombre exacto del provisioning profile (como aparece en Xcode) |
| `IOS_PROFILE_UUID` | UUID del provisioning profile (opcional, nombre del archivo instalado) |
| `APP_STORE_CONNECT_KEY_ID` | Key ID de la API key de App Store Connect |
| `APP_STORE_CONNECT_ISSUER_ID` | Issuer ID de App Store Connect |
| `APP_STORE_CONNECT_PRIVATE_KEY` | Contenido del archivo `.p8` (App Store Connect API key) |

Bundle ID esperado: `com.obinot.app` (definido en `iosApp/project.yml`). Debe existir en
App Store Connect y coincidir con el App ID del provisioning profile.

### Pasos manuales (una vez)

1. Crear el App ID `com.obinot.app` en Apple Developer.
2. Crear certificado Apple Distribution y exportar `.p12`.
3. Crear provisioning profile App Store para el App ID y descargar `.mobileprovision`.
4. Crear una API key en App Store Connect (Users and Access → Integrations → App Store Connect API).
5. Cargar todos los valores como GitHub Actions secrets.

Con eso, un push de tag `vX.Y.Z` archiva, firma y sube el build a App Store Connect
(`destination = upload`). El build aparece en TestFlight tras el procesado de Apple.

## Estado actual de la app iOS

- `:shared` (KMP) contiene lógica de negocio, repositorios (Room KMP + DataStore), ViewModels,
  `BackupCodec` (kmp-zip), Coil 3, Haze, `IosAudioRecorder` (AVAudioRecorder/AAC) y **todas las
  pantallas Compose** (onboarding, grabación, historial, resultado, papelera y ajustes).
- `iosApp/` es un host SwiftUI mínimo: `MainViewControllerKt.MainViewController()` embebe
  `IosComposeApp` y `.onOpenURL` importa `.binot` con `IosAppBridge.importBinotFile`.
- Tema iOS (`PlatformBinotTheme.ios.kt`): espejo de Material 3 Expressive con Duo Mode
  (mismas paletas que Android), AMOLED en negro puro y el resto de `ColorStyle` derivados del
  color semilla. La status bar ajusta su contraste según el tema.
- Las barras (pill flotante, footer del onboarding y sheets) usan Haze con `LocalFrostedBackdrop`
  real, igual que Android.
- Mermaid en iOS: el crate `rust/obinot-diagrams` expone una C ABI (`obinot_render_mermaid`,
  `obinot_free_string`), enlazada por cinterop cuando existen las librerías estáticas. Las builds
  iOS compilan Rust con `--features text-paths`: `usvg 0.51` convierte `<text>` a `<path>` con
  DejaVu Sans embebida, porque Skia/Coil en iOS no dibuja texto SVG.
- Compresión en iOS: `AVAudioFile` re-codifica AAC con el bitrate objetivo (con fallback a
  `AVAssetExportSession`).
- LaTeX en iOS (`RaTeXMath.ios.kt`) usa un pretty-printer Unicode offline (fracciones, scripts,
  griego, operadores, `\ce{}`); no requiere WebView ni CDN.
- Idioma: iOS sigue el idioma del sistema (en/es/de vía `CFBundleLocalizations`); el selector de
  idioma in-app y las opciones Fast/live transcript/background service/picker propio se ocultan
  en iOS mediante `PlatformCapabilities.ios.kt` (no implementadas todavía).
- Actualizaciones en iOS: aviso manual con enlace a GitHub Releases (el IPA es sin firmar).

El pipeline Gradle/KMP -> Xcode -> simulador está cubierto por `ios-dev.yml` (arm64) y el
archivado firmado + TestFlight por `ios-release.yml` (tags `v*.*.*`, condicionado a secrets).
