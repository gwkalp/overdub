package com.overdub.app.data

import android.content.SharedPreferences

class Settings(private val prefs: SharedPreferences) {
    var btMode: Boolean
        get() = prefs.getBoolean("btMode", false)
        set(v) = prefs.edit().putBoolean("btMode", v).apply()
    var btLatencyMs: Int
        get() = prefs.getInt("btLatencyMs", 200)
        set(v) = prefs.edit().putInt("btLatencyMs", v.coerceIn(0, 500)).apply()
    var wiredLatencyMs: Int
        get() = prefs.getInt("wiredLatencyMs", 0)
        set(v) = prefs.edit().putInt("wiredLatencyMs", v.coerceIn(0, 500)).apply()

    var currentProject: String?
        get() = prefs.getString("currentProject", null)
        set(v) = prefs.edit().putString("currentProject", v).apply()

    val activeLatencyMs: Int get() = if (btMode) btLatencyMs else wiredLatencyMs

    fun setActiveLatency(ms: Int) {
        if (btMode) btLatencyMs = ms else wiredLatencyMs = ms
    }
}
