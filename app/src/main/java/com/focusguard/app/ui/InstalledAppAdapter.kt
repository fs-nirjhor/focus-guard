package com.focusguard.app.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.focusguard.app.databinding.ItemAppBinding

data class AppEntry(val info: ApplicationInfo, val label: String, var selected: Boolean)

class InstalledAppAdapter(
    private val apps: List<AppEntry>,
    private val pm: PackageManager
) : RecyclerView.Adapter<InstalledAppAdapter.VH>() {

    inner class VH(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val entry = apps[position]
        holder.binding.txtAppName.text = entry.label
        holder.binding.imgIcon.setImageDrawable(pm.getApplicationIcon(entry.info))
        holder.binding.checkSelected.setOnCheckedChangeListener(null)
        holder.binding.checkSelected.isChecked = entry.selected
        holder.binding.checkSelected.setOnCheckedChangeListener { _, checked -> entry.selected = checked }
        holder.binding.root.setOnClickListener { holder.binding.checkSelected.toggle() }
    }

    override fun getItemCount() = apps.size

    fun selectedPackages(): List<String> = apps.filter { it.selected }.map { it.info.packageName }
}
