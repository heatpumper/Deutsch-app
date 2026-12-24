import java.security.KeyStore
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Signing: entweder aus keystore.properties (lokal) oder aus Umgebungsvariablen (CI).
// Wichtig: Immer denselben Keystore verwenden, sonst lassen sich Updates nicht installieren.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(propKey: String, envKey: String): String? =
    (keystoreProps.getProperty(propKey) ?: System.getenv(envKey))?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("storeFile", "DEUTSCHAPP_KEYSTORE_FILE")
val releaseStorePassword = signingValue("storePassword", "DEUTSCHAPP_KEYSTORE_PASSWORD")

/**
 * Erster Schlüssel in der Datei. So funktionieren auch .pfx/.p12-Dateien aus Windows (PowerShell),
 * deren Alias man nicht kennt. Das Dateiformat (JKS oder PKCS12) erkennt Java selbst.
 */
fun firstKeyAlias(file: File, password: String?): String? = runCatching {
    val ks = KeyStore.getInstance(file, password?.toCharArray())
    ks.aliases().toList().firstOrNull { ks.isKeyEntry(it) }
}.getOrNull()

// versionCode muss bei jedem Update steigen. In CI wird die Run-Nummer genutzt.
val ciVersionCode = System.getenv("DEUTSCHAPP_VERSION_CODE")?.toIntOrNull()

android {
    namespace = "com.heatpumper.deutschapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.heatpumper.deutschapp"
        minSdk = 26
        targetSdk = 35
        versionCode = ciVersionCode ?: 1
        versionName = "0.1.${ciVersionCode ?: 0}"
        // Download der jeweils neuesten signierten Version (GitHub-Release, siehe .github/workflows/android.yml)
        val repo = System.getenv("GITHUB_REPOSITORY") ?: "heatpumper/Deutsch-app"
        // Release-Seite statt direkter Datei: Browser starten Downloads, die eine andere App auslöst, oft nicht
        buildConfigField("String", "UPDATE_URL", "\"https://github.com/$repo/releases/latest\"")
    }

    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                val file = rootProject.file(releaseStoreFile)
                storeFile = file
                storePassword = releaseStorePassword
                // Alias und Schlüssel-Passwort sind optional: ohne Alias wird der erste Schlüssel genommen,
                // ohne Schlüssel-Passwort das Keystore-Passwort (bei PKCS12/.pfx immer identisch).
                keyAlias = signingValue("keyAlias", "DEUTSCHAPP_KEY_ALIAS") ?: firstKeyAlias(file, releaseStorePassword)
                keyPassword = signingValue("keyPassword", "DEUTSCHAPP_KEY_PASSWORD") ?: releaseStorePassword
                // Format aus dem Inhalt bestimmen (eine .pfx kann auch als release.jks vorliegen)
                storeType = runCatching { KeyStore.getInstance(file, releaseStorePassword?.toCharArray()).type }.getOrNull()
            }
        }
    }

    buildTypes {
        release {
            // R8: entfernt ungenutzten Code aus Compose & Co. und optimiert – macht das APK deutlich kleiner.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
