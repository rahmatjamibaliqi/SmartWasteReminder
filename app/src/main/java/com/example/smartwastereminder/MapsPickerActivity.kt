package com.example.smartwastereminder

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.util.Locale

class MapsPickerActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var selectedLatLng: LatLng? = null
    private var selectedAddress: String = ""
    private var isLocationDetected = false

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps_picker)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.map_picker_title)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Setup location callback
        setupLocationCallback()

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        findViewById<Button>(R.id.btnConfirm).setOnClickListener {
            confirmLocation()
        }

        findViewById<Button>(R.id.btnFindMe).setOnClickListener {
            isLocationDetected = false // Reset flag
            requestCurrentLocation()
        }
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                super.onLocationResult(locationResult)

                if (!isLocationDetected) {
                    locationResult.lastLocation?.let { location ->
                        isLocationDetected = true
                        onLocationReceived(location)

                        // Stop requesting updates after first location
                        stopLocationUpdates()
                    }
                }
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // Enable zoom controls
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isMyLocationButtonEnabled = true
        mMap.uiSettings.isCompassEnabled = true
        mMap.uiSettings.isZoomGesturesEnabled = true
        mMap.uiSettings.isScrollGesturesEnabled = true

        // Check permission
        if (checkLocationPermission()) {
            enableMyLocation()
            requestCurrentLocation()
        } else {
            requestLocationPermission()
        }

        // Set map click listener
        mMap.setOnMapClickListener { latLng ->
            onMapClicked(latLng)
        }

        // My Location button listener
        mMap.setOnMyLocationButtonClickListener {
            requestCurrentLocation()
            false // Return false to allow default behavior
        }
    }

    private fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST
        )
    }

    private fun enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // Enable My Location layer
        mMap.isMyLocationEnabled = true
    }

    private fun requestCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestLocationPermission()
            return
        }

        Toast.makeText(this, getString(R.string.finding_location), Toast.LENGTH_SHORT).show()

        // Try last known location first
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                onLocationReceived(location)
            } else {
                // Request fresh location if last location is null
                requestFreshLocation()
            }
        }.addOnFailureListener {
            // If failed, request fresh location
            requestFreshLocation()
        }
    }

    private fun requestFreshLocation() {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000 // 5 seconds interval
        ).apply {
            setMinUpdateIntervalMillis(2000) // 2 seconds
            setMaxUpdateDelayMillis(10000) // 10 seconds max delay
            setWaitForAccurateLocation(false)
        }.build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )

        Toast.makeText(
            this,
            getString(R.string.waiting_gps),
            Toast.LENGTH_LONG
        ).show()
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    private fun onLocationReceived(location: Location) {
        val currentLatLng = LatLng(location.latitude, location.longitude)

        // Move camera to current location
        mMap.animateCamera(
            CameraUpdateFactory.newLatLngZoom(currentLatLng, 17f),
            1000,
            null
        )

        // Auto-select current location
        onMapClicked(currentLatLng)

        Toast.makeText(
            this,
            getString(R.string.location_detected),
            Toast.LENGTH_LONG
        ).show()
    }

    private fun onMapClicked(latLng: LatLng) {
        // Clear previous marker
        mMap.clear()

        // Add new marker
        mMap.addMarker(
            MarkerOptions()
                .position(latLng)
                .title("Lokasi Terpilih")
        )

        // Save selected location
        selectedLatLng = latLng

        // Get address from coordinates
        getAddressFromLatLng(latLng)
    }

    private fun getAddressFromLatLng(latLng: LatLng) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(
                latLng.latitude,
                latLng.longitude,
                1
            )

            selectedAddress = if (!addresses.isNullOrEmpty()) {
                addresses[0].getAddressLine(0) ?: "${latLng.latitude}, ${latLng.longitude}"
            } else {
                "${latLng.latitude}, ${latLng.longitude}"
            }

            Toast.makeText(
                this,
                "📍 $selectedAddress",
                Toast.LENGTH_SHORT
            ).show()

        } catch (e: Exception) {
            selectedAddress = "${latLng.latitude}, ${latLng.longitude}"
            Toast.makeText(
                this,
                "Koordinat: $selectedAddress",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun confirmLocation() {
        if (selectedLatLng == null) {
            Toast.makeText(
                this,
                getString(R.string.select_location_first),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val resultIntent = Intent()
        resultIntent.putExtra("lat", selectedLatLng!!.latitude)
        resultIntent.putExtra("lng", selectedLatLng!!.longitude)
        resultIntent.putExtra("address", selectedAddress)

        setResult(RESULT_OK, resultIntent)
        finish()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                enableMyLocation()
                requestCurrentLocation()

                Toast.makeText(
                    this,
                    getString(R.string.location_granted),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    getString(R.string.location_denied),
                    Toast.LENGTH_LONG
                ).show()

                // Default to Yogyakarta
                val yogyakarta = LatLng(-7.7956, 110.3695)
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(yogyakarta, 13f))
            }
        }
    }

    override fun onPause() {
        super.onPause()
        stopLocationUpdates()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}