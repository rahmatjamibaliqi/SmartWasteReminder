package com.example.smartwastereminder.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.R
import com.example.smartwastereminder.models.PickupSchedule
import java.text.SimpleDateFormat
import java.util.*

class PickupScheduleAdapter(
    private val schedules: List<PickupSchedule>,
    private val onTrackClick: (PickupSchedule) -> Unit
) : RecyclerView.Adapter<PickupScheduleAdapter.PickupScheduleViewHolder>() {

    class PickupScheduleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardPickup: CardView = view.findViewById(R.id.cardPickup)
        val tvPickupDate: TextView = view.findViewById(R.id.tvPickupDate)
        val tvPickupTime: TextView = view.findViewById(R.id.tvPickupTime)
        val tvOfficer: TextView = view.findViewById(R.id.tvOfficer)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val tvStatus: TextView = view.findViewById(R.id.tvPickupStatus)
        val btnTrack: Button = view.findViewById(R.id.btnTrack)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PickupScheduleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pickup_schedule, parent, false)
        return PickupScheduleViewHolder(view)
    }

    override fun onBindViewHolder(holder: PickupScheduleViewHolder, position: Int) {
        val schedule = schedules[position]

        // Format date
        try {
            val timestamp = schedule.pickupDate.toLong()
            val sdf = SimpleDateFormat("EEEE, dd MMM yyyy", Locale("id", "ID"))
            val date = Date(timestamp)
            holder.tvPickupDate.text = sdf.format(date)
        } catch (e: Exception) {
            holder.tvPickupDate.text = schedule.pickupDate
        }

        holder.tvPickupTime.text = "⏰ ${schedule.estimatedTime}"
        holder.tvOfficer.text = "🚚 ${schedule.officerName}"
        holder.tvLocation.text = "📍 ${schedule.pickupAddress}"

        // Status
        val (statusText, statusColor) = when (schedule.status) {
            "scheduled" -> Pair("📋 Dijadwalkan", Color.parseColor("#FF9800"))
            "on_the_way" -> Pair("🚚 Sedang Menuju", Color.parseColor("#2196F3"))
            "arrived" -> Pair("✅ Sudah Tiba", Color.parseColor("#4CAF50"))
            "completed" -> Pair("✅ Selesai", Color.parseColor("#4CAF50"))
            else -> Pair("❓ Unknown", Color.parseColor("#9E9E9E"))
        }
        holder.tvStatus.text = statusText
        holder.tvStatus.setTextColor(statusColor)

        // Card color based on status
        val cardColor = when (schedule.status) {
            "scheduled" -> Color.parseColor("#FFF3E0")
            "on_the_way" -> Color.parseColor("#E3F2FD")
            "arrived", "completed" -> Color.parseColor("#E8F5E9")
            else -> Color.parseColor("#F5F5F5")
        }
        holder.cardPickup.setCardBackgroundColor(cardColor)

        // Track button
        if (schedule.status == "completed") {
            holder.btnTrack.visibility = View.GONE
        } else {
            holder.btnTrack.visibility = View.VISIBLE
            holder.btnTrack.text = when (schedule.status) {
                "scheduled" -> "📍 Lihat Jadwal"
                "on_the_way" -> "🗺️ Tracking Real-Time"
                "arrived" -> "✅ Petugas Sudah Tiba"
                else -> "📍 Tracking"
            }
        }

        holder.btnTrack.setOnClickListener {
            onTrackClick(schedule)
        }
    }

    override fun getItemCount() = schedules.size
}