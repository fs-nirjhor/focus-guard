package com.focusguard.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.data.AccountManager
import com.focusguard.app.databinding.ActivityBackupBinding
import com.focusguard.app.util.BackupHelper
import kotlinx.coroutines.launch

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding

    private val folderPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val username = AccountManager.currentUser(this) ?: return@registerForActivityResult
            lifecycleScope.launch {
                BackupHelper.exportAccount(this@BackupActivity, username, uri)
                    .onSuccess { binding.txtStatus.text = "Backed up as \"$it\" in the chosen folder" }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    private val filePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri = result.data?.data ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch {
                BackupHelper.importAccount(this@BackupActivity, uri, null)
                    .onSuccess { binding.txtStatus.text = "Imported account \"$it\" — log out and log back in to switch to it" }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnExport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            folderPicker.launch(intent)
        }

        binding.btnImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            filePicker.launch(intent)
        }
    }
}
