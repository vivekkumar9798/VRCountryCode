plugins {
    alias(libs.plugins.android.library)
}

description = "VRCountryCode views: VRCountryCodePicker and VRPhoneInputLayout for XML layouts"

android {
    namespace = "com.vr.countrycode.views"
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

    buildFeatures {
        viewBinding = true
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
    api(project(":vrcountrycode-core"))
    api(libs.material)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
