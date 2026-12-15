package com.focusguard.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.focusguard.app.databinding.ActivityTimeLimitOverlayBinding
import com.focusguard.app.service.FocusTimerService

/**
 * Shown by the Accessibility Service right when the user opens an app that
 * is on their active session's watch list. Nothing happens automatically —
 * the user must type a number of minutes and tap Start for a timer to run.
 */
class TimeLimitOverlayActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTimeLimitOverlayBinding
    private lateinit var targetPackage: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTimeLimitOverlayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        targetPackage = intent.getStringExtra(EXTRA_PACKAGE) ?: run { finish(); return }
        binding.txtAppName.text = appLabel(targetPackage)

        binding.btnStart.setOnClickListener {
            val seconds = parseDurationToSeconds(binding.inputMinutes.text.toString())
            if (seconds == null || seconds <= 0) {
                android.widget.Toast.makeText(this, "Enter a valid time, e.g. 5 or 1:30", android.widget.Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            FocusTimerService.start(this, targetPackage, seconds)
            finish()
        }

        binding.btnCancel.setOnClickListener {
            // Send the user back to the home screen instead of into the blocked app.
            val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            startActivity(homeIntent)
            finish()
        }
    }

    /** "5" -> 300s (5 min). "1:30" -> 90s (1 min 30 sec). Returns null if unparseable. */
    private fun parseDurationToSeconds(input: String): Int? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null
        return if (trimmed.contains(":")) {
            val parts = trimmed.split(":")
            if (parts.size != 2) return null
            val mins = parts[0].toIntOrNull() ?: return null
            val secs = parts[1].toIntOrNull() ?: return null
            if (secs !in 0..59) return null
            mins * 60 + secs
        } else {
            val mins = trimmed.toIntOrNull() ?: return null
            mins * 60
        }
    }

    private fun appLabel(pkg: String): String = try {
        val pm: PackageManager = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
    }
}
