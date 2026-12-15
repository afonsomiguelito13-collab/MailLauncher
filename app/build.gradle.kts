plugins {
    id("com.android.application")
}

android {
    namespace = "com.maillauncher.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.maillauncher.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "0.5.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation("org.tukaani:xz:1.10")
}
