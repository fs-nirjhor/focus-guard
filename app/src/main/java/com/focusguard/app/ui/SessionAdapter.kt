package com.focusguard.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.focusguard.app.data.FocusSession
import com.focusguard.app.databinding.ItemSessionBinding

class SessionAdapter(
    private val sessions: MutableList<FocusSession>,
    private val onActivate: (FocusSession) -> Unit,
    private val onDelete: (FocusSession) -> Unit
) : RecyclerView.Adapter<SessionAdapter.VH>() {

    inner class VH(val binding: ItemSessionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val session = sessions[position]
        holder.binding.txtName.text = session.name
        val targetCount = session.targetPackages.split(",").filter { it.isNotBlank() }.size
        holder.binding.txtDetails.text =
            "${session.durationMinutes} min · reminder every ${session.reminderIntervalMinutes} min · " +
            "$targetCount app(s) watched · ${session.alertType}"
        holder.binding.btnActivate.setOnClickListener { onActivate(session) }
        holder.binding.btnDelete.setOnClickListener { onDelete(session) }
    }

    override fun getItemCount() = sessions.size

    fun submit(newSessions: List<FocusSession>) {
        sessions.clear()
        sessions.addAll(newSessions)
        notifyDataSetChanged()
    }
}
