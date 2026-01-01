package com.example.smartwastereminder.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.R
import com.example.smartwastereminder.models.BannerItem

class BannerAdapter(private val banners: List<BannerItem>) :
    RecyclerView.Adapter<BannerAdapter.BannerViewHolder>() {

    class BannerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardBanner: CardView = view.findViewById(R.id.cardBanner)
        val tvTitle: TextView = view.findViewById(R.id.tvBannerTitle)
        val tvDescription: TextView = view.findViewById(R.id.tvBannerDescription)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BannerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_banner_new, parent, false)
        return BannerViewHolder(view)
    }

    override fun onBindViewHolder(holder: BannerViewHolder, position: Int) {
        val banner = banners[position]

        holder.tvTitle.text = banner.title
        holder.tvDescription.text = banner.description
        holder.cardBanner.setCardBackgroundColor(banner.color)
    }

    override fun getItemCount() = banners.size
}