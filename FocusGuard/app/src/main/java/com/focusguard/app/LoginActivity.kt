package com.focusguard.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.focusguard.app.data.AccountManager
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.databinding.ActivityLoginBinding
import com.focusguard.app.util.BackupHelper
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    private val importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri = result.data?.data ?: return@registerForActivityResult
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            lifecycleScope.launch {
                val res = BackupHelper.importAccount(this@LoginActivity, uri, null)
                res.onSuccess { username ->
                    binding.txtStatus.text = "Imported account \"$username\" — you can log in now"
                    refreshKnownAccounts()
                }.onFailure { binding.txtStatus.text = it.message }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // If already logged in, go straight to the dashboard.
        if (AccountManager.currentUser(this) != null) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        refreshKnownAccounts()

        binding.btnLogin.setOnClickListener {
            val username = binding.inputUsername.text.toString().trim()
            val password = binding.inputPassword.text.toString()
            lifecycleScope.launch {
                AccountManager.login(this@LoginActivity, username, password)
                    .onSuccess {
                        startActivity(Intent(this@LoginActivity, DashboardActivity::class.java))
                        finish()
                    }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }

        binding.btnGoSignup.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }

        binding.btnImport.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            importLauncher.launch(intent)
        }
    }

    private fun refreshKnownAccounts() {
        val accounts = AppDatabase.listLocalAccounts(this)
        binding.inputUsername.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, accounts)
        )
    }
}
