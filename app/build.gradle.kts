import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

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
    applicationId = "com.aistudio.jambazi.kqvmpx"
    minSdk = 24
    targetSdk = 36
    versionCode = 6
    versionName = "1.5.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  val keystorePropsFile = rootProject.file("keystore.properties")
  val keystoreProps = Properties().apply {
    if (keystorePropsFile.isFile) {
      keystorePropsFile.inputStream().use { load(it) }
    }
  }
  val resolvedReleaseKeystorePath = keystoreProps.getProperty("storeFile")
    ?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
    ?: "${rootDir}/my-upload-key.jks"
  val resolvedReleaseKeystoreFile = file(resolvedReleaseKeystorePath)
  val resolvedReleaseStorePassword = keystoreProps.getProperty("storePassword")
    ?.takeIf { it.isNotBlank() }
    ?: System.getenv("STORE_PASSWORD")?.takeIf { it.isNotBlank() }
  val resolvedReleaseKeyAlias = keystoreProps.getProperty("keyAlias")
    ?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    ?: "upload"
  val resolvedReleaseKeyPassword = keystoreProps.getProperty("keyPassword")
    ?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
  val hasReleaseSigning = resolvedReleaseKeystoreFile.isFile &&
    !resolvedReleaseStorePassword.isNullOrBlank() &&
    !resolvedReleaseKeyPassword.isNullOrBlank()
  val localDebugKeystoreFile = file("${rootDir}/debug.keystore")

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      if (hasReleaseSigning) {
        storeFile = resolvedReleaseKeystoreFile
        storePassword = resolvedReleaseStorePassword
        keyAlias = resolvedReleaseKeyAlias
        keyPassword = resolvedReleaseKeyPassword
      }
    }
    create("debugConfig") {
      if (localDebugKeystoreFile.isFile) {
        storeFile = localDebugKeystoreFile
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }

  buildTypes {
    release {
      val enableReleaseMinify = providers.gradleProperty("jambazi.enableMinify")
        .map { it.toBoolean() }
        .orElse(true)
        .get()
      isCrunchPngs = false
      isMinifyEnabled = enableReleaseMinify
      isShrinkResources = enableReleaseMinify
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseSigning) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      if (localDebugKeystoreFile.isFile) {
        signingConfig = signingConfigs.getByName("debugConfig")
      }
    }
  }
  packaging {
    resources {
      excludes += setOf(
        "/META-INF/{AL2.0,LGPL2.1}",
        "META-INF/LICENSE*",
        "META-INF/NOTICE*",
        "DebugProbesKt.bin"
      )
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
  sourceSets {
    getByName("debug").assets.directories.add("$projectDir/schemas")
    getByName("test").assets.directories.add("$projectDir/schemas")
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
  arg("room.incremental", "true")
  arg("room.generateKotlin", "true")
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Unused Phase 2+ dependencies are commented out to keep Phase 1 lightweight and fast.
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
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // Phase 2: Local persistence (Room + SQLite WAL)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // Phase 5: Offline cryptography (Tink 1.16.0: AES-256-GCM, Ed25519, X25519, HKDF-SHA256, HPKE)
  implementation(libs.tink.android)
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
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.androidx.room.testing)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation("com.google.zxing:core:3.5.3")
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

// Standalone zero-knowledge JBRL relay server fat JAR (pure JVM, zero new plugins/dependencies).
tasks.register<org.gradle.jvm.tasks.Jar>("packageRelayServerJar") {
  group = "distribution"
  description = "Packages the standalone pure-JVM JamBazi zero-knowledge JBRL relay server fat JAR."
  dependsOn("compileReleaseKotlin")

  archiveFileName.set("jambazi-relay-server.jar")
  destinationDirectory.set(layout.buildDirectory.dir("libs"))
  duplicatesStrategy = DuplicatesStrategy.EXCLUDE

  val releaseClassesDir = layout.buildDirectory.dir(
    "intermediates/built_in_kotlinc/release/compileReleaseKotlin/classes"
  )
  from(releaseClassesDir) {
    include(
      "com/example/transport/relay/RelayProtocolCodec*.class",
      "com/example/transport/relay/RelayPacket*.class",
      "com/example/transport/relay/RelayProtocolException*.class",
      "com/example/transport/relay/RelayErrorCode*.class",
      "com/example/transport/relay/JamBaziRelayServer*.class",
      "com/example/transport/relay/RelayRoom*.class",
      "com/example/transport/relay/RelayServerStats*.class",
      "com/example/transport/PeerEndpointAddress*.class"
    )
  }

  val runtimeDeps = configurations.named("releaseRuntimeClasspath").map { cfg ->
    cfg.resolve().filter { jar ->
      val name = jar.name
      (name.startsWith("kotlin-stdlib-") || name.startsWith("kotlinx-coroutines-core-jvm-")) &&
        name.endsWith(".jar")
    }.map { zipTree(it) }
  }
  from(runtimeDeps) {
    exclude(
      "META-INF/*.SF",
      "META-INF/*.DSA",
      "META-INF/*.RSA",
      "META-INF/MANIFEST.MF",
      "DebugProbesKt.bin"
    )
  }

  manifest {
    attributes(
      "Main-Class" to "com.example.transport.relay.JamBaziRelayServerCliKt",
      "Implementation-Title" to "JamBazi Zero-Knowledge Relay Server",
      "Implementation-Version" to (android.defaultConfig.versionName ?: "1.5.0")
    )
  }
}
