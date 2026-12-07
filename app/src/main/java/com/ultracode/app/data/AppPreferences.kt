package com.ultracode.app.data

import android.content.Context

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("ultra_settings", Context.MODE_PRIVATE)

    var animationsEnabled: Boolean
        get() = prefs.getBoolean("animations", true)
        set(value) = prefs.edit().putBoolean("animations", value).apply()

    var keepSessionsAlive: Boolean
        get() = prefs.getBoolean("keep_alive", true)
        set(value) = prefs.edit().putBoolean("keep_alive", value).apply()

    var terminalFontSize: Int
        get() = prefs.getInt("terminal_font", 13)
        set(value) = prefs.edit().putInt("terminal_font", value.coerceIn(10, 22)).apply()
}
