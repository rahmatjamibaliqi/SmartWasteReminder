package com.example.smartwastereminder

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.adapters.ReportAdapter
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.utils.SessionManager

class HistoryActivity : AppCompatActivity() {

    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: ReportAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.history_title)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)

        initViews()
        loadHistory()
    }

    private fun initViews() {
        rvHistory = findViewById(R.id.rvHistory)
        tvEmptyState = findViewById(R.id.tvEmptyState)

        rvHistory.layoutManager = LinearLayoutManager(this)
    }

    private fun loadHistory() {
        val userId = sessionManager.getUserId()
        val reports = dbHelper.getReportsByUserId(userId)

        if (reports.isEmpty()) {
            rvHistory.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
        } else {
            rvHistory.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE

            adapter = ReportAdapter(reports)
            rvHistory.adapter = adapter
        }
    }

    // TAMBAHKAN INI: Refresh saat kembali ke activity
    override fun onResume() {
        super.onResume()
        loadHistory() // Refresh data
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}