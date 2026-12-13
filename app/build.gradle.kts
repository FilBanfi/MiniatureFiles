plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.miniature.files"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.miniature.files"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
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
    // Zero dependencies. Pure Android framework APIs (android.*) only.
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
