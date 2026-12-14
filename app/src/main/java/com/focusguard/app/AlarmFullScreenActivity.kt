package com.focusguard.app

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.focusguard.app.databinding.ActivityAlarmFullscreenBinding

/** The "full-screen alarm" alert option — shows over the lock screen if needed. */
class AlarmFullScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val binding = ActivityAlarmFullscreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.txtAppLabel.text = intent.getStringExtra(EXTRA_APP_LABEL) ?: ""
        binding.btnDismiss.setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_APP_LABEL = "extra_app_label"
    }
}
