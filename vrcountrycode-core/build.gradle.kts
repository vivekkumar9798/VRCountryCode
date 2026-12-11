plugins {
    alias(libs.plugins.android.library)
}

description = "VRCountryCode core: country data, phone number validation and formatting"

android {
    namespace = "com.vr.countrycode.core"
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
apply(from = rootProject.file("gradle/vrcc-api.gradle.kts"))

dependencies {
    api(libs.libphonenumber.android)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
