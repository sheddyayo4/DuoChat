# DuoChat — full stack

    DuoChat/
      backend/   FastAPI + SQLite (REST + WebSocket)
      app/src/main/java/com/example/duochat/   Android app (Kotlin + Jetpack Compose)

## 1. Run the backend (PC)
    cd backend
    python -m venv venv && source venv/bin/activate     # Windows: venv\Scripts\activate
    pip install -r requirements.txt
    uvicorn main:app --host 0.0.0.0 --port 8000 --reload
Docs/test page: http://localhost:8000/docs

OTP codes are printed in the server console, and returned to the app while DEV_MODE=1 (default).
For production: `DEV_MODE=0`, set `JWT_SECRET`, and put a real SMS provider inside `send_sms()` in main.py.

Quick test without the app:
    curl -X POST localhost:8000/auth/request-otp -H "Content-Type: application/json" -d '{"phone":"0712345678"}'

## 2. Android app
1. Copy `app/src/main/java/com/example/duochat/` into your project (rename the package if yours differs).
2. `app/build.gradle.kts` dependencies:

       implementation(platform("androidx.compose:compose-bom:2024.10.01"))
       implementation("androidx.compose.material3:material3")
       implementation("androidx.compose.material:material-icons-extended")
       implementation("androidx.activity:activity-compose:1.9.3")
       implementation("androidx.navigation:navigation-compose:2.8.4")
       implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
       implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
       implementation("com.squareup.retrofit2:retrofit:2.11.0")
       implementation("com.squareup.retrofit2:converter-gson:2.11.0")

3. `AndroidManifest.xml`:

       <uses-permission android:name="android.permission.INTERNET"/>
       <application ... android:usesCleartextTraffic="true">     <!-- dev only (http). Use https in production -->
         <activity ... android:windowSoftInputMode="adjustResize"> ... </activity>

4. `data/Config.kt` -> `BASE_URL`: emulator = `http://10.0.2.2:8000/`; real phone = `http://<PC-LAN-IP>:8000/` (same Wi-Fi).
5. Run the app on two emulators/phones, register two numbers, and chat.

## What works
Phone + OTP login (JWT), profile, live 1-to-1 chat over WebSocket with sent / delivered / read ticks,
chat list with unread counts, contacts search, 24h text statuses (with viewed state), call history log.

## Not built yet
Real voice/video calls (needs WebRTC), groups, photos/voice notes, push notifications (FCM),
real SMS sending, message encryption, offline cache (Room).
