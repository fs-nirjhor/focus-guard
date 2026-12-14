package com.focusguard.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.focusguard.app.data.ProfileManager

class FocusGuardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        applyStoredTheme(this)
    }

    companion object {
        fun applyStoredTheme(context: android.content.Context) {
            val mode = when (ProfileManager.getThemeMode(context)) {
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            AppCompatDelegate.setDefaultNightMode(mode)
        }
    }
}
