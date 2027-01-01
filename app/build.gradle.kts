import java.util.Properties
import java.net.URI

plugins {
  alias(libs.plugins.android.application)
  id("org.jetbrains.kotlin.plugin.serialization") version "2.2.10"
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.google.services) apply false
}

// CI and offline demo builds can run without the optional Firebase push configuration.
if (file("google-services.json").isFile) {
  pluginManager.apply("com.google.gms.google-services")
}

// Deliberately do not load .env: it may contain server secrets from legacy integrations.
val supabaseLocal = Properties().apply {
  rootProject.file("supabase.local.properties").takeIf { it.isFile }?.inputStream()?.use(::load)
}
val offlineReview = providers.gradleProperty("revenexOfflineReview").orNull == "true"
val localAcceptance = providers.gradleProperty("revenexLocalAcceptance").orNull == "true"
check(!(offlineReview && localAcceptance)) { "Choose the offline or local acceptance Review build." }
val localAcceptanceKey = if (localAcceptance) {
  providers.environmentVariable("REVENEX_LOCAL_SUPABASE_PUBLISHABLE_KEY").orNull.orEmpty().also { key ->
    check(key.startsWith("sb_publishable_") && key.length > 20 && key.none(Char::isWhitespace)) {
      "Set REVENEX_LOCAL_SUPABASE_PUBLISHABLE_KEY to the local stack's public key."
    }
  }
} else ""
fun publicConfig(name: String): String = supabaseLocal.getProperty(name, "").trim()
check(supabaseLocal.stringPropertyNames().all { it in setOf("SUPABASE_URL", "SUPABASE_PUBLISHABLE_KEY") }) {
  "supabase.local.properties must contain only the two public Supabase configuration values."
}
check(publicConfig("SUPABASE_PUBLISHABLE_KEY").let { it.isBlank() || (it.startsWith("sb_publishable_") && it.none(Char::isWhitespace)) }) {
  "Only an sb_publishable_ key is allowed in Android configuration."
}
check(publicConfig("SUPABASE_URL").let { value -> value.isBlank() || runCatching {
  val uri=URI(value)
  uri.scheme=="https" && !uri.host.isNullOrBlank() && uri.userInfo==null && uri.rawQuery==null && uri.rawFragment==null
}.getOrDefault(false) }) { "SUPABASE_URL must be a public HTTPS project URL, without credentials or query parameters." }
fun javaLiteral(value: String) = "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "").replace("\r", "") + "\""

android {
  if (providers.gradleProperty("revenexReviewDeviceTests").orNull == "true") {
    check(offlineReview) { "Review device tests require -PrevenexOfflineReview=true." }
    testBuildType = "review"
  }

  // Kotlin namespace (R, BuildConfig, source packages) intentionally stays com.example.
  // The installed identity changed from com.example to com.revenex.erp on 10 Dec 2026.
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.revenex.erp"
    minSdk = 24
    targetSdk = 36
    versionCode = 7
    versionName = "1.1.5"
    buildConfigField("String", "SUPABASE_URL", javaLiteral(publicConfig("SUPABASE_URL")))
    buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", javaLiteral(publicConfig("SUPABASE_PUBLISHABLE_KEY")))
    buildConfigField("boolean", "LOCAL_ACCEPTANCE", "false")
    buildConfigField("String", "LOCAL_ACCEPTANCE_ENDPOINT", "\"\"")
    // Public checkout IDs come from the authenticated payment server; this empty field preserves API compatibility.
    buildConfigField("String", "RAZORPAY_KEY_ID", "\"\"")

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
  }

  buildTypes {
    getByName("debug") {
      buildConfigField("String", "LOCAL_ACCEPTANCE_ENDPOINT", javaLiteral("http://127.0.0.1:54321"))
    }
    // Optional side-by-side delivery: installs as com.revenex.erp.review next to com.revenex.erp.
    create("review") {
      initWith(getByName("debug"))
      applicationIdSuffix = if (localAcceptance) ".acceptance" else ".review"
      versionNameSuffix = if (localAcceptance) "-acceptance" else "-review"
      signingConfig = signingConfigs.getByName("debug")
      matchingFallbacks += listOf("debug")
      // Keeps a dedicated physical-device build independent of local cloud settings.
      if (offlineReview) {
        buildConfigField("String", "SUPABASE_URL", javaLiteral(""))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", javaLiteral(""))
      }
      if (localAcceptance) {
        buildConfigField("String", "SUPABASE_URL", javaLiteral("http://127.0.0.1:54321"))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", javaLiteral(localAcceptanceKey))
        buildConfigField("boolean", "LOCAL_ACCEPTANCE", "true")
      }
    }
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
  }
  if (offlineReview) {
    sourceSets.getByName("review").manifest.srcFile("src/offlineReview/AndroidManifest.xml")
  }
  if (localAcceptance) {
    sourceSets.getByName("review").res.srcDir("src/localAcceptance/res")
  }
  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Custom Review variants do not get JVM tests by default with this AGP version.
// Opt in for cloud adapter acceptance; the offline Review remains a separate build.
androidComponents {
  beforeVariants(selector().withBuildType("review")) { variant ->
    if (providers.gradleProperty("revenexReviewUnitTests").orNull == "true") {
      variant.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
  }
}

// Keep large native test files off system TEMP. The shared Gradle artifact cache
// also avoids Robolectric's Android 16 native-loader bug with spaces in jar paths.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
  val reviewUnitTests = providers.gradleProperty("revenexReviewUnitTests").orNull == "true"
  if (name == "testDebugUnitTest" || (name == "testReviewUnitTest" && reviewUnitTests)) {
    // Keep Compose and Robolectric process state from leaking between test classes.
    forkEvery = 1
    maxParallelForks = 1
  }
  val testTemp = layout.buildDirectory.dir("tmp/$name/robolectric").get().asFile
  val testArtifacts = gradle.gradleUserHomeDir.resolve("caches/robolectric-m2")
  systemProperty("java.io.tmpdir", testTemp.absolutePath)
  systemProperty("maven.repo.local", testArtifacts.absolutePath)
  doFirst {
    check(testTemp.mkdirs() || testTemp.isDirectory)
    check(testArtifacts.mkdirs() || testArtifacts.isDirectory)
  }
}

dependencies {
  coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
  implementation(platform("io.github.jan-tennert.supabase:bom:3.2.3"))
  implementation("io.github.jan-tennert.supabase:auth-kt")
  implementation("com.google.zxing:core:3.5.3")
  implementation("io.github.jan-tennert.supabase:postgrest-kt")
  implementation("io.github.jan-tennert.supabase:storage-kt")
  implementation("io.github.jan-tennert.supabase:realtime-kt")
  implementation("io.github.jan-tennert.supabase:functions-kt")
  implementation("io.ktor:ktor-client-okhttp:3.2.3")
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation("androidx.core:core-splashscreen:1.2.0")
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.converter.moshi)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  implementation(libs.firebase.messaging)
  implementation(libs.kotlinx.coroutines.play.services)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  if (providers.gradleProperty("revenexReviewUnitTests").orNull == "true") {
    "reviewImplementation"(libs.androidx.compose.ui.test.manifest)
  }
  // Razorpay checkout (TEST MODE integration). 1.6.39 is pinned because newer
  // Razorpay artifacts (1.6.4x + standard-core) declare the same `com.razorpay`
  // namespace, which AGP 9's unique-namespace check rejects during manifest merge.
  // 1.6.39 exposes the identical checkout API (Checkout, PaymentResultWithDataListener).
  implementation("com.razorpay:checkout:1.6.39")
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

// Device push is the only Firebase product the app may use. Retired backends (Auth,
// Firestore, Realtime Database, Functions, Storage) must stay off the classpath.
abstract class VerifyFirebaseDependencies : DefaultTask() {
  @get:Input
  abstract val runtimeModules: ListProperty<String>

  @TaskAction
  fun verify() {
    val retiredNames = setOf("firebase-auth", "firebase-firestore", "firebase-database", "firebase-functions", "firebase-storage")
    val modules = runtimeModules.get()
    val retired = modules.filter { it in retiredNames }
    check(retired.isEmpty()) { "Retired Firebase backends must remain absent: $retired" }
    check("firebase-messaging" in modules) {
      "firebase-messaging must be present for device push."
    }
  }
}

tasks.register<VerifyFirebaseDependencies>("verifyNoFirebaseDependencies") {
  for (name in listOf("debugRuntimeClasspath", "reviewRuntimeClasspath")) {
    val artifacts = configurations.getByName(name).incoming.artifacts.resolvedArtifacts
    runtimeModules.addAll(artifacts.map { resolved ->
      resolved.mapNotNull { it.id.componentIdentifier as? org.gradle.api.artifacts.component.ModuleComponentIdentifier }
        .filter { it.group == "com.google.firebase" }
        .map { it.module }
        .sorted()
    })
  }
}
