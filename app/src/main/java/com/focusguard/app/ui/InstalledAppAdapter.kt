package com.focusguard.app.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.focusguard.app.databinding.ItemAppBinding

data class AppEntry(val info: ApplicationInfo, val label: String, var selected: Boolean)

class InstalledAppAdapter(
    private val allApps: List<AppEntry>,
    private val pm: PackageManager
) : RecyclerView.Adapter<InstalledAppAdapter.VH>() {

    private var visible: List<AppEntry> = allApps

    inner class VH(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val entry = visible[position]
        holder.binding.txtAppName.text = entry.label
        holder.binding.imgIcon.setImageDrawable(pm.getApplicationIcon(entry.info))
        holder.binding.checkSelected.setOnCheckedChangeListener(null)
        holder.binding.checkSelected.isChecked = entry.selected
        holder.binding.checkSelected.setOnCheckedChangeListener { _, checked -> entry.selected = checked }
        holder.binding.root.setOnClickListener { holder.binding.checkSelected.toggle() }
    }

    override fun getItemCount() = visible.size

    fun filter(query: String) {
        visible = if (query.isBlank()) allApps
        else allApps.filter { it.label.contains(query, ignoreCase = true) }
        notifyDataSetChanged()
    }

    fun selectAllVisible() {
        visible.forEach { it.selected = true }
        notifyDataSetChanged()
    }

    fun clearAll() {
        allApps.forEach { it.selected = false }
        notifyDataSetChanged()
    }

    fun selectMatching(predicate: (AppEntry) -> Boolean) {
        allApps.filter(predicate).forEach { it.selected = true }
        notifyDataSetChanged()
    }

    fun selectedPackages(): List<String> = allApps.filter { it.selected }.map { it.info.packageName }
}
