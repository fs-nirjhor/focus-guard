package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.focusguard.app.data.AccountManager
import com.focusguard.app.data.FocusSession
import com.focusguard.app.databinding.ActivityDashboardBinding
import com.focusguard.app.service.FocusTimerService
import com.focusguard.app.ui.SessionAdapter
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private lateinit var adapter: SessionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val username = AccountManager.currentUser(this)
        if (username == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        binding.txtWelcome.text = "Hi, $username"

        adapter = SessionAdapter(
            mutableListOf(),
            onActivate = ::activateSession,
            onDelete = ::deleteSession
        )
        binding.recyclerSessions.layoutManager = LinearLayoutManager(this)
        binding.recyclerSessions.adapter = adapter

        binding.btnGrantAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnNewSession.setOnClickListener {
            startActivity(Intent(this, SessionSetupActivity::class.java))
        }

        binding.btnBackup.setOnClickListener {
            startActivity(Intent(this, BackupActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            FocusTimerService.setSessionActive(this, false)
            AccountManager.logout(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionBanner()
        loadSessions()
        loadExtraRequestSummary()
    }

    private fun updatePermissionBanner() {
        val enabledServices = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        val isEnabled = enabledServices.contains(packageName)
        binding.txtPermissionStatus.text = if (isEnabled)
            "Accessibility permission: on" else
            "Accessibility permission is off — sessions can't block apps until it's on"
        binding.btnGrantAccessibility.visibility = if (isEnabled) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun loadSessions() {
        lifecycleScope.launch {
            val db = AccountManager.currentDatabase(this@DashboardActivity) ?: return@launch
            val sessions = db.sessionDao().getAllSessions()
            db.close()
            adapter.submit(sessions)
        }
    }

    private fun loadExtraRequestSummary() {
        lifecycleScope.launch {
            val db = AccountManager.currentDatabase(this@DashboardActivity) ?: return@launch
            val recent = db.usageDao().recentExtraTimeRequests()
            db.close()
            binding.txtExtraRequests.text = "Extra-time requests (recent): ${recent.size}"
        }
    }

    private fun activateSession(session: FocusSession) {
        val packages = session.targetPackages.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        FocusTimerService.setTargetPackages(this, packages)
        FocusTimerService.setSessionActive(this, true)
        android.widget.Toast.makeText(this, "\"${session.name}\" is now active", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun deleteSession(session: FocusSession) {
        lifecycleScope.launch {
            val db = AccountManager.currentDatabase(this@DashboardActivity) ?: return@launch
            db.sessionDao().deleteSession(session)
            db.close()
            loadSessions()
        }
    }
}
