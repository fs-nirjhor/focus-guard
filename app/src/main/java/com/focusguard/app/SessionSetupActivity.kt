package com.focusguard.app

import android.app.Activity
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.data.FocusSession
import com.focusguard.app.databinding.ActivitySessionSetupBinding
import com.focusguard.app.service.SessionScheduler
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

/** Used for both creating a new session and editing an existing one (pass EXTRA_SESSION_ID to edit). */
class SessionSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionSetupBinding
    private var selectedPackages: List<String> = emptyList()
    private var editingSessionId: Long = -1L
    private var scheduleHour = 9
    private var scheduleMinute = 0

    private val appPickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedPackages = result.data?.getStringArrayListExtra(AppSelectionActivity.EXTRA_RESULT) ?: emptyList()
            val stayIn = binding.radioModeStayIn.isChecked
            binding.btnChooseApps.text = if (stayIn)
                "Choose the app to stay in (${selectedPackages.size} selected)" else
                "Choose apps to watch (${selectedPackages.size} selected)"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivitySessionSetupBinding.inflate(layoutInflater)
            setContentView(binding.root)
            setupScreen()
        } catch (t: Throwable) {
            // Never let this screen force-close the app — show exactly what broke instead.
            android.util.Log.e("SessionSetupActivity", "Failed to open session setup", t)
            showErrorDialog("Couldn't open this screen", t) { finish() }
        }
    }

    /** Full, scrollable, selectable stack trace — a Toast truncates long messages and hides the real "Caused by" line. */
    private fun showErrorDialog(title: String, t: Throwable, onDismiss: (() -> Unit)? = null) {
        val scroll = android.widget.ScrollView(this)
        val text = android.widget.TextView(this).apply {
            setPadding(40, 24, 40, 24)
            setTextIsSelectable(true)
            textSize = 12f
            text = android.util.Log.getStackTraceString(t)
        }
        scroll.addView(text)
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton("OK") { _, _ -> onDismiss?.invoke() }
            .setCancelable(onDismiss == null)
            .show()
    }

    private fun setupScreen() {
        editingSessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        if (editingSessionId != -1L) {
            binding.txtTitle.text = "Edit focus session"
            binding.btnSave.text = "Save changes"
            loadForEdit(editingSessionId)
        }

        binding.radioSessionMode.setOnCheckedChangeListener { _, checkedId ->
            val stayIn = checkedId == binding.radioModeStayIn.id
            binding.txtStayInHint.visibility = if (stayIn) android.view.View.VISIBLE else android.view.View.GONE
            binding.btnChooseApps.text = if (stayIn)
                "Choose the app to stay in (${selectedPackages.size} selected)" else
                "Choose apps to watch (${selectedPackages.size} selected)"
        }

        binding.checkSchedule.setOnCheckedChangeListener { _, checked ->
            binding.btnPickTime.visibility = if (checked) android.view.View.VISIBLE else android.view.View.GONE
            binding.txtScheduleNote.visibility = if (checked) android.view.View.VISIBLE else android.view.View.GONE
        }

        binding.btnPickTime.setOnClickListener {
            TimePickerDialog(this, { _, hour, minute ->
                scheduleHour = hour
                scheduleMinute = minute
                binding.btnPickTime.text = "Set time — ${formatClock(hour, minute)}"
            }, scheduleHour, scheduleMinute, false).show()
        }

        binding.btnChooseApps.setOnClickListener {
            val intent = Intent(this, AppSelectionActivity::class.java)
                .putStringArrayListExtra(AppSelectionActivity.EXTRA_PRESELECTED, ArrayList(selectedPackages))
            appPickerLauncher.launch(intent)
        }

        binding.btnSave.setOnClickListener {
            try {
                saveSession()
            } catch (t: Throwable) {
                android.util.Log.e("SessionSetupActivity", "Failed to save session", t)
                showErrorDialog("Couldn't save", t)
            }
        }
    }

    private fun loadForEdit(id: Long) {
        lifecycleScope.launch {
            val db = AppDatabase.get(this@SessionSetupActivity)
            val session = db.sessionDao().getSession(id) ?: return@launch
            binding.inputName.setText(session.name)
            binding.inputDuration.setText(session.durationMinutes.toString())
            binding.inputReminderInterval.setText(session.reminderIntervalMinutes.toString())
            binding.checkRepeat.isChecked = session.repeatReminder

            val stayIn = session.sessionMode == "STAY_IN"
            binding.radioModeStayIn.isChecked = stayIn
            binding.radioModeBlock.isChecked = !stayIn
            binding.txtStayInHint.visibility = if (stayIn) android.view.View.VISIBLE else android.view.View.GONE

            val types = session.alertTypes.split(",")
            binding.checkNotification.isChecked = types.contains("NOTIFICATION")
            binding.checkSound.isChecked = types.contains("SOUND")
            binding.checkVibration.isChecked = types.contains("VIBRATION")
            binding.checkFullScreen.isChecked = types.contains("FULL_SCREEN")

            binding.checkSchedule.isChecked = session.scheduleEnabled
            scheduleHour = session.scheduleHour
            scheduleMinute = session.scheduleMinute
            binding.btnPickTime.text = "Set time — ${formatClock(scheduleHour, scheduleMinute)}"
            binding.btnPickTime.visibility = if (session.scheduleEnabled) android.view.View.VISIBLE else android.view.View.GONE
            binding.txtScheduleNote.visibility = binding.btnPickTime.visibility

            selectedPackages = session.targetPackages.split(",").filter { it.isNotBlank() }
            binding.btnChooseApps.text = if (stayIn)
                "Choose the app to stay in (${selectedPackages.size} selected)" else
                "Choose apps to watch (${selectedPackages.size} selected)"
        }
    }

    private fun formatClock(hour: Int, minute: Int): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        return java.text.SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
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

        val alertTypes = mutableListOf<String>()
        if (binding.checkNotification.isChecked) alertTypes.add("NOTIFICATION")
        if (binding.checkSound.isChecked) alertTypes.add("SOUND")
        if (binding.checkVibration.isChecked) alertTypes.add("VIBRATION")
        if (binding.checkFullScreen.isChecked) alertTypes.add("FULL_SCREEN")
        if (alertTypes.isEmpty()) alertTypes.add("NOTIFICATION")

        val scheduleEnabled = binding.checkSchedule.isChecked

        lifecycleScope.launch {
            val db = AppDatabase.get(this@SessionSetupActivity)
            val session = FocusSession(
                id = if (editingSessionId != -1L) editingSessionId else 0,
                name = name,
                sessionMode = if (binding.radioModeStayIn.isChecked) "STAY_IN" else "BLOCK",
                durationMinutes = duration,
                reminderIntervalMinutes = reminderInterval,
                repeatReminder = binding.checkRepeat.isChecked,
                alertTypes = alertTypes.joinToString(","),
                targetPackages = selectedPackages.joinToString(","),
                scheduleEnabled = scheduleEnabled,
                scheduleHour = scheduleHour,
                scheduleMinute = scheduleMinute
            )
            val id = if (editingSessionId != -1L) {
                db.sessionDao().updateSession(session)
                editingSessionId
            } else {
                db.sessionDao().insertSession(session)
            }

            if (scheduleEnabled) {
                SessionScheduler.schedule(this@SessionSetupActivity, id, scheduleHour, scheduleMinute)
            } else {
                SessionScheduler.cancel(this@SessionSetupActivity, id)
            }
            finish()
        }
    }

    companion object {
        const val EXTRA_SESSION_ID = "extra_session_id"
    }
}
