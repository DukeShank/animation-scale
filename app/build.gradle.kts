import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "com.dukeshank.animationscale"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dukeshank.animationscale"
        minSdk = 30
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        create("release") {
            // The key lives in the keystore folder, which .gitignore keeps out of version control.
            storeFile = rootProject.file("keystore/animscale-release.jks")
            keyAlias = "animscale"
            // Passwords come from environment variables set only in the current PowerShell
            // window, so they are never stored in a file.
            storePassword = System.getenv("ANIMSCALE_KEYSTORE_PASSWORD")
            keyPassword = System.getenv("ANIMSCALE_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            // The app is tiny; code shrinking would only make it harder to inspect.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Google's Material design components (cards, button groups, top bar, dynamic colours) and
    // the AndroidX libraries they build on. Same versions as the Open Headunit build on this PC.
    // None of them can reach the network: the app has no INTERNET permission.
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("com.google.android.material:material:1.10.0")

    // JUnit 4 for the unit tests in app/src/test. They run on the PC (no phone needed) with
    // .\gradlew.bat :app:testDebugUnitTest and are not part of the APK.
    testImplementation("junit:junit:4.13.2")
}
