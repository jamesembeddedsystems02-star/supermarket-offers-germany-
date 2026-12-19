plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Upload-key signing for Google Play. CI provides these from repository secrets
// (see play-store/PUBLISHING.md). Without them, release builds fall back to the
// debug key so the APK still installs for sideloading.
val uploadKeystore: String? = System.getenv("UPLOAD_KEYSTORE_FILE")
val hasUploadKey = !uploadKeystore.isNullOrBlank() && file(uploadKeystore).exists()

android {
    namespace = "com.jamesgarapati.supermarketoffers"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jamesgarapati.supermarketoffers"
        minSdk = 26
        targetSdk = 36
        // Google Play needs a higher versionCode for every upload; CI passes the run number.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = "0.3.0"
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = file(uploadKeystore!!)
                storePassword = System.getenv("UPLOAD_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("UPLOAD_KEY_ALIAS")
                keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (hasUploadKey) signingConfigs.getByName("upload")
            else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
