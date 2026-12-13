package com.focusguard.app

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.focusguard.app.databinding.ActivityAppSelectionBinding
import com.focusguard.app.ui.AppEntry
import com.focusguard.app.ui.InstalledAppAdapter

class AppSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppSelectionBinding
    private lateinit var adapter: InstalledAppAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val preSelected = intent.getStringArrayListExtra(EXTRA_PRESELECTED)?.toSet() ?: emptySet()

        val pm = packageManager
        val launchableApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
            .map { AppEntry(it, pm.getApplicationLabel(it).toString(), preSelected.contains(it.packageName)) }
            .sortedBy { it.label.lowercase() }

        adapter = InstalledAppAdapter(launchableApps, pm)
        binding.recyclerApps.layoutManager = LinearLayoutManager(this)
        binding.recyclerApps.adapter = adapter

        binding.btnDone.setOnClickListener {
            val result = Intent().putStringArrayListExtra(EXTRA_RESULT, ArrayList(adapter.selectedPackages()))
            setResult(RESULT_OK, result)
            finish()
        }
    }

    companion object {
        const val EXTRA_PRESELECTED = "extra_preselected"
        const val EXTRA_RESULT = "extra_result"
    }
}
