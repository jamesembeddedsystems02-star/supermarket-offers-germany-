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
        versionName = "1.0.0"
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
            // R8: shrink, optimise and obfuscate code; drop unused resources.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        // Dependency-version nags are handled by Dependabot, not the build.
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
        htmlReport = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Real org.json for JVM unit tests (Android's copy is only a stub there).
    testImplementation("org.json:json:20261213")
}
