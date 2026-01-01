package com.example.smartwastereminder.adapters

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.example.smartwastereminder.R
import com.example.smartwastereminder.models.ArticleItem

class ArticleAdapter(private val articles: List<ArticleItem>) :
    RecyclerView.Adapter<ArticleAdapter.ArticleViewHolder>() {

    class ArticleViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardArticle: CardView = view.findViewById(R.id.cardArticle)
        val ivArticleImage: ImageView = view.findViewById(R.id.ivArticleImage)
        val tvTitle: TextView = view.findViewById(R.id.tvArticleTitle)
        val tvDescription: TextView = view.findViewById(R.id.tvArticleDescription)
        val tvSource: TextView = view.findViewById(R.id.tvArticleSource)
        val tvDate: TextView = view.findViewById(R.id.tvArticleDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_article, parent, false)
        return ArticleViewHolder(view)
    }

    override fun onBindViewHolder(holder: ArticleViewHolder, position: Int) {
        val article = articles[position]

        holder.tvTitle.text = article.title
        holder.tvDescription.text = article.description
        holder.tvSource.text = article.source
        holder.tvDate.text = article.date

        // Load image if available
        if (!article.imageUrl.isNullOrEmpty()) {
            holder.ivArticleImage.visibility = View.VISIBLE
            Glide.with(holder.itemView.context)
                .load(article.imageUrl)
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_placeholder)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(holder.ivArticleImage)
        } else {
            holder.ivArticleImage.visibility = View.GONE
        }

        // Click listener to open article in browser
        holder.cardArticle.setOnClickListener {
            article.url?.let { url ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    holder.itemView.context.startActivity(intent)
                } catch (e: Exception) {
                    // Handle error if no browser available
                }
            }
        }
    }

    override fun getItemCount() = articles.size
}