plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.evu.workout"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.evu.Workout"
        minSdk = 33
        targetSdk = 37
        versionCode = 8
        versionName = "1.5.16"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}