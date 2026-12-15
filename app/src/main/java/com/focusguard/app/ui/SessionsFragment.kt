package com.focusguard.app.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.focusguard.app.SessionSetupActivity
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.data.FocusSession
import com.focusguard.app.data.ProfileManager
import com.focusguard.app.databinding.FragmentSessionsBinding
import com.focusguard.app.service.FocusTimerService
import com.focusguard.app.service.SessionActivator
import com.focusguard.app.service.SessionScheduler
import kotlinx.coroutines.launch

class SessionsFragment : Fragment() {

    private var _binding: FragmentSessionsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SessionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSessionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.txtWelcome.text = "Hi, ${ProfileManager.getName(requireContext())}"

        adapter = SessionAdapter(
            mutableListOf(),
            onActivate = ::activateSession,
            onPause = { FocusTimerService.pause(requireContext()); refreshList() },
            onResume = { FocusTimerService.resume(requireContext()); refreshList() },
            onEdit = ::editSession,
            onDelete = ::deleteSession
        )
        binding.recyclerSessions.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerSessions.adapter = adapter

        binding.btnNewSession.setOnClickListener {
            try {
                startActivity(Intent(requireContext(), SessionSetupActivity::class.java))
            } catch (t: Throwable) {
                android.util.Log.e("SessionsFragment", "Failed to open New Session screen", t)
                android.widget.Toast.makeText(
                    requireContext(), "Couldn't open: ${t.javaClass.simpleName} — ${t.message}", android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updatePermissionBanner()
        refreshList()
        loadExtraRequestSummary()
    }

    private fun updatePermissionBanner() {
        val enabledServices = Settings.Secure.getString(
            requireContext().contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: ""
        val isEnabled = enabledServices.contains(requireContext().packageName)
        binding.txtPermissionStatus.text = if (isEnabled)
            "" else "Accessibility permission is off — go to Settings tab to turn it on"
    }

    private fun refreshList() {
        lifecycleScope.launch {
            val db = AppDatabase.get(requireContext())
            val sessions = db.sessionDao().getAllSessions()
            adapter.submit(sessions)
        }
    }

    private fun loadExtraRequestSummary() {
        lifecycleScope.launch {
            val db = AppDatabase.get(requireContext())
            val recent = db.usageDao().recentExtraTimeRequests()
            binding.txtExtraRequests.text = "Extra-time requests (recent): ${recent.size}"
        }
    }

    private fun activateSession(session: FocusSession) {
        SessionActivator.activate(requireContext(), session)
        android.widget.Toast.makeText(requireContext(), "\"${session.name}\" is now active", android.widget.Toast.LENGTH_SHORT).show()
        refreshList()
    }

    private fun editSession(session: FocusSession) {
        val intent = Intent(requireContext(), SessionSetupActivity::class.java)
            .putExtra(SessionSetupActivity.EXTRA_SESSION_ID, session.id)
        startActivity(intent)
    }

    private fun deleteSession(session: FocusSession) {
        lifecycleScope.launch {
            // Fixes the "still running after delete" bug: stop enforcement for this
            // session BEFORE removing its row, regardless of whether it's active/paused.
            FocusTimerService.stopAndClear(requireContext(), session.id)
            SessionScheduler.cancel(requireContext(), session.id)

            val db = AppDatabase.get(requireContext())
            db.sessionDao().deleteSession(session)
            refreshList()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
