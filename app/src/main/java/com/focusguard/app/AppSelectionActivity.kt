package com.focusguard.app

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.focusguard.app.databinding.ActivityAppSelectionBinding
import com.focusguard.app.ui.AppEntry
import com.focusguard.app.ui.InstalledAppAdapter

class AppSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppSelectionBinding
    private lateinit var adapter: InstalledAppAdapter

    // Fallback package heuristics for devices/OEM skins where ApplicationInfo.category
    // isn't reliably set by every app, covering the most common distraction apps.
    private val knownSocialPackages = setOf(
        "com.facebook.katana", "com.facebook.lite", "com.instagram.android",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.twitter.android",
        "com.snapchat.android", "com.whatsapp", "com.reddit.frontpage",
        "com.linkedin.android", "com.pinterest", "org.telegram.messenger",
        "com.discord", "com.google.android.youtube", "com.zhiliaoapp.musically.go"
    )
    private val knownGamePackages = setOf(
        "com.supercell.clashofclans", "com.supercell.clashroyale", "com.king.candycrushsaga",
        "com.tencent.ig", "com.pubg.imobile", "com.miHoYo.GenshinImpact",
        "com.roblox.client", "com.mojang.minecraftpe", "com.dts.freefireth",
        "com.garena.game.kgvn", "com.ea.gp.fifamobile"
    )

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

        binding.inputSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { adapter.filter(s?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding.btnSelectAll.setOnClickListener { adapter.selectAllVisible() }
        binding.btnClearAll.setOnClickListener { adapter.clearAll() }

        binding.btnPresetSocial.setOnClickListener {
            adapter.selectMatching { entry ->
                isCategory(entry.info, ApplicationInfo.CATEGORY_SOCIAL) || knownSocialPackages.contains(entry.info.packageName)
            }
        }
        binding.btnPresetGames.setOnClickListener {
            adapter.selectMatching { entry ->
                isCategory(entry.info, ApplicationInfo.CATEGORY_GAME) || knownGamePackages.contains(entry.info.packageName)
            }
        }

        binding.btnDone.setOnClickListener {
            val result = Intent().putStringArrayListExtra(EXTRA_RESULT, ArrayList(adapter.selectedPackages()))
            setResult(RESULT_OK, result)
            finish()
        }
    }

    private fun isCategory(info: ApplicationInfo, category: Int): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && info.category == category

    companion object {
        const val EXTRA_PRESELECTED = "extra_preselected"
        const val EXTRA_RESULT = "extra_result"
    }
}
