package com.example.duochat.data

import com.example.duochat.BuildConfig

object Config {
    // Set at build time (GitHub Actions input "backend_url"). Default = Android emulator -> PC.
    val BASE_URL: String = BuildConfig.BASE_URL
}
