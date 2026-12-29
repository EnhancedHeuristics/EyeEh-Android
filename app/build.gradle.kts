import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
  val f = rootProject.file("local.properties")
  if (f.isFile) {
    f.inputStream().use { load(it) }
  }
}

fun signingProp(envKey: String, altEnvKey: String? = null, propKey: String): String? {
  return System.getenv(envKey)?.takeIf { it.isNotBlank() }
    ?: altEnvKey?.let { System.getenv(it)?.takeIf { v -> v.isNotBlank() } }
    ?: localProps.getProperty(propKey)?.takeIf { it.isNotBlank() }
}

val releaseKeystorePath = signingProp("EYEEH_KEYSTORE_PATH", "KEYSTORE_PATH", "signing.storeFile")
val releaseStorePassword = signingProp("EYEEH_STORE_PASSWORD", "STORE_PASSWORD", "signing.storePassword")
val releaseKeyAlias = signingProp("EYEEH_KEY_ALIAS", "KEY_ALIAS", "signing.keyAlias") ?: "upload"
val releaseKeyPassword = signingProp("EYEEH_KEY_PASSWORD", "KEY_PASSWORD", "signing.keyPassword")
val hasReleaseSigning = !releaseKeystorePath.isNullOrBlank() &&
  !releaseStorePassword.isNullOrBlank() &&
  !releaseKeyPassword.isNullOrBlank() &&
  file(releaseKeystorePath).isFile

android {
  namespace = "ca.eyeeh.app"
  compileSdk { version = release(37) { minorApiLevel = 2 } }

  defaultConfig {
    applicationId = "ca.eyeeh.app"
    minSdk = 24
    targetSdk = 37
    versionCode = 2
    versionName = "1.0.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    if (hasReleaseSigning) {
      create("release") {
        storeFile = file(releaseKeystorePath!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
      ndk {
        debugSymbolLevel = "FULL"
      }
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      applicationIdSuffix = ".debug"
      versionNameSuffix = "-debug"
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

  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all { testTask ->
        // Forward custom JVM truststore properties (if configured by the host environment)
        // so Robolectric SDK downloads work behind managed enterprise TLS gateways.
        listOf(
          "javax.net.ssl.trustStore",
          "javax.net.ssl.trustStorePassword",
          "javax.net.ssl.trustStoreType"
        ).forEach { key ->
          System.getProperty(key)?.let { value ->
            testTask.systemProperty(key, value)
          }
        }
      }
    }
  }

  lint {
    checkReleaseBuilds = true
    abortOnError = true
    warningsAsErrors = false
  }

  // Exclude encrypted Google Play dependency block from standalone APKs (reproducible/F-Droid friendly)
  // while keeping Play SDK dependency metadata in Play Store AAB bundles.
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.coil.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.okhttp)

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
}
