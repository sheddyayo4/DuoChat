# DuoChat (Jetpack Compose UI)

Copy `app/src/main/java/com/example/duochat/` into your Android Studio project
(change the package name if yours differs) and make MainActivity the launcher activity.

## app/build.gradle(.kts) dependencies
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.4")

## AndroidManifest.xml (inside <activity>)
    android:windowSoftInputMode="adjustResize"

## Status
UI + navigation with sample data. Next: real backend (Firebase Auth phone OTP + Firestore),
ViewModels, Room for offline messages.
