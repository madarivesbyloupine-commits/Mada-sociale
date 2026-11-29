package com.example.data.remote

import com.example.BuildConfig

object SupabaseConfig {
    private const val PLACEHOLDER_URL = "https://your-project.supabase.co"
    private const val PLACEHOLDER_KEY = "your_supabase_anon_key"

    val url: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            url != PLACEHOLDER_URL &&
            anonKey.isNotEmpty() &&
            anonKey != PLACEHOLDER_KEY
}
