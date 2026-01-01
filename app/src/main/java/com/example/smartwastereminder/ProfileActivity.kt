package com.example.smartwastereminder

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.utils.NotificationScheduler
import com.example.smartwastereminder.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth

class ProfileActivity : AppCompatActivity() {

    private lateinit var tvUsername: TextView
    private lateinit var tvEmail: TextView
    private lateinit var tvRtRw: TextView
    private lateinit var tvAddress: TextView
    private lateinit var tvPoints: TextView
    private lateinit var tvCoins: TextView
    private lateinit var btnLogout: Button
    private lateinit var tvLoginPrompt: TextView
    private lateinit var btnLogin: Button

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.profile_title)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        auth = FirebaseAuth.getInstance()

        initViews()
        loadUserData()
    }

    private fun initViews() {
        tvUsername = findViewById(R.id.tvUsername)
        tvEmail = findViewById(R.id.tvEmail)
        tvRtRw = findViewById(R.id.tvRtRw)
        tvAddress = findViewById(R.id.tvAddress)
        tvPoints = findViewById(R.id.tvPoints)
        tvCoins = findViewById(R.id.tvCoins)
        btnLogout = findViewById(R.id.btnLogout)
        tvLoginPrompt = findViewById(R.id.tvLoginPrompt)
        btnLogin = findViewById(R.id.btnLogin)

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }

        btnLogin.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun loadUserData() {
        if (sessionManager.isLoggedIn()) {
            // User is logged in - show profile
            showLoggedInView()

            val userId = sessionManager.getUserId()
            val user = dbHelper.getUserById(userId)

            if (user != null) {
                tvUsername.text = "👤 ${user.username}"
                tvEmail.text = "📧 ${user.email}"
                tvRtRw.text = "🏘️ RT ${user.rt} / RW ${user.rw}"
                tvAddress.text = "📍 ${user.address}"

                // Load points & coins
                val (points, coins) = dbHelper.getUserPoints(userId)
                tvPoints.text = "🎯 $points Poin"
                tvCoins.text = "🪙 $coins Koin"
            } else {
                // User not found in database - session invalid
                Toast.makeText(this, "⚠️ Data user tidak ditemukan", Toast.LENGTH_SHORT).show()
                sessionManager.logout()
                auth.signOut()
                showLoggedOutView()
            }
        } else {
            // User not logged in - show login prompt
            showLoggedOutView()
        }
    }

    private fun showLoggedInView() {
        tvUsername.visibility = View.VISIBLE
        tvEmail.visibility = View.VISIBLE
        tvRtRw.visibility = View.VISIBLE
        tvAddress.visibility = View.VISIBLE
        tvPoints.visibility = View.VISIBLE
        tvCoins.visibility = View.VISIBLE
        btnLogout.visibility = View.VISIBLE

        tvLoginPrompt.visibility = View.GONE
        btnLogin.visibility = View.GONE
    }

    private fun showLoggedOutView() {
        tvUsername.visibility = View.GONE
        tvEmail.visibility = View.GONE
        tvRtRw.visibility = View.GONE
        tvAddress.visibility = View.GONE
        tvPoints.visibility = View.GONE
        tvCoins.visibility = View.GONE
        btnLogout.visibility = View.GONE

        tvLoginPrompt.visibility = View.VISIBLE
        btnLogin.visibility = View.VISIBLE
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.logout_title))
            .setMessage(getString(R.string.logout_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                performLogout()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }

    private fun performLogout() {
        // Cancel scheduled notifications
        NotificationScheduler.cancelReminder(this)

        // Clear session
        sessionManager.logout()

        // Sign out from Firebase
        auth.signOut()

        Toast.makeText(this, getString(R.string.logout_success), Toast.LENGTH_SHORT).show()

        // Navigate to MainActivity
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when returning from other activities
        loadUserData()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}