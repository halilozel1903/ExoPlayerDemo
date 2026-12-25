buildscript {
    dependencies {
        // The Android Gradle Plugin has Kotlin built in. This picks a newer version of it.
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
}
