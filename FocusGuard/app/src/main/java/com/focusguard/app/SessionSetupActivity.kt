package com.focusguard.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.data.AccountManager
import com.focusguard.app.data.FocusSession
import com.focusguard.app.databinding.ActivitySessionSetupBinding
import kotlinx.coroutines.launch

class SessionSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionSetupBinding
    private var selectedPackages: List<String> = emptyList()

    private val appPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedPackages = result.data?.getStringArrayListExtra(AppSelectionActivity.EXTRA_RESULT) ?: emptyList()
            binding.btnChooseApps.text = "Choose apps to watch (${selectedPackages.size} selected)"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySessionSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnChooseApps.setOnClickListener {
            val intent = Intent(this, AppSelectionActivity::class.java)
                .putStringArrayListExtra(AppSelectionActivity.EXTRA_PRESELECTED, ArrayList(selectedPackages))
            appPickerLauncher.launch(intent)
        }

        binding.btnSave.setOnClickListener { saveSession() }
    }

    private fun saveSession() {
        val name = binding.inputName.text.toString().trim()
        val duration = binding.inputDuration.text.toString().toIntOrNull()
        val reminderInterval = binding.inputReminderInterval.text.toString().toIntOrNull()

        if (name.isBlank() || duration == null || reminderInterval == null) {
            android.widget.Toast.makeText(this, "Please fill in all fields", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedPackages.isEmpty()) {
            android.widget.Toast.makeText(this, "Pick at least one app to watch", android.widget.Toast.LENGTH_SHORT).show()
            return
        }

        val alertType = when {
            binding.radioSound.isChecked -> "SOUND"
            binding.radioVibration.isChecked -> "VIBRATION"
            binding.radioFullScreen.isChecked -> "FULL_SCREEN"
            else -> "NOTIFICATION"
        }

        lifecycleScope.launch {
            val db = AccountManager.currentDatabase(this@SessionSetupActivity) ?: return@launch
            db.sessionDao().insertSession(
                FocusSession(
                    name = name,
                    durationMinutes = duration,
                    reminderIntervalMinutes = reminderInterval,
                    repeatReminder = binding.checkRepeat.isChecked,
                    alertType = alertType,
                    targetPackages = selectedPackages.joinToString(",")
                )
            )
            db.close()
            finish()
        }
    }
}
