plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.smartcart"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.smartcart"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    // ML Kit Barcode scanning
    implementation("com.google.mlkit:barcode-scanning:17.0.3")

    // CameraX dependencies
    implementation ("androidx.camera:camera-core:1.1.0")
    implementation ("androidx.camera:camera-camera2:1.1.0")
    implementation ("androidx.camera:camera-lifecycle:1.1.0")
    implementation ("androidx.camera:camera-view:1.0.0-alpha31")

    implementation ("com.google.android.material:material:1.9.0") // latest stable Material library, includes Material3 support

}
