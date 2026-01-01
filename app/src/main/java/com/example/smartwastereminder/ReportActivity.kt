package com.example.smartwastereminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.PickupSchedule
import com.example.smartwastereminder.models.Report
import com.example.smartwastereminder.utils.FirebaseSyncHelper
import com.example.smartwastereminder.utils.SessionManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

class ReportActivity : AppCompatActivity() {

    // ... (semua variable dan launcher tetap sama)

    private lateinit var ivPhoto: ImageView
    private lateinit var btnTakePhoto: Button
    private lateinit var btnPickLocation: Button
    private lateinit var tvLocation: TextView
    private lateinit var etDescription: EditText
    private lateinit var btnSubmit: Button
    private lateinit var tvStatus: TextView

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var capturedImage: Bitmap? = null
    private var currentLatitude: Double = 0.0
    private var currentLongitude: Double = 0.0
    private var currentAddress: String = ""
    private var isLocationObtained = false

    companion object {
        private const val TAG = "ReportActivity"
        private const val LOCATION_PERMISSION_REQUEST = 1001
        private const val CAMERA_PERMISSION_REQUEST = 1002
    }

    // Camera launcher
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            if (imageBitmap != null) {
                capturedImage = imageBitmap
                ivPhoto.setImageBitmap(imageBitmap)
                ivPhoto.visibility = View.VISIBLE
                Log.d(TAG, "Image captured successfully")
            }
        }
    }

    // Location picker launcher
    private val locationPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.let { data ->
                currentLatitude = data.getDoubleExtra("latitude", 0.0)
                currentLongitude = data.getDoubleExtra("longitude", 0.0)
                currentAddress = data.getStringExtra("address") ?: "Lokasi dipilih"
                tvLocation.text = currentAddress
                isLocationObtained = true
                Log.d(TAG, "Location picked: $currentAddress")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            setContentView(R.layout.activity_report)

            supportActionBar?.setDisplayHomeAsUpEnabled(true)
            supportActionBar?.title = "Laporan Sampah"

            dbHelper = DatabaseHelper(this)
            sessionManager = SessionManager(this)
            fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

            initViews()
            setupListeners()
            getCurrentLocation()

            Log.d(TAG, "ReportActivity created successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error in onCreate: ${e.message}", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initViews() {
        try {
            ivPhoto = findViewById(R.id.ivPhoto)
            btnTakePhoto = findViewById(R.id.btnTakePhoto)
            btnPickLocation = findViewById(R.id.btnPickLocation)
            tvLocation = findViewById(R.id.tvLocation)
            etDescription = findViewById(R.id.etDescription)
            btnSubmit = findViewById(R.id.btnSubmit)
            tvStatus = findViewById(R.id.tvStatus)

            ivPhoto.visibility = View.GONE
            tvStatus.visibility = View.GONE

            Log.d(TAG, "All views initialized successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing views: ${e.message}", e)
            throw e
        }
    }

    private fun setupListeners() {
        btnTakePhoto.setOnClickListener {
            if (checkCameraPermission()) {
                openCamera()
            } else {
                requestCameraPermission()
            }
        }

        btnPickLocation.setOnClickListener {
            try {
                val intent = Intent(this, MapsPickerActivity::class.java)
                intent.putExtra("currentLat", currentLatitude)
                intent.putExtra("currentLng", currentLongitude)
                locationPickerLauncher.launch(intent)
            } catch (e: Exception) {
                Log.e(TAG, "MapsPickerActivity not found: ${e.message}")
                Toast.makeText(
                    this,
                    "Fitur pilih lokasi belum tersedia. Menggunakan lokasi saat ini.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        btnSubmit.setOnClickListener {
            submitReport()
        }
    }

    private fun checkCameraPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_REQUEST
        )
    }

    private fun openCamera() {
        try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            cameraLauncher.launch(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Error opening camera: ${e.message}", e)
            Toast.makeText(this, "Gagal membuka kamera", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                LOCATION_PERMISSION_REQUEST
            )
            return
        }

        tvLocation.text = "📍 Mendapatkan lokasi..."

        val cancellationTokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location: Location? ->
            if (location != null) {
                currentLatitude = location.latitude
                currentLongitude = location.longitude
                isLocationObtained = true
                getAddressFromLocation(location.latitude, location.longitude)
                Log.d(TAG, "✅ Location obtained: $currentLatitude, $currentLongitude")
            } else {
                getLastKnownLocation()
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "Failed to get current location: ${e.message}", e)
            getLastKnownLocation()
        }
    }

    private fun getLastKnownLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                currentLatitude = location.latitude
                currentLongitude = location.longitude
                isLocationObtained = true
                getAddressFromLocation(location.latitude, location.longitude)
                Log.d(TAG, "✅ Last location obtained: $currentLatitude, $currentLongitude")
            } else {
                Log.w(TAG, "⚠️ No location available")
                tvLocation.text = "⚠️ GPS tidak aktif. Silakan aktifkan GPS atau pilih lokasi manual"
                isLocationObtained = false

                Toast.makeText(
                    this,
                    "GPS tidak aktif. Aktifkan GPS atau pilih lokasi di peta",
                    Toast.LENGTH_LONG
                ).show()
            }
        }.addOnFailureListener { e ->
            Log.e(TAG, "❌ Failed to get last location: ${e.message}", e)
            tvLocation.text = "❌ Gagal mendapatkan lokasi. Pilih lokasi di peta"
            isLocationObtained = false
        }
    }

    private fun getAddressFromLocation(lat: Double, lng: Double) {
        try {
            val geocoder = android.location.Geocoder(this, java.util.Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            if (!addresses.isNullOrEmpty()) {
                currentAddress = addresses[0].getAddressLine(0) ?: "Lat: $lat, Lng: $lng"
                tvLocation.text = "📍 $currentAddress"
            } else {
                currentAddress = "Lat: $lat, Lng: $lng"
                tvLocation.text = "📍 $currentAddress"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Geocoder error: ${e.message}", e)
            currentAddress = "Lat: $lat, Lng: $lng"
            tvLocation.text = "📍 $currentAddress"
        }
    }

    private fun submitReport() {
        val description = etDescription.text.toString().trim()

        if (description.isEmpty()) {
            Toast.makeText(this, "❌ Mohon isi deskripsi laporan", Toast.LENGTH_SHORT).show()
            return
        }

        if (!isLocationObtained || (currentLatitude == 0.0 && currentLongitude == 0.0)) {
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                Toast.makeText(
                    this,
                    "⏳ Mencoba mendapatkan lokasi...",
                    Toast.LENGTH_SHORT
                ).show()

                val cancellationTokenSource = CancellationTokenSource()
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    cancellationTokenSource.token
                ).addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        currentLatitude = location.latitude
                        currentLongitude = location.longitude
                        isLocationObtained = true
                        getAddressFromLocation(location.latitude, location.longitude)
                        performSubmit(description)
                    } else {
                        Toast.makeText(
                            this,
                            "❌ GPS tidak aktif. Aktifkan GPS atau pilih lokasi di peta",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }.addOnFailureListener {
                    Toast.makeText(
                        this,
                        "❌ Gagal mendapatkan lokasi. Pilih lokasi di peta",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } else {
                Toast.makeText(
                    this,
                    "❌ Mohon aktifkan GPS atau pilih lokasi di peta",
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }

        performSubmit(description)
    }

    private fun performSubmit(description: String) {
        btnSubmit.isEnabled = false
        btnSubmit.text = "Mengirim..."
        tvStatus.text = "Menyimpan laporan..."
        tvStatus.visibility = View.VISIBLE

        val userId = sessionManager.getUserId()
        val currentDate = System.currentTimeMillis().toString()

        // Simpan laporan ke database
        val localReportId = dbHelper.insertReport(
            userId = userId,
            date = currentDate,
            location = currentAddress,
            latitude = currentLatitude,
            longitude = currentLongitude,
            description = description,
            image = capturedImage,
            status = "Pending"
        )

        if (localReportId != -1L) {
            tvStatus.text = "Laporan tersimpan. Membuat jadwal penjemputan..."
            Log.d(TAG, "Report saved with ID: $localReportId")

            // BUAT PICKUP SCHEDULE OTOMATIS
            createPickupSchedule(localReportId.toInt(), userId)

            val report = Report(
                id = localReportId.toInt(),
                userId = userId,
                date = currentDate,
                location = currentAddress,
                latitude = currentLatitude,
                longitude = currentLongitude,
                description = description,
                image = capturedImage,
                status = "Pending"
            )

            // Sync dengan timeout
            var hasCompleted = false

            android.os.Handler(mainLooper).postDelayed({
                if (!hasCompleted) {
                    hasCompleted = true
                    handleSuccessfulSubmit()
                }
            }, 5000)

            FirebaseSyncHelper.syncReport(
                report = report,
                onSuccess = { firebaseId ->
                    if (!hasCompleted) {
                        hasCompleted = true
                        dbHelper.updateReportFirebaseId(localReportId.toInt(), firebaseId)
                        handleSuccessfulSubmit()
                    }
                },
                onFailure = { e ->
                    if (!hasCompleted) {
                        hasCompleted = true
                        Log.e(TAG, "Firebase sync failed: ${e.message}", e)
                        handleSuccessfulSubmit()
                    }
                }
            )
        } else {
            btnSubmit.isEnabled = true
            btnSubmit.text = "Kirim Laporan"
            tvStatus.text = "❌ Gagal menyimpan laporan"
            tvStatus.visibility = View.VISIBLE
            Toast.makeText(this, "Gagal menyimpan laporan", Toast.LENGTH_SHORT).show()
            Log.e(TAG, "Failed to save report to database")
        }
    }

    /**
     * FUNGSI BARU: Buat jadwal penjemputan otomatis
     */
    private fun createPickupSchedule(reportId: Int, userId: Int) {
        // Generate random officer (simulasi)
        val officers = listOf(
            Pair("Pak Budi", "081234567890"),
            Pair("Pak Andi", "081234567891"),
            Pair("Pak Eko", "081234567892"),
            Pair("Pak Joko", "081234567893")
        )

        val selectedOfficer = officers.random()

        // Lokasi petugas (simulasi: 2-5 km dari lokasi sampah)
        val distance = Random.nextDouble(0.02, 0.05) // ~2-5 km dalam derajat
        val officerLat = currentLatitude + distance * (if (Random.nextBoolean()) 1 else -1)
        val officerLng = currentLongitude + distance * (if (Random.nextBoolean()) 1 else -1)

        // Estimasi waktu (15-45 menit)
        val estimatedMinutes = Random.nextInt(15, 45)
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.MINUTE, estimatedMinutes)

        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        val pickupSchedule = PickupSchedule(
            id = 0, // Auto-increment
            reportId = reportId,
            userId = userId,
            pickupDate = dateFormat.format(calendar.time),
            estimatedTime = "~${estimatedMinutes} menit (${timeFormat.format(calendar.time)})",
            officerName = selectedOfficer.first,
            officerPhone = selectedOfficer.second,
            officerLatitude = officerLat,
            officerLongitude = officerLng,
            status = "scheduled", // scheduled, on_the_way, arrived, completed
            pickupAddress = currentAddress,
            pickupLatitude = currentLatitude,
            pickupLongitude = currentLongitude
        )

        // Simpan ke database
        val pickupId = dbHelper.insertPickupSchedule(pickupSchedule)

        if (pickupId != -1L) {
            Log.d(TAG, "✅ Pickup schedule created with ID: $pickupId")

            // Sync to Firestore (optional)
            FirebaseSyncHelper.syncPickupSchedule(
                pickup = pickupSchedule.copy(id = pickupId.toInt()),
                onSuccess = { firebaseId ->
                    Log.d(TAG, "Pickup schedule synced to Firestore: $firebaseId")
                },
                onFailure = { e ->
                    Log.e(TAG, "Failed to sync pickup schedule: ${e.message}")
                }
            )
        } else {
            Log.e(TAG, "❌ Failed to create pickup schedule")
        }
    }

    private fun handleSuccessfulSubmit() {
        runOnUiThread {
            tvStatus.text = "✅ Laporan berhasil! Petugas akan segera menuju lokasi"
            Toast.makeText(
                this,
                "✅ Laporan dikirim! Petugas akan datang. Cek di menu Jadwal. +10 poin",
                Toast.LENGTH_LONG
            ).show()

            setResult(RESULT_OK)

            android.os.Handler(mainLooper).postDelayed({
                finish()
            }, 2000)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            CAMERA_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    openCamera()
                } else {
                    Toast.makeText(this, "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
                }
            }
            LOCATION_PERMISSION_REQUEST -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getCurrentLocation()
                } else {
                    Toast.makeText(
                        this,
                        "Izin lokasi diperlukan untuk laporan",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}