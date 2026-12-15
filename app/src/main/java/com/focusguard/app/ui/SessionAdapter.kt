package com.focusguard.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.focusguard.app.data.FocusSession
import com.focusguard.app.databinding.ItemSessionBinding
import com.focusguard.app.service.FocusTimerService

class SessionAdapter(
    private val sessions: MutableList<FocusSession>,
    private val onActivate: (FocusSession) -> Unit,
    private val onPause: (FocusSession) -> Unit,
    private val onResume: (FocusSession) -> Unit,
    private val onEdit: (FocusSession) -> Unit,
    private val onDelete: (FocusSession) -> Unit
) : RecyclerView.Adapter<SessionAdapter.VH>() {

    inner class VH(val binding: ItemSessionBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val session = sessions[position]
        val context = holder.itemView.context
        val targetCount = session.targetPackages.split(",").filter { it.isNotBlank() }.size

        holder.binding.txtName.text = session.name
        val scheduleText = if (session.scheduleEnabled)
            " · starts at ${String.format("%02d:%02d", session.scheduleHour, session.scheduleMinute)}" else ""
        val modeText = if (session.sessionMode == "STAY_IN") "Stay-in" else "Block"
        val appsText = if (session.sessionMode == "STAY_IN") "$targetCount app(s) to stay in" else "$targetCount app(s) watched"
        holder.binding.txtDetails.text =
            "$modeText · ${session.durationMinutes} min · reminder every ${session.reminderIntervalMinutes} min · " +
            "$appsText · ${session.alertTypes.replace(",", ", ")}$scheduleText"

        val isActiveSession = FocusTimerService.activeSessionId(context) == session.id
        val isRunning = isActiveSession && FocusTimerService.isSessionActive(context)
        val isPaused = isActiveSession && FocusTimerService.isSessionPaused(context)

        holder.binding.txtActiveBadge.visibility = if (isRunning || isPaused) android.view.View.VISIBLE else android.view.View.GONE
        holder.binding.txtActiveBadge.text = if (isRunning) "● Active now" else if (isPaused) "❚❚ Paused" else ""

        when {
            isRunning -> {
                holder.binding.btnPrimaryAction.text = "Pause"
                holder.binding.btnPrimaryAction.setOnClickListener { onPause(session) }
            }
            isPaused -> {
                holder.binding.btnPrimaryAction.text = "Resume"
                holder.binding.btnPrimaryAction.setOnClickListener { onResume(session) }
            }
            else -> {
                holder.binding.btnPrimaryAction.text = "Activate"
                holder.binding.btnPrimaryAction.setOnClickListener { onActivate(session) }
            }
        }

        holder.binding.btnEdit.setOnClickListener { onEdit(session) }
        holder.binding.btnDelete.setOnClickListener { onDelete(session) }
    }

    override fun getItemCount() = sessions.size

    fun submit(newSessions: List<FocusSession>) {
        sessions.clear()
        sessions.addAll(newSessions)
        notifyDataSetChanged()
    }
}
