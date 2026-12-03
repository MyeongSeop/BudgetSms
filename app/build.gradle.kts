import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.budgetbook.sms"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.budgetbook.sms"
        minSdk = 33
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// No AndroidX: plain platform APIs only, so there's nothing to keep updated.
dependencies {
    testImplementation("junit:junit:4.13.2")
}
