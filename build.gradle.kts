// Build tools. The versions match the Open Headunit build on this PC, so Gradle can reuse
// what it has already downloaded instead of fetching new versions.
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.13.2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}
