import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.skie)
}

// The Rust Mermaid renderer is linked through cinterop on iOS when the static
// libraries for both Apple targets have been built (CI builds them before
// Gradle). Without them a fallback implementation compiles instead, so the app
// still builds on machines where Cargo never ran.
val iosDiagramsLibsPresent = listOf(
    "aarch64-apple-ios/release/libobinot_diagrams.a",
    "aarch64-apple-ios-sim/release/libobinot_diagrams.a"
).all { rootProject.file("rust/obinot-diagrams/target/$it").exists() }

kotlin {
    android {
        namespace = "com.obinot.core"
        compileSdk {
            version = release(37) {
                minorApiLevel = 1
            }
        }
        minSdk = 24

        // All Android app code, UI and resources live in androidMain of this module.
        androidResources {
            enable = true
        }

        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // Compose Multiplatform 1.13 no longer publishes iosX64 (Intel simulator)
    // artifacts, so only the Apple Silicon simulator + arm64 device are built.
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // Required by Skiko (Compose Multiplatform) when linking the static framework.
            linkerOpts.addAll(
                listOf(
                    "-framework", "Metal",
                    "-framework", "CoreText",
                    "-framework", "CoreGraphics"
                )
            )
        }
        if (iosDiagramsLibsPresent) {
            val rustTarget = if (iosTarget.name.contains("Simulator")) {
                "aarch64-apple-ios-sim"
            } else {
                "aarch64-apple-ios"
            }
            val libDir = rootProject.file("rust/obinot-diagrams/target/$rustTarget/release")
            iosTarget.compilations.getByName("main").cinterops.create("obinotDiagrams") {
                defFile(project.file("src/nativeInterop/cinterop/obinot_diagrams.def"))
                includeDirs(project.file("src/nativeInterop/cinterop"))
                extraOpts("-libraryPath", libDir.absolutePath)
            }
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            // material/material3 no longer depend on material-icons-core since CMP 1.7;
            // needed in commonMain for shared screens that use Icons.Filled.*.
            implementation(libs.compose.material.icons.core)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.haze)
            implementation(libs.haze.blur)
            implementation(libs.coil3.compose)
            implementation(libs.coil3.svg)
            implementation(libs.coil3.network.ktor3)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.okio)
            implementation(libs.kmp.zip)
            implementation(libs.kmp.zip.okio)
            implementation(libs.androidx.datastore.preferences.core)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.lifecycle.viewmodel)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.core.splashscreen)
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.compose.material.icons.core)
            implementation(libs.androidx.compose.material.icons.extended)
            implementation(libs.androidx.compose.material3)
            implementation(libs.androidx.compose.ui)
            implementation(libs.androidx.compose.ui.graphics)
            implementation(libs.androidx.compose.ui.tooling.preview)
            implementation(libs.androidx.core.ktx)
            implementation(libs.coil3.network.okhttp)
            implementation("net.java.dev.jna:jna:5.18.1@aar")
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.okhttp)
            // MaterialKolor's DynamicMaterialExpressiveTheme is only used by BinotTheme
            // (ui/theme/Theme.kt), which stays in androidMain because it relies on
            // Material3 Expressive APIs that are internal in Compose Multiplatform.
            implementation(libs.material.kolor)
            implementation(libs.ratex.android)
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.androidx.sqlite.bundled)
        }
        getByName("iosMain").kotlin.srcDir(
            if (iosDiagramsLibsPresent) "src/iosDiagrams/kotlin" else "src/iosDiagramsFallback/kotlin"
        )
        getByName("androidHostTest").dependencies {
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.androidx.junit)
            implementation(libs.androidx.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
        }
        getByName("iosSimulatorArm64Test").dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    // Generated `Res` class for shared Compose Multiplatform resources (strings, icons…).
    packageOfResClass = "com.obinot.app.resources"
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}
