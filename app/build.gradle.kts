plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.slate.notepdf"
    minSdk = 24
    targetSdk = 36
    versionCode = 6
    versionName = "1.4"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    ndk {
      abiFilters += listOf("arm64-v8a", "armeabi-v7a")
    }
  }

  androidResources {
    localeFilters += listOf("en", "bn")
    ignoreAssetsPattern = "!*.svn:!.git:*.scc:<dir>_*:Uni*-*:Adobe-*:B5*:CNS*:ETen*:GB*:KSC*:RKSJ*:90*:83pv*:78*:EUC*:NWP*:Add-*:Ext*:Hankaku:Hiragana:Katakana:WP-Symbol"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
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
      enableV1Signing = true
      enableV2Signing = true
      enableV3Signing = true
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      isDebuggable = false
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  lint {
    checkReleaseBuilds = false
    abortOnError = false
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
  packaging {
    jniLibs {
      useLegacyPackaging = true
    }
    resources {
      excludes += listOf(
        "META-INF/DEPENDENCIES",
        "META-INF/LICENSE",
        "META-INF/LICENSE.txt",
        "META-INF/NOTICE",
        "META-INF/NOTICE.txt",
        "org/bouncycastle/pqc/**",
        "assets/com/tom_roush/fontbox/resources/cmap/Uni*",
        "assets/com/tom_roush/fontbox/resources/cmap/Adobe-*",
        "assets/com/tom_roush/fontbox/resources/cmap/90*",
        "assets/com/tom_roush/fontbox/resources/cmap/B5*",
        "assets/com/tom_roush/fontbox/resources/cmap/CNS*",
        "assets/com/tom_roush/fontbox/resources/cmap/ETen*",
        "assets/com/tom_roush/fontbox/resources/cmap/GB*",
        "assets/com/tom_roush/fontbox/resources/cmap/KSC*",
        "assets/com/tom_roush/fontbox/resources/cmap/RKSJ*",
        "assets/com/tom_roush/fontbox/resources/cmap/Add*",
        "assets/com/tom_roush/fontbox/resources/cmap/Ext*",
        "assets/com/tom_roush/fontbox/resources/cmap/H",
        "assets/com/tom_roush/fontbox/resources/cmap/V",
        "assets/com/tom_roush/fontbox/resources/cmap/NWP*",
        "assets/com/tom_roush/fontbox/resources/cmap/78*",
        "assets/com/tom_roush/fontbox/resources/cmap/83pv*",
        "assets/com/tom_roush/fontbox/resources/cmap/EUC*",
        "assets/com/tom_roush/fontbox/resources/cmap/Hankaku",
        "assets/com/tom_roush/fontbox/resources/cmap/Hiragana",
        "assets/com/tom_roush/fontbox/resources/cmap/Katakana",
        "assets/com/tom_roush/fontbox/resources/cmap/Roman",
        "assets/com/tom_roush/fontbox/resources/cmap/WP-Symbol",
        "DebugProbesKt.bin",
        "kotlin-tooling-metadata.json"
      )
    }
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("GEMINI_API_KEY")
}

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  // implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  implementation(libs.play.services.auth)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.pdfbox.android)
  implementation(libs.mlkit.text.recognition)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.work.runtime.ktx)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
