# iOS builds: simulator (free) y release firmada (TestFlight)

## Build de simulador (gratis, sin cuenta Apple)

El workflow `.github/workflows/ios-dev.yml` corre en un runner `macos-15`:

- Compila y testea el crate Rust (`rust/obinot-diagrams`).
- Genera el proyecto Xcode con XcodeGen (`iosApp/project.yml`).
- Compila `Obinot.app` para simulador con `CODE_SIGNING_ALLOWED=NO`.
- Sube el `.app` como artifact durante 7 días.

Los runners macOS de GitHub Actions son gratuitos en repos públicos. En repos privados consumen cuota de minutos (macOS tiene multiplicador).

Para probar en un iPhone real hace falta firma. Sin Apple Developer Program solo se puede
compilar localmente desde Xcode con un Apple ID gratuito y correr en **tu propio** dispositivo
(perfil de 7 días). Para compartir con testers por TestFlight o Ad Hoc se necesita
**Apple Developer Program** (normalmente ~99 USD/año).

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

`iosApp/` es un shell SwiftUI mínimo que enlaza el framework `Shared` (KMP) y verifica el
pipeline Gradle/KMP -> Xcode -> simulador. iOS está en pausa por ahora: los workflows
`ios-dev.yml` e `ios-release.yml` quedan manuales/gated. El render nativo de diagramas en iOS
usará los bindings Swift de UniFFI en una fase posterior. La migración de las pantallas
Compose Multiplatform y de los servicios de plataforma (audio, archivos, share, RaTeX-CMP)
también queda pendiente.
