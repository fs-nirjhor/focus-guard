package com.focusguard.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.focusguard.app.databinding.ActivityPermissionsBinding

/** Shown on first run (only if something's missing), and reachable again from Settings. */
class PermissionsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPermissionsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPermissionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnNotif.setOnClickListener {
            if (notificationsGranted(this)) return@setOnClickListener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        binding.btnAccessibility.setOnClickListener {
            if (accessibilityGranted(this)) return@setOnClickListener
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        binding.btnOverlay.setOnClickListener {
            if (Settings.canDrawOverlays(this)) return@setOnClickListener
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        binding.btnBattery.setOnClickListener {
            if (batteryExempt(this)) return@setOnClickListener
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        }
        binding.btnContinue.setOnClickListener {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
    }

    private fun refreshStatuses() {
        binding.btnNotif.text = if (notificationsGranted(this)) "Notifications: on" else "Allow notifications"
        binding.btnAccessibility.text = if (accessibilityGranted(this)) "Accessibility: on" else "Turn on accessibility access"
        binding.btnOverlay.text = if (Settings.canDrawOverlays(this)) "Display over apps: on" else "Allow display over other apps"
        binding.btnBattery.text = if (batteryExempt(this)) "Battery optimization: already exempt" else "Exempt Focus Guard from battery optimization"
    }

    companion object {
        fun notificationsGranted(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED

        fun accessibilityGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
            return enabled.contains(context.packageName)
        }

        fun batteryExempt(context: Context): Boolean {
            val pm = context.getSystemService(PowerManager::class.java)
            return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }

        /** Battery exemption is optional, so it's excluded from the "critical" check
         *  that decides whether to skip this screen entirely on app launch. */
        fun criticalGranted(context: Context): Boolean =
            notificationsGranted(context) && accessibilityGranted(context) && Settings.canDrawOverlays(context)
    }
}
