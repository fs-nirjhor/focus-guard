package com.focusguard.app.data

import android.content.Context

/** The device's single local profile: just a display name, no password, no login screen. */
object ProfileManager {
    private const val PREFS = "focus_guard_profile"
    private const val KEY_NAME = "display_name"
    private const val KEY_THEME = "theme_mode" // "light" | "dark" | "system"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasName(context: Context): Boolean = !prefs(context).getString(KEY_NAME, null).isNullOrBlank()

    fun getName(context: Context): String = prefs(context).getString(KEY_NAME, null) ?: "Friend"

    /** Setting the name again (e.g. after import) is only ever done explicitly by the user —
     *  importing a backup file never calls this, so the name survives an import untouched. */
    fun setName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_NAME, name.trim()).apply()
    }

    fun getThemeMode(context: Context): String = prefs(context).getString(KEY_THEME, "system") ?: "system"

    fun setThemeMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_THEME, mode).apply()
    }

    // ---- Countdown overlay (top bar / island) ----
    private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
    private const val KEY_OVERLAY_STYLE = "overlay_style" // "TOPBAR" | "ISLAND"

    fun getOverlayEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_OVERLAY_ENABLED, true)

    fun setOverlayEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_OVERLAY_ENABLED, enabled).apply()
    }

    fun getOverlayStyle(context: Context): String = prefs(context).getString(KEY_OVERLAY_STYLE, "ISLAND") ?: "ISLAND"

    fun setOverlayStyle(context: Context, style: String) {
        prefs(context).edit().putString(KEY_OVERLAY_STYLE, style).apply()
    }
}
