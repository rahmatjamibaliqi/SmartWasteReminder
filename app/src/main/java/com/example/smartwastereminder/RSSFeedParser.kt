package com.example.smartwastereminder.utils

import android.util.Log
import com.example.smartwastereminder.models.ArticleItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class RSSFeedParser {

    companion object {
        private const val TAG = "RSSFeedParser"

        private val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Fetch articles from multiple RSS feeds
     */
    suspend fun fetchArticles(): List<ArticleItem> = withContext(Dispatchers.IO) {
        val allArticles = mutableListOf<ArticleItem>()

        try {
            // Fetch from Kompas RSS
            val kompasArticles = fetchKompasRSS()
            allArticles.addAll(kompasArticles)

            // If no articles, use dummy data
            if (allArticles.isEmpty()) {
                Log.w(TAG, "No articles fetched, using dummy data")
                return@withContext getDummyArticles()
            }

            // Sort by date (newest first) and take top 10
            allArticles.sortByDescending { it.date }
            return@withContext allArticles.take(10)

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching articles: ${e.message}", e)
            return@withContext getDummyArticles()
        }
    }

    /**
     * Fetch from Kompas RSS
     */
    private suspend fun fetchKompasRSS(): List<ArticleItem> = withContext(Dispatchers.IO) {
        val articles = mutableListOf<ArticleItem>()

        try {
            val request = Request.Builder()
                .url("https://www.kompas.com/tag/sampah?page=rss")
                .build()

            val response = client.newCall(request).execute()
            val xmlContent = response.body?.string() ?: return@withContext articles

            val doc: Document = Jsoup.parse(xmlContent, "", org.jsoup.parser.Parser.xmlParser())
            val items = doc.select("item")

            items.take(5).forEach { item ->
                try {
                    val title = item.select("title").text()
                    val description = item.select("description").text()
                        .replace(Regex("<[^>]*>"), "") // Remove HTML tags
                        .take(150) + "..."
                    val link = item.select("link").text()
                    val pubDate = item.select("pubDate").text()

                    // Parse date
                    val formattedDate = try {
                        val inputFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
                        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                        val date = inputFormat.parse(pubDate)
                        date?.let { outputFormat.format(it) } ?: pubDate
                    } catch (e: Exception) {
                        "Hari ini"
                    }

                    articles.add(
                        ArticleItem(
                            title = title,
                            description = description,
                            source = "Kompas",
                            date = formattedDate,
                            url = link,
                            imageUrl = null
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing Kompas item: ${e.message}")
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching Kompas RSS: ${e.message}")
        }

        return@withContext articles
    }

    /**
     * Fetch articles from Google News RSS (alternative)
     */
    suspend fun fetchGoogleNewsArticles(): List<ArticleItem> = withContext(Dispatchers.IO) {
        val articles = mutableListOf<ArticleItem>()

        try {
            // Google News RSS for keyword "sampah indonesia"
            val query = "sampah+indonesia+lingkungan"
            val url = "https://news.google.com/rss/search?q=$query&hl=id&gl=ID&ceid=ID:id"

            val request = Request.Builder()
                .url(url)
                .build()

            val response = client.newCall(request).execute()
            val xmlContent = response.body?.string() ?: return@withContext articles

            val doc: Document = Jsoup.parse(xmlContent, "", org.jsoup.parser.Parser.xmlParser())
            val items = doc.select("item")

            items.take(8).forEach { item ->
                try {
                    val title = item.select("title").text()
                    val link = item.select("link").text()
                    val pubDate = item.select("pubDate").text()

                    // Extract source from title (Google News format: "Title - Source")
                    val (cleanTitle, source) = if (title.contains(" - ")) {
                        val parts = title.split(" - ")
                        Pair(parts[0], parts.getOrNull(1) ?: "Google News")
                    } else {
                        Pair(title, "Google News")
                    }

                    // Parse date
                    val formattedDate = try {
                        val inputFormat = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH)
                        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                        val date = inputFormat.parse(pubDate)
                        date?.let { outputFormat.format(it) } ?: "Hari ini"
                    } catch (e: Exception) {
                        "Hari ini"
                    }

                    articles.add(
                        ArticleItem(
                            title = cleanTitle,
                            description = "Baca berita lengkap tentang isu sampah dan lingkungan di Indonesia",
                            source = source,
                            date = formattedDate,
                            url = link,
                            imageUrl = null
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing Google News item: ${e.message}")
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching Google News: ${e.message}")
        }

        return@withContext articles
    }

    /**
     * Dummy articles as fallback
     */
    private fun getDummyArticles(): List<ArticleItem> {
        return listOf(
            ArticleItem(
                title = "Indonesia Hasilkan 68 Juta Ton Sampah per Tahun",
                description = "Data terbaru menunjukkan produksi sampah nasional terus meningkat. Diperlukan upaya bersama untuk mengurangi sampah.",
                source = "Kompas",
                date = "20 Des 2024",
                url = "https://www.kompas.com"
            ),
            ArticleItem(
                title = "Bank Sampah: Solusi Kelola Sampah Rumah Tangga",
                description = "Bank sampah menjadi alternatif pengelolaan sampah yang menguntungkan masyarakat dan lingkungan.",
                source = "Detik",
                date = "18 Des 2024",
                url = "https://www.detik.com"
            ),
            ArticleItem(
                title = "Tips Memilah Sampah dengan Benar di Rumah",
                description = "Memilah sampah organik dan anorganik adalah langkah awal untuk daur ulang yang efektif.",
                source = "Tempo",
                date = "15 Des 2024",
                url = "https://www.tempo.co"
            ),
            ArticleItem(
                title = "Bahaya Sampah Plastik Bagi Ekosistem Laut",
                description = "Sampah plastik mengancam kehidupan laut dan mencemari ekosistem pesisir Indonesia.",
                source = "CNN Indonesia",
                date = "12 Des 2024",
                url = "https://www.cnnindonesia.com"
            ),
            ArticleItem(
                title = "Yogyakarta Target Bebas Sampah 2030",
                description = "Pemkot Yogyakarta mencanangkan program ambisius untuk mengurangi sampah hingga 70% pada 2030.",
                source = "Tribun Jogja",
                date = "10 Des 2024",
                url = "https://jogja.tribunnews.com"
            )
        )
    }

    /**
     * Fetch articles with priority: Google News > Kompas RSS > Dummy
     */
    suspend fun fetchArticlesWithFallback(): List<ArticleItem> {
        return try {
            // Try Google News first (more sources)
            val googleArticles = fetchGoogleNewsArticles()
            if (googleArticles.isNotEmpty()) {
                Log.d(TAG, "Fetched ${googleArticles.size} articles from Google News")
                return googleArticles
            }

            // Fallback to Kompas RSS
            val kompasArticles = fetchKompasRSS()
            if (kompasArticles.isNotEmpty()) {
                Log.d(TAG, "Fetched ${kompasArticles.size} articles from Kompas RSS")
                return kompasArticles
            }

            // Last resort: dummy data
            Log.w(TAG, "Using dummy articles as fallback")
            getDummyArticles()

        } catch (e: Exception) {
            Log.e(TAG, "Error in fetchArticlesWithFallback: ${e.message}", e)
            getDummyArticles()
        }
    }
}