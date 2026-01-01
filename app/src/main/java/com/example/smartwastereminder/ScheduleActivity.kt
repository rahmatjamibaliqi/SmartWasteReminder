package com.example.smartwastereminder

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.smartwastereminder.adapters.PickupScheduleAdapter
import com.example.smartwastereminder.adapters.ScheduleAdapter
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.PickupSchedule
import com.example.smartwastereminder.utils.SessionManager

class ScheduleActivity : AppCompatActivity() {

    private lateinit var rvSchedule: RecyclerView
    private lateinit var rvPickupSchedule: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var tvUserInfo: TextView
    private lateinit var tvPickupTitle: TextView
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var scheduleAdapter: ScheduleAdapter
    private lateinit var pickupAdapter: PickupScheduleAdapter

    // Launcher untuk tracking activity
    private val trackingLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Refresh data setelah tracking selesai
            loadPickupSchedules()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_schedule)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.schedule_title)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)

        initViews()
        loadSchedules()
        loadPickupSchedules()
    }

    private fun initViews() {
        rvSchedule = findViewById(R.id.rvSchedule)
        rvPickupSchedule = findViewById(R.id.rvPickupSchedule)
        tvEmptyState = findViewById(R.id.tvEmptyState)
        tvUserInfo = findViewById(R.id.tvUserInfo)
        tvPickupTitle = findViewById(R.id.tvPickupTitle)

        rvSchedule.layoutManager = LinearLayoutManager(this)
        rvPickupSchedule.layoutManager = LinearLayoutManager(this)
    }

    private fun loadSchedules() {
        val userId = sessionManager.getUserId()
        val user = dbHelper.getUserById(userId)

        if (user != null && user.rt.isNotEmpty() && user.rw.isNotEmpty()) {
            tvUserInfo.text = "📍 Jadwal Rutin - RT ${user.rt} / RW ${user.rw}"

            val schedules = dbHelper.getSchedulesByRTRW(user.rt, user.rw)

            if (schedules.isEmpty()) {
                rvSchedule.visibility = View.GONE
            } else {
                rvSchedule.visibility = View.VISIBLE
                scheduleAdapter = ScheduleAdapter(schedules)
                rvSchedule.adapter = scheduleAdapter
            }
        } else {
            tvUserInfo.text = "📍 Jadwal Rutin - Data RT/RW belum lengkap"
            rvSchedule.visibility = View.GONE
        }
    }

    private fun loadPickupSchedules() {
        val userId = sessionManager.getUserId()

        // GUNAKAN METHOD BARU: getActivePickupSchedulesByUserId (hanya yang belum completed)
        val activePickups = dbHelper.getActivePickupSchedulesByUserId(userId)

        if (activePickups.isEmpty()) {
            tvPickupTitle.visibility = View.GONE
            rvPickupSchedule.visibility = View.GONE

            // Show empty state only if both lists are empty
            if (rvSchedule.visibility == View.GONE) {
                tvEmptyState.visibility = View.VISIBLE
                tvEmptyState.text = "Belum ada jadwal penjemputan aktif"
            }
        } else {
            tvPickupTitle.visibility = View.VISIBLE
            tvPickupTitle.text = "🚚 Jadwal Penjemputan Aktif (${activePickups.size})"
            rvPickupSchedule.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE

            pickupAdapter = PickupScheduleAdapter(activePickups) { schedule: PickupSchedule ->
                // On click -> Open tracking dengan launcher
                val intent = Intent(this, PickupTrackingActivity::class.java)
                intent.putExtra("schedule_id", schedule.id)
                trackingLauncher.launch(intent)
            }
            rvPickupSchedule.adapter = pickupAdapter
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh data when back from tracking
        loadPickupSchedules()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}