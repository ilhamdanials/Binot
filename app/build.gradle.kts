plugins {
  alias(libs.plugins.android.application)
}

android {
  namespace = "com.obinot.app"
  compileSdk { version = release(37) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.obinot.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 7
    versionName = "3.1.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/jniLibs").get().asFile)
  packaging {
    resources {
      excludes += setOf(
        "META-INF/AL2.0",
        "META-INF/LGPL2.1",
        "META-INF/DEPENDENCIES",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*"
      )
    }
  }
}

// Compila el core Rust (UniFFI + mermaid-svg) para Android y deja los .so en
// build/generated/jniLibs. Requiere `cargo-ndk` (lo instala CI).
val cargoNdkBuild = tasks.register<Exec>("cargoNdkBuild") {
  workingDir = rootProject.file("rust/obinot-diagrams")
  val outDir = layout.buildDirectory.dir("generated/jniLibs").get().asFile
  // Por defecto las 3 ABIs; se puede acotar con -PobinotAbis=arm64-v8a
  val abis = (project.findProperty("obinotAbis") as String?)
    ?.split(",")
    ?.map { it.trim() }
    ?.filter { it.isNotBlank() }
    ?.takeIf { it.isNotEmpty() }
    ?: listOf("arm64-v8a", "armeabi-v7a", "x86_64")
  inputs.dir(rootProject.file("rust/obinot-diagrams/src"))
  inputs.file(rootProject.file("rust/obinot-diagrams/Cargo.toml"))
  inputs.file(rootProject.file("rust/obinot-diagrams/Cargo.lock"))
  inputs.file(rootProject.file("rust/obinot-diagrams/uniffi.toml"))
  outputs.dir(outDir)
  doFirst { outDir.mkdirs() }
  commandLine(
    buildList {
      add("cargo")
      add("ndk")
      abis.forEach { abi ->
        add("-t")
        add(abi)
      }
      addAll(listOf("-o", outDir.absolutePath, "build", "--release"))
    }
  )
}

tasks.named("preBuild") {
  dependsOn(cargoNdkBuild)
}

dependencies {
  // All Kotlin code (UI, data, Room, providers, tests) lives in :shared (KMP).
  implementation(project(":shared"))
}
