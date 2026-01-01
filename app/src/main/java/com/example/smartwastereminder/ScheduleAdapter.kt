package com.example.smartwastereminder.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.R
import com.example.smartwastereminder.models.Schedule

class ScheduleAdapter(private val schedules: List<Schedule>) :
    RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder>() {

    class ScheduleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardSchedule: CardView = view.findViewById(R.id.cardSchedule)
        val tvDay: TextView = view.findViewById(R.id.tvDay)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvWasteType: TextView = view.findViewById(R.id.tvWasteType)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_schedule, parent, false)
        return ScheduleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        val schedule = schedules[position]

        holder.tvDay.text = schedule.day
        holder.tvTime.text = schedule.time
        holder.tvWasteType.text = schedule.wasteType

        // Different color for waste type
        val backgroundColor = when (schedule.wasteType.lowercase()) {
            "organik" -> Color.parseColor("#4CAF50")
            "anorganik" -> Color.parseColor("#2196F3")
            else -> Color.parseColor("#9E9E9E")
        }
        holder.cardSchedule.setCardBackgroundColor(backgroundColor)
    }

    override fun getItemCount() = schedules.size
}