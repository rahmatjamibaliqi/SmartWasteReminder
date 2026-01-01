package com.example.smartwastereminder

import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.PickupSchedule
import com.example.smartwastereminder.utils.FirebaseSyncHelper
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class PickupTrackingActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var dbHelper: DatabaseHelper

    private lateinit var tvOfficerName: TextView
    private lateinit var tvOfficerPhone: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvEstimatedTime: TextView
    private lateinit var tvDistance: TextView
    private lateinit var cardOfficerInfo: CardView

    private var scheduleId: Int = -1
    private var officerMarker: Marker? = null
    private var destinationMarker: Marker? = null
    private var routeLine: Polyline? = null

    private val handler = Handler(Looper.getMainLooper())
    private var updateRunnable: Runnable? = null
    private var isCompleted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pickup_tracking)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Tracking Petugas"

        dbHelper = DatabaseHelper(this)
        scheduleId = intent.getIntExtra("schedule_id", -1)

        initViews()
        setupMap()
    }

    private fun initViews() {
        tvOfficerName = findViewById(R.id.tvOfficerName)
        tvOfficerPhone = findViewById(R.id.tvOfficerPhone)
        tvStatus = findViewById(R.id.tvStatus)
        tvEstimatedTime = findViewById(R.id.tvEstimatedTime)
        tvDistance = findViewById(R.id.tvDistance)
        cardOfficerInfo = findViewById(R.id.cardOfficerInfo)
    }

    private fun setupMap() {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isCompassEnabled = true

        loadScheduleData()
        startLocationUpdates()
    }

    private fun loadScheduleData() {
        if (scheduleId == -1) {
            Toast.makeText(this, "Jadwal tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val schedule: PickupSchedule? = dbHelper.getPickupScheduleById(scheduleId)

        if (schedule != null) {
            // Update UI
            tvOfficerName.text = "🚚 ${schedule.officerName}"
            tvOfficerPhone.text = "📞 ${schedule.officerPhone}"
            tvEstimatedTime.text = "⏰ ${schedule.estimatedTime}"

            updateStatus(schedule.status)

            // Add markers
            val officerLocation = LatLng(schedule.officerLatitude, schedule.officerLongitude)
            val pickupLocation = LatLng(schedule.pickupLatitude, schedule.pickupLongitude)

            officerMarker = mMap.addMarker(
                MarkerOptions()
                    .position(officerLocation)
                    .title("Petugas: ${schedule.officerName}")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
            )

            destinationMarker = mMap.addMarker(
                MarkerOptions()
                    .position(pickupLocation)
                    .title("Lokasi Sampah")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
            )

            // Draw route line
            routeLine = mMap.addPolyline(
                PolylineOptions()
                    .add(officerLocation, pickupLocation)
                    .width(10f)
                    .color(Color.BLUE)
                    .geodesic(true)
            )

            // Calculate distance
            val distance = calculateDistance(
                schedule.officerLatitude, schedule.officerLongitude,
                schedule.pickupLatitude, schedule.pickupLongitude
            )
            tvDistance.text = "📍 ${String.format("%.2f", distance)} km"

            // Move camera to show both markers
            val bounds = LatLngBounds.builder()
                .include(officerLocation)
                .include(pickupLocation)
                .build()

            mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 150))
        } else {
            Toast.makeText(this, "Jadwal tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun updateStatus(status: String) {
        val statusText = when (status) {
            "scheduled" -> "📋 Dijadwalkan"
            "on_the_way" -> "🚚 Sedang Menuju"
            "arrived" -> "✅ Sudah Tiba"
            "completed" -> "✅ Selesai"
            else -> "❓ Unknown"
        }

        val statusColor = when (status) {
            "scheduled" -> Color.parseColor("#FF9800")
            "on_the_way" -> Color.parseColor("#2196F3")
            "arrived" -> Color.parseColor("#4CAF50")
            "completed" -> Color.parseColor("#4CAF50")
            else -> Color.parseColor("#9E9E9E")
        }

        tvStatus.text = statusText
        tvStatus.setTextColor(statusColor)
    }

    private fun startLocationUpdates() {
        // Update setiap 3 detik (lebih cepat untuk demo)
        updateRunnable = object : Runnable {
            override fun run() {
                if (!isCompleted) {
                    simulateOfficerMovement()
                    handler.postDelayed(this, 3000) // 3 detik
                }
            }
        }
        handler.post(updateRunnable!!)
    }

    private fun simulateOfficerMovement() {
        val schedule: PickupSchedule? = dbHelper.getPickupScheduleById(scheduleId)
        if (schedule == null) return

        val officerLat = schedule.officerLatitude
        val officerLng = schedule.officerLongitude
        val destLat = schedule.pickupLatitude
        val destLng = schedule.pickupLongitude

        // Calculate current distance
        val currentDistance = calculateDistance(officerLat, officerLng, destLat, destLng)

        // Check if already arrived (within 50 meters)
        if (currentDistance < 0.05) {
            markAsCompleted()
            return
        }

        // Move 15% closer (lebih cepat dari sebelumnya)
        val newLat = officerLat + (destLat - officerLat) * 0.15
        val newLng = officerLng + (destLng - officerLng) * 0.15

        // Update database
        dbHelper.updateOfficerLocation(scheduleId, newLat, newLng)

        // Sync to Firestore (optional)
        FirebaseSyncHelper.updatePickupStatusInFirestore(scheduleId, schedule.status)

        // Update marker
        val newPosition = LatLng(newLat, newLng)
        officerMarker?.position = newPosition

        // Update route line
        routeLine?.remove()
        routeLine = mMap.addPolyline(
            PolylineOptions()
                .add(newPosition, LatLng(destLat, destLng))
                .width(10f)
                .color(Color.BLUE)
                .geodesic(true)
        )

        // Update distance
        val distance = calculateDistance(newLat, newLng, destLat, destLng)
        tvDistance.text = "📍 ${String.format("%.2f", distance)} km"

        // Update status based on distance
        val newStatus = when {
            distance < 0.1 -> "arrived" // < 100 meters
            distance < 1.0 -> "on_the_way" // < 1 km
            else -> "scheduled"
        }

        if (newStatus != schedule.status) {
            dbHelper.updatePickupStatus(scheduleId, newStatus)
            FirebaseSyncHelper.updatePickupStatusInFirestore(scheduleId, newStatus)
            updateStatus(newStatus)

            if (newStatus == "arrived") {
                Toast.makeText(this, "🎉 Petugas sudah tiba!", Toast.LENGTH_LONG).show()
            } else if (newStatus == "on_the_way") {
                Toast.makeText(this, "🚚 Petugas sedang dalam perjalanan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun markAsCompleted() {
        if (isCompleted) return
        isCompleted = true

        // Update status ke completed
        dbHelper.updatePickupStatus(scheduleId, "completed")

        // Update report status juga
        val schedule = dbHelper.getPickupScheduleById(scheduleId)
        schedule?.let {
            dbHelper.updateReportStatus(it.reportId, "Selesai")
        }

        // Sync to Firestore
        FirebaseSyncHelper.updatePickupStatusInFirestore(scheduleId, "completed")

        updateStatus("completed")

        Toast.makeText(
            this,
            "✅ Pengambilan selesai! Terima kasih atas laporannya.",
            Toast.LENGTH_LONG
        ).show()

        // Stop updates
        updateRunnable?.let { handler.removeCallbacks(it) }

        // Kembali ke ScheduleActivity setelah 3 detik
        handler.postDelayed({
            setResult(RESULT_OK) // Notify ScheduleActivity to refresh
            finish()
        }, 3000)
    }

    private fun calculateDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val earthRadius = 6371.0 // km

        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)

        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLng / 2) * sin(dLng / 2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return earthRadius * c
    }

    override fun onPause() {
        super.onPause()
        updateRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onResume() {
        super.onResume()
        if (!isCompleted) {
            updateRunnable?.let { handler.post(it) }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}