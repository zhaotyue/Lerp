import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  // alias(libs.plugins.kotlin.compose) // Disabled: android-slim-template pure native Activity
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

fun sanitizeAppName(raw: String?): String {
  val cleaned = (raw ?: "")
    .replace(Regex("[\\p{Cntrl}]"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()
  return cleaned.ifEmpty { "Lerp" }
}

fun escapeResString(value: String): String {
  val escaped = StringBuilder(value.length)
  value.forEachIndexed { index, ch ->
    when (ch) {
      '\\' -> escaped.append("\\\\")
      '&' -> escaped.append("&amp;")
      '<' -> escaped.append("&lt;")
      '>' -> escaped.append("&gt;")
      '\'' -> escaped.append("\\'")
      '"' -> escaped.append("\\\"")
      '@' -> escaped.append(if (index == 0) "\\@" else "@")
      '?' -> escaped.append(if (index == 0) "\\?" else "?")
      else -> escaped.append(ch)
    }
  }
  return escaped.toString()
}

fun normalizeAbiMode(raw: String?): String = when (raw?.trim()?.lowercase()) {
  "both" -> "both"
  "armeabi-v7a" -> "armeabi-v7a"
  else -> "arm64-v8a"
}

val appIdOverride = (findProperty("APP_ID") as String?)?.takeIf { it.isNotBlank() } ?: "com.aistudio.lerp.x7kqbm"
val appNameProp = (findProperty("APP_NAME") as String?)?.takeIf { it.isNotBlank() }
val abiModeProp = (findProperty("ABI_MODE") as String?)?.takeIf { it.isNotBlank() }

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = appIdOverride
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"

    if (appNameProp != null) {
      resValue("string", "app_name", escapeResString(sanitizeAppName(appNameProp)))
    }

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
      // 面向 android-slim-template 极简原生 Activity 启用 R8 与资源缩减；后续引入反射或特定序列化库时需同步审视 proguard-rules.pro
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
  if (abiModeProp != null) {
    val abiMode = normalizeAbiMode(abiModeProp)
    splits {
      abi {
        isEnable = true
        reset()
        when (abiMode) {
          "both" -> include("arm64-v8a", "armeabi-v7a")
          "armeabi-v7a" -> include("armeabi-v7a")
          else -> include("arm64-v8a")
        }
        isUniversalApk = false
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = false
    viewBinding = false
    buildConfig = true
    resValues = true
  }
  packaging {
    resources {
      // 剥离许可证与 Kotlin 元数据/调试探针，保留 kotlin_builtins 以兼容后续扩展协程或标准库特性
      excludes += setOf(
        "META-INF/AL2.0",
        "META-INF/LGPL2.1",
        "META-INF/*.version",
        "META-INF/proguard/*",
        "**.kotlin_metadata",
        "DebugProbesKt.bin"
      )
    }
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

// Based on android-slim-template: zero third-party UI/runtime dependencies.
// Unused template dependencies are commented out to keep APK size minimal.
dependencies {
  // implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  // implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  // implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  // implementation(libs.androidx.compose.material3)
  // implementation(libs.androidx.compose.ui)
  // implementation(libs.androidx.compose.ui.graphics)
  // implementation(libs.androidx.compose.ui.tooling.preview)
  // implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  // implementation(libs.androidx.lifecycle.runtime.compose)
  // implementation(libs.androidx.lifecycle.runtime.ktx)
  // implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // implementation(libs.firebase.firestore)
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  // implementation(libs.kotlinx.coroutines.android)
  // implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  // androidTestImplementation(platform(libs.androidx.compose.bom))
  // androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  // androidTestImplementation(libs.androidx.espresso.core)
  // androidTestImplementation(libs.androidx.junit)
  // androidTestImplementation(libs.androidx.runner)
  // debugImplementation(libs.androidx.compose.ui.test.manifest)
  // debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
