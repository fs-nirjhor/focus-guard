package com.focusguard.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.data.ProfileManager
import com.focusguard.app.databinding.ActivityWelcomeBinding
import com.focusguard.app.util.BackupHelper
import kotlinx.coroutines.launch

/** First-run screen: set a display name, or import a previous backup. No password, ever. */
class WelcomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWelcomeBinding

    private val importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri = result.data?.data ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch {
                BackupHelper.importData(this@WelcomeActivity, uri)
                    .onSuccess {
                        // Importing never sets the name — ask for it only if it still isn't set.
                        if (!ProfileManager.hasName(this@WelcomeActivity)) {
                            binding.txtStatus.text = "Data imported — please also enter a name to continue"
                        } else {
                            routeOnwards()
                        }
                    }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (ProfileManager.hasName(this)) {
            routeOnwards()
            return
        }

        binding.btnContinue.setOnClickListener {
            val name = binding.inputName.text.toString().trim()
            if (name.isBlank()) {
                binding.txtStatus.text = "Please enter a name"
                return@setOnClickListener
            }
            ProfileManager.setName(this, name)
            routeOnwards()
        }

        binding.btnImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importLauncher.launch(intent)
        }
    }

    private fun routeOnwards() {
        val target = if (PermissionsActivity.criticalGranted(this)) DashboardActivity::class.java else PermissionsActivity::class.java
        startActivity(Intent(this, target))
        finish()
    }
}
