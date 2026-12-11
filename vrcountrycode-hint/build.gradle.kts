plugins {
    alias(libs.plugins.android.library)
}

description = "VRCountryCode hint: Google Phone Number Hint support"

android {
    namespace = "com.vr.countrycode.hint"
    resourcePrefix = "vrcc_"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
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
apply(from = rootProject.file("gradle/vrcc-api.gradle.kts"))

dependencies {
    implementation(project(":vrcountrycode-core"))
    implementation(libs.play.services.auth)
}
