import java.util.Properties

plugins {
    id("com.android.application")
}

// Release signing values come from keystore.properties in the repo root
// (git-ignored, see keystore.properties.example) or from environment
// variables. Nothing secret is ever stored in this file.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key)?.takeIf { it.isNotBlank() } ?: System.getenv(env)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("storeFile", "DRIFT_STORE_FILE")

android {
    namespace = "com.sohammedialabs.drift"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sohammedialabs.drift"
        minSdk = 24
        targetSdk = 36
        // Play needs a higher versionCode for every upload.
        versionCode = 4
        versionName = "1.2.1"
    }

    signingConfigs {
        create("release") {
            if (releaseStoreFile != null) {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = signingValue("storePassword", "DRIFT_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "DRIFT_KEY_ALIAS") ?: "upload"
                keyPassword = signingValue("keyPassword", "DRIFT_KEY_PASSWORD")
                    ?: signingValue("storePassword", "DRIFT_STORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // The app is a few KB of Java around a WebView; shrinking adds
            // nothing and would need keep rules for the @JavascriptInterface bridge.
            isMinifyEnabled = false
            if (releaseStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn("Drift: no upload key configured, so the release build will be unsigned. See README.md.")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
