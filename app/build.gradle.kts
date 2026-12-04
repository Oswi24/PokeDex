plugins {
    id("com.android.application")
}

android {
    namespace = "mx.edu.tesoem.pokedex"
    compileSdk = 35

    defaultConfig {
        applicationId = "mx.edu.tesoem.pokedex"
        minSdk = 31          // Material You (color dinámico) requiere Android 12 (API 31)
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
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
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity:1.9.3")
    implementation("androidx.core:core:1.15.0")
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
}
