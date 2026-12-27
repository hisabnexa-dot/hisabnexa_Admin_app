package com.example.core.config

import com.example.BuildConfig

object SupabaseConfig {
    val url: String
        get() = BuildConfig.SUPABASE_URL
            .trim()
            .trim('"', '\'')
            .trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY
            .trim()
            .trim('"', '\'')
            .removePrefix("Bearer ")
            .replace(Regex("[\\r\\n\\t ]+"), "")

    val isConfigured: Boolean
        get() = url.startsWith("https://") &&
            !url.contains("YOUR_SUPABASE_URL", ignoreCase = true) &&
            anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)
}
