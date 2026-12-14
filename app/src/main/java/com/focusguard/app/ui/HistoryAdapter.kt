package com.focusguard.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.focusguard.app.data.SessionRun
import com.focusguard.app.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Locale

class HistoryAdapter(private val runs: MutableList<SessionRun>) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    inner class VH(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    private val fmt = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val run = runs[position]
        holder.binding.txtSessionName.text = run.sessionNameSnapshot
        val started = fmt.format(java.util.Date(run.startedAt))
        val durationText = run.endedAt?.let {
            val minutes = ((it - run.startedAt) / 60000).toInt()
            "$minutes min"
        } ?: "—"
        holder.binding.txtRunInfo.text = "$started · ${run.status.lowercase()} · $durationText"
    }

    override fun getItemCount() = runs.size

    fun submit(newRuns: List<SessionRun>) {
        runs.clear()
        runs.addAll(newRuns)
        notifyDataSetChanged()
    }
}
