package com.ex.minumair.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.ex.minumair.R
import com.ex.minumair.data.DailyRecord
import com.ex.minumair.databinding.ItemHistoryRecordBinding

class HistoryAdapter(
    private var items: List<DailyRecord> = emptyList()
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemHistoryRecordBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryRecordBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.binding.tvDate.text = item.date
        val glasses = item.currentMl / 250
        val targetGlasses = item.targetMl / 250
        holder.binding.tvVolume.text = "${item.currentMl} / ${item.targetMl} ml ($glasses/$targetGlasses gelas)"
        holder.binding.tvPercentage.text = "${item.completionPercentage}%"
        holder.binding.progressBarHistory.progress = item.completionPercentage.coerceAtMost(100)

        if (item.isTargetReached) {
            holder.binding.tvStatusBadge.text = "Tercapai ✅"
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_success)
            holder.binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.success_color))
        } else {
            holder.binding.tvStatusBadge.text = "Belum Tercapai ⚠️"
            holder.binding.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_warning)
            holder.binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.warning_color))
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(newItems: List<DailyRecord>) {
        items = newItems
        notifyDataSetChanged()
    }
}
