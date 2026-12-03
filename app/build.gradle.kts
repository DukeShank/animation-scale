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
        versionCode = 3
        versionName = "1.2"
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

    buildFeatures {
        // BuildConfig.VERSION_NAME lets the About dialog show versionName from defaultConfig.
        buildConfig = true
    }

    buildTypes {
        release {
            // The app is tiny; code shrinking would only make it harder to inspect.
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    // Lint gate: app/lint-baseline.xml records the warnings that existed when the gate was set
    // up. :app:lintDebug fails on every warning that is not in that file. Run it before each push.
    lint {
        baseline = file("lint-baseline.xml")
        warningsAsErrors = true
        abortOnError = true
        // Newer library versions appear without any change in this project. Lint reports them,
        // but they do not fail the gate.
        informational += setOf(
            "GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable"
        )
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
    // the AndroidX libraries they build on. Current stable versions as of December 2026, except
    // core-ktx: 1.18 needs compileSdk 36.1, and 1.19 needs compileSdk 37 and Android Gradle
    // plugin 9.1. core-ktx moves up together with the build tools.
    // None of them can reach the network: the app has no INTERNET permission.
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("com.google.android.material:material:1.14.0")

    // JUnit 4 for the unit tests in app/src/test. They run on the PC (no phone needed) with
    // .\gradlew.bat :app:testDebugUnitTest and are not part of the APK.
    testImplementation("junit:junit:4.13.2")
}
