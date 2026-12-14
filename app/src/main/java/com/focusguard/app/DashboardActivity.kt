package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.focusguard.app.data.ProfileManager
import com.focusguard.app.databinding.ActivityDashboardBinding
import com.focusguard.app.ui.HistoryFragment
import com.focusguard.app.ui.SessionsFragment
import com.focusguard.app.ui.SettingsFragment

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (!ProfileManager.hasName(this)) {
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()
            return
        }

        if (savedInstanceState == null) {
            showFragment(SessionsFragment())
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_sessions -> showFragment(SessionsFragment())
                R.id.nav_history -> showFragment(HistoryFragment())
                R.id.nav_settings -> showFragment(SettingsFragment())
            }
            true
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
