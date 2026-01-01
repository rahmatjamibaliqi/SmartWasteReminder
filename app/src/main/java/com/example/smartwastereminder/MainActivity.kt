package com.example.smartwastereminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.smartwastereminder.adapters.ArticleAdapter
import com.example.smartwastereminder.adapters.BannerAdapter
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.ArticleItem
import com.example.smartwastereminder.models.BannerItem
import com.example.smartwastereminder.utils.NotificationScheduler
import com.example.smartwastereminder.utils.RSSFeedParser
import com.example.smartwastereminder.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var auth: FirebaseAuth

    private lateinit var tvCoinBalance: TextView
    private lateinit var tvPointBalance: TextView
    private lateinit var viewPagerBanner: ViewPager2
    private lateinit var rvArticles: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvArticleStatus: TextView

    // Header icons
    private lateinit var ivHistory: ImageView
    private lateinit var ivNotification: ImageView

    // Bottom Navigation
    private lateinit var navHome: LinearLayout
    private lateinit var navOrders: LinearLayout
    private lateinit var navStart: LinearLayout
    private lateinit var navCart: LinearLayout
    private lateinit var navProfile: LinearLayout

    private lateinit var iconHome: ImageView
    private lateinit var iconOrders: ImageView
    private lateinit var iconStart: ImageView
    private lateinit var iconCart: ImageView
    private lateinit var iconProfile: ImageView

    private lateinit var textHome: TextView
    private lateinit var textOrders: TextView
    private lateinit var textStart: TextView
    private lateinit var textCart: TextView
    private lateinit var textProfile: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var bannerRunnable: Runnable? = null
    private var currentPage = 0

    // ActivityResultLauncher untuk mengganti startActivityForResult (deprecated)
    private val reportLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Refresh balance after report
            updateBalanceDisplay()
            Toast.makeText(
                this,
                getString(R.string.reward_message),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sessionManager = SessionManager(this)
        dbHelper = DatabaseHelper(this)
        auth = FirebaseAuth.getInstance()

        initViews()
        setupBanner()
        setupBottomNavigation()
        setupHeaderIcons()
        updateBalanceDisplay()
        requestPermissions()
        loadArticlesFromRSS()
        setupNotificationReminder()

        setActiveNav(0)
        lifecycleScope.launch {
            dbHelper.cleanupOldCompletedSchedules()
        }
    }

    private fun initViews() {
        tvCoinBalance = findViewById(R.id.tvCoinBalance)
        tvPointBalance = findViewById(R.id.tvPointBalance)
        viewPagerBanner = findViewById(R.id.viewPagerBanner)
        rvArticles = findViewById(R.id.rvArticles)
        progressBar = findViewById(R.id.progressBar)
        tvArticleStatus = findViewById(R.id.tvArticleStatus)

        // Header icons
        ivHistory = findViewById(R.id.ivHistory)
        ivNotification = findViewById(R.id.ivNotification)

        // Bottom Navigation
        navHome = findViewById(R.id.navHome)
        navOrders = findViewById(R.id.navOrders)
        navStart = findViewById(R.id.navStart)
        navCart = findViewById(R.id.navCart)
        navProfile = findViewById(R.id.navProfile)

        iconHome = findViewById(R.id.iconHome)
        iconOrders = findViewById(R.id.iconOrders)
        iconStart = findViewById(R.id.iconStart)
        iconCart = findViewById(R.id.iconCart)
        iconProfile = findViewById(R.id.iconProfile)

        textHome = findViewById(R.id.textHome)
        textOrders = findViewById(R.id.textOrders)
        textStart = findViewById(R.id.textStart)
        textCart = findViewById(R.id.textCart)
        textProfile = findViewById(R.id.textProfile)

        rvArticles.layoutManager = LinearLayoutManager(this)
    }

    private fun setupHeaderIcons() {
        // History icon - navigate to HistoryActivity
        ivHistory.setOnClickListener {
            if (checkLoginRequired()) {
                startActivity(Intent(this, HistoryActivity::class.java))
            }
        }

        // Notification icon - show notification info or navigate to RecyclingInfoActivity
        ivNotification.setOnClickListener {
            // Navigate to RecyclingInfoActivity to see map
            startActivity(Intent(this, RecyclingInfoActivity::class.java))
        }
    }

    private fun setupBanner() {
        val banners = listOf(
            BannerItem(
                title = "🟢 Sampah Organik",
                description = "Sisa makanan, daun, sayuran - dapat dijadikan kompos",
                color = ContextCompat.getColor(this, android.R.color.holo_green_dark)
            ),
            BannerItem(
                title = "🔵 Sampah Anorganik",
                description = "Plastik, kertas, kaleng - dapat didaur ulang",
                color = ContextCompat.getColor(this, android.R.color.holo_blue_dark)
            ),
            BannerItem(
                title = "⚠️ Sampah B3",
                description = "Baterai, lampu neon - perlu penanganan khusus",
                color = ContextCompat.getColor(this, android.R.color.holo_orange_dark)
            ),
            BannerItem(
                title = "♻️ Reduce, Reuse, Recycle",
                description = "3R untuk lingkungan lebih bersih dan hijau",
                color = ContextCompat.getColor(this, android.R.color.holo_orange_light)
            )
        )

        val adapter = BannerAdapter(banners)
        viewPagerBanner.adapter = adapter

        // Auto-scroll banner every 4 seconds
        bannerRunnable = object : Runnable {
            override fun run() {
                if (currentPage == banners.size) {
                    currentPage = 0
                }
                viewPagerBanner.setCurrentItem(currentPage++, true)
                handler.postDelayed(this, 4000)
            }
        }
        handler.postDelayed(bannerRunnable!!, 4000)
    }

    private fun loadArticlesFromRSS() {
        progressBar.visibility = View.VISIBLE
        tvArticleStatus.visibility = View.VISIBLE
        tvArticleStatus.text = getString(R.string.loading_news)
        rvArticles.visibility = View.GONE

        lifecycleScope.launch {
            try {
                val parser = RSSFeedParser()
                // Use fetchArticlesWithFallback for better error handling
                val articles = parser.fetchArticlesWithFallback()

                progressBar.visibility = View.GONE

                if (articles.isNotEmpty()) {
                    tvArticleStatus.visibility = View.GONE
                    rvArticles.visibility = View.VISIBLE

                    rvArticles.adapter = ArticleAdapter(articles)

                    Toast.makeText(
                        this@MainActivity,
                        "✅ Berhasil memuat ${articles.size} berita",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    tvArticleStatus.text = getString(R.string.failed_load_news)
                    tvArticleStatus.visibility = View.VISIBLE
                }

            } catch (e: Exception) {
                progressBar.visibility = View.GONE
                tvArticleStatus.text = "⚠️ Error: ${e.message}"
                tvArticleStatus.visibility = View.VISIBLE

                Toast.makeText(
                    this@MainActivity,
                    "Gagal memuat berita: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun setupBottomNavigation() {
        navHome.setOnClickListener {
            setActiveNav(0)
            // Already on home, do nothing
        }

        navOrders.setOnClickListener {
            if (checkLoginRequired()) {
                setActiveNav(1)
                startActivity(Intent(this, ScheduleActivity::class.java))
            }
        }

        navStart.setOnClickListener {
            if (checkLoginRequired()) {
                setActiveNav(2)
                val intent = Intent(this, ReportActivity::class.java)
                reportLauncher.launch(intent)
            }
        }

        navCart.setOnClickListener {
            if (checkLoginRequired()) {
                setActiveNav(3)
                startActivity(Intent(this, HistoryActivity::class.java))
            }
        }

        navProfile.setOnClickListener {
            setActiveNav(4)
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }

    private fun setActiveNav(index: Int) {
        val inactiveColor = ContextCompat.getColor(this, android.R.color.darker_gray)
        val activeColor = ContextCompat.getColor(this, R.color.colorPrimary)

        // Reset all to inactive
        iconHome.setColorFilter(inactiveColor)
        iconOrders.setColorFilter(inactiveColor)
        iconStart.setColorFilter(inactiveColor)
        iconCart.setColorFilter(inactiveColor)
        iconProfile.setColorFilter(inactiveColor)

        textHome.setTextColor(inactiveColor)
        textOrders.setTextColor(inactiveColor)
        textStart.setTextColor(inactiveColor)
        textCart.setTextColor(inactiveColor)
        textProfile.setTextColor(inactiveColor)

        // Set active
        when (index) {
            0 -> {
                iconHome.setColorFilter(activeColor)
                textHome.setTextColor(activeColor)
            }
            1 -> {
                iconOrders.setColorFilter(activeColor)
                textOrders.setTextColor(activeColor)
            }
            2 -> {
                iconStart.setColorFilter(activeColor)
                textStart.setTextColor(activeColor)
            }
            3 -> {
                iconCart.setColorFilter(activeColor)
                textCart.setTextColor(activeColor)
            }
            4 -> {
                iconProfile.setColorFilter(activeColor)
                textProfile.setTextColor(activeColor)
            }
        }
    }

    private fun updateBalanceDisplay() {
        if (sessionManager.isLoggedIn()) {
            val userId = sessionManager.getUserId()
            val (points, coins) = dbHelper.getUserPoints(userId)
            tvPointBalance.text = points.toString()
            tvCoinBalance.text = coins.toString()
        } else {
            tvCoinBalance.text = "0"
            tvPointBalance.text = "0"
        }
    }

    private fun checkLoginRequired(): Boolean {
        if (!sessionManager.isLoggedIn()) {
            AlertDialog.Builder(this)
                .setTitle(getString(R.string.login_required_title))
                .setMessage(getString(R.string.login_required_message))
                .setPositiveButton(getString(R.string.btn_login)) { _, _ ->
                    startActivity(Intent(this, LoginActivity::class.java))
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
            return false
        }
        return true
    }

    private fun requestPermissions() {
        val permissions = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.CAMERA
        )

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                LOCATION_PERMISSION_REQUEST
            )
        }
    }

    private fun setupNotificationReminder() {
        // Schedule daily reminder at 6:30 AM
        if (sessionManager.isLoggedIn()) {
            NotificationScheduler.scheduleReminder(this, 6, 30)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "✅ Izin lokasi diberikan", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "⚠️ Izin lokasi ditolak", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        setActiveNav(0)
        updateBalanceDisplay()

        // Resume banner auto-scroll
        bannerRunnable?.let { handler.postDelayed(it, 4000) }
    }

    override fun onPause() {
        super.onPause()
        // Stop banner auto-scroll to prevent memory leak
        bannerRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up all callbacks
        handler.removeCallbacksAndMessages(null)
    }
}