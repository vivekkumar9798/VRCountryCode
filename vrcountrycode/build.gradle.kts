plugins {
    alias(libs.plugins.android.library)
}

description = "VRCountryCode: all modules (core, views, compose and hint)"

android {
    namespace = "com.vr.countrycode"
    resourcePrefix = "vrcc_"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

apply(from = rootProject.file("gradle/vrcc-publish.gradle.kts"))

dependencies {
    api(project(":vrcountrycode-core"))
    api(project(":vrcountrycode-views"))
    api(project(":vrcountrycode-compose"))
    api(project(":vrcountrycode-hint"))
}
