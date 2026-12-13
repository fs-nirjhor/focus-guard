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
            val minutes = binding.inputMinutes.text.toString().toIntOrNull()
            if (minutes == null || minutes <= 0) {
                android.widget.Toast.makeText(this, "Enter a valid number of minutes", android.widget.Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            FocusTimerService.start(this, targetPackage, minutes)
            finish()
        }

        binding.btnCancel.setOnClickListener {
            // Send the user back to the home screen instead of into the blocked app.
            val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            startActivity(homeIntent)
            finish()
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
