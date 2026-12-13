package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.focusguard.app.data.AccountManager
import com.focusguard.app.databinding.ActivitySignupBinding
import kotlinx.coroutines.launch

class SignupActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySignupBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnCreate.setOnClickListener {
            val username = binding.inputUsername.text.toString().trim()
            val password = binding.inputPassword.text.toString()
            val confirm = binding.inputPasswordConfirm.text.toString()

            if (password != confirm) {
                binding.txtStatus.text = "Passwords don't match"
                return@setOnClickListener
            }

            lifecycleScope.launch {
                AccountManager.signUp(this@SignupActivity, username, password)
                    .onSuccess {
                        AccountManager.setCurrentUser(this@SignupActivity, username)
                        startActivity(Intent(this@SignupActivity, DashboardActivity::class.java))
                        finish()
                    }
                    .onFailure { binding.txtStatus.text = it.message }
            }
        }
    }
}
