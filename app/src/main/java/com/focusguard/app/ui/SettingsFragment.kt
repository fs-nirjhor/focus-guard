package com.focusguard.app.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.PermissionsActivity
import com.focusguard.app.data.ProfileManager
import com.focusguard.app.databinding.FragmentSettingsBinding
import com.focusguard.app.util.BackupHelper
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val folderPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            requireContext().contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            lifecycleScope.launch {
                BackupHelper.exportData(requireContext(), uri)
                    .onSuccess { binding.txtStatus.text = "Backed up to the chosen folder" }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    private val filePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri = result.data?.data ?: return@registerForActivityResult
            requireContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch {
                BackupHelper.importData(requireContext(), uri)
                    .onSuccess { binding.txtStatus.text = "Imported — your name stays as it was, data is now updated" }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.inputName.setText(ProfileManager.getName(requireContext()))
        binding.btnSaveName.setOnClickListener {
            val name = binding.inputName.text.toString().trim()
            if (name.isNotBlank()) {
                ProfileManager.setName(requireContext(), name)
                binding.txtStatus.text = "Name updated"
            }
        }

        when (ProfileManager.getThemeMode(requireContext())) {
            "light" -> binding.radioLight.isChecked = true
            "dark" -> binding.radioDark.isChecked = true
            else -> binding.radioSystem.isChecked = true
        }
        binding.radioTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                binding.radioLight.id -> "light"
                binding.radioDark.id -> "dark"
                else -> "system"
            }
            ProfileManager.setThemeMode(requireContext(), mode)
            FocusGuardApp.applyStoredTheme(requireContext())
        }

        binding.checkOverlay.isChecked = ProfileManager.getOverlayEnabled(requireContext())
        binding.radioOverlayStyle.visibility = if (binding.checkOverlay.isChecked) View.VISIBLE else View.GONE
        when (ProfileManager.getOverlayStyle(requireContext())) {
            "TOPBAR" -> binding.radioOverlayTopbar.isChecked = true
            else -> binding.radioOverlayIsland.isChecked = true
        }
        binding.checkOverlay.setOnCheckedChangeListener { _, checked ->
            ProfileManager.setOverlayEnabled(requireContext(), checked)
            binding.radioOverlayStyle.visibility = if (checked) View.VISIBLE else View.GONE
        }
        binding.radioOverlayStyle.setOnCheckedChangeListener { _, checkedId ->
            val style = if (checkedId == binding.radioOverlayTopbar.id) "TOPBAR" else "ISLAND"
            ProfileManager.setOverlayStyle(requireContext(), style)
        }

        binding.btnPermissions.setOnClickListener {
            startActivity(Intent(requireContext(), PermissionsActivity::class.java))
        }

        binding.btnBackup.setOnClickListener {
            folderPicker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
        }

        binding.btnImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            filePicker.launch(intent)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
