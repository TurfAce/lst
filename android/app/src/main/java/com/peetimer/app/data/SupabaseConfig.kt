package com.peetimer.app.data

object SupabaseConfig {
    var URL = ""
    var KEY = ""
    
    val isConfigured: Boolean
        get() = URL.isNotEmpty() && KEY.isNotEmpty() && !URL.contains("YOUR_PROJECT")

    // Group ID for sharing
    const val DEFAULT_GROUP_ID = "family_shared"
}
