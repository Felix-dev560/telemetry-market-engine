plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.felix.telemetry"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.felix.telemetry"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "0.3.0"
        buildConfigField("String", "API_BASE", "\"https://telemetrymarketengine.vercel.app\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.work:work-runtime:2.9.0")
}
