import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.File
import java.util.Base64

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aicleaner.shan"
    minSdk = 24
    targetSdk = 36
    versionCode = 32
    versionName = "2.4.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
      isMinifyEnabled = false
      isShrinkResources = false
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
  androidResources {
    noCompress += "tflite"
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

// Fresh-clone debug keystore bootstrap (non-invasive: never modifies existing debug.keystore or signingConfigs)
val ensureDebugKeystore = tasks.register("ensureDebugKeystore") {
  description = "Bootstraps root debug.keystore on fresh local clones if absent."
  val keystoreFile = rootDir.resolve("debug.keystore")
  val base64File = rootDir.resolve("debug.keystore.base64")
  val userHomeDir = System.getProperty("user.home")
  val javaHomeDir = System.getProperty("java.home")

  doLast {
    if (keystoreFile.exists() && keystoreFile.length() > 0L) return@doLast

    if (base64File.exists() && base64File.length() > 0L) {
      val cleaned = base64File.readText().replace(Regex("\\s+"), "")
      keystoreFile.writeBytes(Base64.getDecoder().decode(cleaned))
      return@doLast
    }

    val homeKeystore = File(userHomeDir, ".android/debug.keystore")
    if (homeKeystore.exists() && homeKeystore.length() > 0L) {
      homeKeystore.copyTo(keystoreFile, overwrite = false)
      return@doLast
    }

    val keytoolName = if (System.getProperty("os.name").lowercase().contains("win")) "keytool.exe" else "keytool"
    val keytoolBin = File(javaHomeDir, "bin/$keytoolName").let {
      if (it.exists()) it.absolutePath else keytoolName
    }
    val proc = ProcessBuilder(
      keytoolBin, "-genkeypair", "-noprompt",
      "-keystore", keystoreFile.absolutePath,
      "-storepass", "android",
      "-alias", "androiddebugkey",
      "-keypass", "android",
      "-dname", "CN=Android Debug,O=Android,C=US",
      "-keyalg", "RSA",
      "-keysize", "2048",
      "-validity", "10000"
    ).redirectErrorStream(true).start()
    val exitCode = proc.waitFor()
    if (exitCode != 0) {
      val output = proc.inputStream.bufferedReader().readText()
      throw GradleException("Failed to auto-generate local debug.keystore (exit $exitCode): $output")
    }
  }
}

tasks.matching {
  it.name in setOf("preDebugBuild", "preDebugUnitTestBuild", "validateSigningDebug")
}.configureEach {
  dependsOn(ensureDebugKeystore)
}

// Block accidental network/cloud SDKs from entering the transitive dependency graph
// (okhttp3 is retained solely for Coil's local-URI ImageLoader class graph; INTERNET permission is stripped in manifest)
configurations.all {
  exclude(group = "com.squareup.retrofit2")
  exclude(group = "com.google.firebase")
}

// Unused dependencies are commented out to keep APK/AAB size minimal and privacy-first local-only.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.exifinterface)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // implementation(libs.firebase.firestore)
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // On-Device AI Photo Classifier (TensorFlow Lite Runtime — 16 KB aligned)
  implementation(libs.tensorflow.lite)
  // 100% Offline EXIF GPS Map Engine (OSMDroid)
  implementation(libs.osmdroid.android)
  // Hardware-Accelerated On-Device Video Transcoding (Jetpack Media3 Transformer)
  implementation(libs.androidx.media3.transformer)
  implementation(libs.androidx.media3.effect)
  implementation(libs.androidx.media3.common)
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
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
