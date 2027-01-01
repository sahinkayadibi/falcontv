import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// =========================================================================
// YENI SURUM YAYINLAMAK ICIN SADECE BU SATIRI DEGISTIRIP PUSH EDIN.
// versionCode otomatik hesaplanir ve GitHub Actions imzali Release APK yayinlar.
// =========================================================================
val appVersionName = "9.61"

fun computeVersionCode(versionName: String): Int {
    val parts = versionName
        .trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
        .split('.')
        .mapNotNull { Regex("""\d+""").find(it)?.value?.toIntOrNull() }
    val major = parts.getOrElse(0) { 0 }
    val minor = parts.getOrElse(1) { 0 }
    val patch = parts.getOrElse(2) { 0 }
    return maxOf(6, major * 10_000 + minor * 100 + patch)
}

val appVersionCode = computeVersionCode(appVersionName)

val keystoreProperties = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.isFile) {
        propsFile.inputStream().use { load(it) }
    }
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.isFile) {
        localFile.inputStream().use { load(it) }
    }
}
val omdbApiKey = localProperties.getProperty("OMDB_API_KEY") ?: ""

fun signingProp(envName: String, propName: String): String? =
    System.getenv(envName)?.trim()?.takeIf { it.isNotEmpty() }
        ?: keystoreProperties.getProperty(propName)?.trim()?.takeIf { it.isNotEmpty() }

val releaseStorePath = signingProp("FALCON_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = signingProp("FALCON_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingProp("FALCON_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingProp("FALCON_KEY_PASSWORD", "keyPassword")
val releaseStoreFile = releaseStorePath?.let { path ->
    val direct = File(path)
    if (direct.isAbsolute) direct else rootProject.file(path)
}?.takeIf { it.isFile }
val hasReleaseSigning = releaseStoreFile != null &&
    !releaseStorePassword.isNullOrEmpty() &&
    !releaseKeyAlias.isNullOrEmpty() &&
    !releaseKeyPassword.isNullOrEmpty()

android {
    namespace = "com.example.falcontv"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.falcontv"
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "OMDB_API_KEY", "\"$omdbApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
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
}

tasks.register("printVersionInfo") {
    val vName = appVersionName
    val vCode = appVersionCode
    doLast {
        println("VERSION_NAME=$vName")
        println("VERSION_CODE=$vCode")
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.tv.foundation)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.work.runtime.ktx)

    // Media3 ExoPlayer
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.datasource.okhttp)

    // Network & Parsing
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.jsoup)

    // Image loading & dominant color extraction
    implementation(libs.coil.compose)
    implementation(libs.androidx.palette.ktx)

    // Security & AI
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("com.google.ai.client.generativeai:generativeai:0.9.0")
    

    // YouTube Player
    implementation(libs.youtube.player)

    testImplementation(libs.junit)
    testImplementation("io.mockk:mockk:1.13.8")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
