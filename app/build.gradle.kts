plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.duochat"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.duochat"
        minSdk = 24
        targetSdk = 34          // 34 keeps adjustResize working for the keyboard
        versionCode = 1
        versionName = "1.0"
        val raw = (System.getenv("BACKEND_URL") ?: "").trim().ifEmpty { "https://duochat-fyoz.onrender.com/" }
        val url = if (raw.endsWith("/")) raw else "$raw/"
        buildConfigField("String", "BASE_URL", "\"$url\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
}
