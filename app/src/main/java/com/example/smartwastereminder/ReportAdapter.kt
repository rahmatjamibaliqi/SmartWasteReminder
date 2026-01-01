package com.example.smartwastereminder.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.R
import com.example.smartwastereminder.models.Report
import java.text.SimpleDateFormat
import java.util.*

class ReportAdapter(
    private val reports: List<Report>
) : RecyclerView.Adapter<ReportAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: CardView = view.findViewById(R.id.cardReport)
        val ivPhoto: ImageView? = view.findViewById(R.id.ivPhoto)
        val tvDate: TextView = view.findViewById(R.id.tvDate)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val tvDescription: TextView = view.findViewById(R.id.tvDescription)
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_report, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val report = reports[position]

        // Format date
        try {
            val timestamp = report.date.toLong()
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            holder.tvDate.text = "📅 ${sdf.format(Date(timestamp))}"
        } catch (e: Exception) {
            holder.tvDate.text = "📅 ${report.date}"
        }

        holder.tvLocation.text = "📍 ${report.location}"
        holder.tvDescription.text = report.description

        // PERBAIKAN: Set status dengan warna yang berbeda
        val statusText: String
        val statusColor: Int

        when (report.status) {
            "Pending" -> {
                statusText = "⏳ Menunggu"
                statusColor = Color.parseColor("#FF9800") // Orange
            }
            "Diproses" -> {
                statusText = "🔄 Diproses"
                statusColor = Color.parseColor("#2196F3") // Blue
            }
            "Selesai" -> {
                statusText = "✅ Selesai"
                statusColor = Color.parseColor("#4CAF50") // Green
            }
            else -> {
                statusText = report.status
                statusColor = Color.parseColor("#9E9E9E") // Gray
            }
        }

        holder.tvStatus.text = statusText
        holder.tvStatus.setTextColor(statusColor)

        // Set photo jika ada
        if (report.image != null) {
            holder.ivPhoto?.setImageBitmap(report.image)
            holder.ivPhoto?.visibility = View.VISIBLE
        } else {
            holder.ivPhoto?.visibility = View.GONE
        }
    }

    override fun getItemCount() = reports.size
}