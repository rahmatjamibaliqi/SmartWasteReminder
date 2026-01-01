package com.example.smartwastereminder.utils

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.smartwastereminder.models.PickupSchedule
import com.example.smartwastereminder.models.RecyclingPoint
import com.example.smartwastereminder.models.Report
import com.example.smartwastereminder.models.Schedule
import com.example.smartwastereminder.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream

object FirebaseSyncHelper {

    private const val TAG = "FirebaseSync"
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // ========================== USER SYNC ==========================

    /**
     * Update pickup status in Firestore (untuk tracking)
     */
    fun updatePickupStatusInFirestore(scheduleId: Int, status: String) {
        firestore.collection("pickup_schedules")
            .document(scheduleId.toString())
            .update("status", status)
            .addOnFailureListener {
                // Silent fail - will sync later
                Log.w(TAG, "Failed to update pickup status: ${it.message}")
            }
    }

    /**
     * Sync user data ke Firestore setelah register
     */
    fun syncUserToFirebase(user: User, onSuccess: () -> Unit = {}, onFailure: (Exception) -> Unit = {}) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Log.e(TAG, "No authenticated user")
            onFailure(Exception("User not authenticated"))
            return
        }

        val userData = hashMapOf(
            "userId" to user.id,
            "username" to user.username,
            "email" to user.email,
            "rt" to user.rt,
            "rw" to user.rw,
            "address" to user.address,
            "points" to 0,
            "totalReports" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("users")
            .document(currentUser.uid)
            .set(userData, SetOptions.merge())
            .addOnSuccessListener {
                Log.d(TAG, "User synced successfully: ${user.email}")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to sync user: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Update user profile di Firestore
     */
    fun updateUserProfile(
        username: String,
        rt: String,
        rw: String,
        address: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        val updates = hashMapOf<String, Any>(
            "username" to username,
            "rt" to rt,
            "rw" to rw,
            "address" to address,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("users")
            .document(currentUser.uid)
            .update(updates)
            .addOnSuccessListener {
                Log.d(TAG, "Profile updated successfully")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update profile: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Get user data from Firestore
     */
    fun getUserFromFirebase(
        onSuccess: (Map<String, Any>?) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    onSuccess(document.data)
                } else {
                    onSuccess(null)
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get user: ${e.message}")
                onFailure(e)
            }
    }

    // ========================== REPORT SYNC ==========================

    /**
     * Sync report ke Firestore
     */
    fun syncReport(
        report: Report,
        onSuccess: (String) -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Log.e(TAG, "No authenticated user for report sync")
            onFailure(Exception("User not authenticated"))
            return
        }

        // Convert Bitmap to Base64 if exists
        val imageBase64 = report.image?.let { bitmap ->
            try {
                val baos = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                val imageBytes = baos.toByteArray()
                Base64.encodeToString(imageBytes, Base64.DEFAULT)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to convert image: ${e.message}")
                null
            }
        }

        val reportData = hashMapOf(
            "localId" to report.id,
            "userId" to report.userId,
            "date" to report.date,
            "location" to report.location,
            "latitude" to report.latitude,
            "longitude" to report.longitude,
            "description" to report.description,
            "imageBase64" to imageBase64,
            "status" to report.status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("reports")
            .add(reportData)
            .addOnSuccessListener { documentRef ->
                Log.d(TAG, "Report synced with ID: ${documentRef.id}")

                // Update user stats
                incrementUserReportCount()
                addUserPoints(10) // 10 points per report

                onSuccess(documentRef.id)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to sync report: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Update report status di Firestore
     */
    fun updateReportStatus(
        firebaseReportId: String,
        newStatus: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("reports")
            .document(firebaseReportId)
            .update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener {
                Log.d(TAG, "Report status updated to: $newStatus")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update report status: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Get all reports from Firestore
     */
    fun getReportsFromFirebase(
        onSuccess: (List<Map<String, Any>>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("reports")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                val reports = documents.map { it.data }
                onSuccess(reports)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get reports: ${e.message}")
                onFailure(e)
            }
    }

    // ========================== PICKUP SCHEDULE SYNC ==========================

    /**
     * Sync pickup schedule ke Firestore
     */
    fun syncPickupSchedule(
        pickup: PickupSchedule,
        onSuccess: (String) -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        val pickupData = hashMapOf(
            "localId" to pickup.id,
            "reportId" to pickup.reportId,
            "userId" to pickup.userId,
            "pickupDate" to pickup.pickupDate,
            "estimatedTime" to pickup.estimatedTime,
            "officerName" to pickup.officerName,
            "officerPhone" to pickup.officerPhone,
            "officerLatitude" to pickup.officerLatitude,
            "officerLongitude" to pickup.officerLongitude,
            "status" to pickup.status,
            "pickupAddress" to pickup.pickupAddress,
            "pickupLatitude" to pickup.pickupLatitude,
            "pickupLongitude" to pickup.pickupLongitude,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("pickups")
            .add(pickupData)
            .addOnSuccessListener { documentRef ->
                Log.d(TAG, "Pickup synced with ID: ${documentRef.id}")
                onSuccess(documentRef.id)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to sync pickup: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Update pickup status (untuk tracking real-time)
     */
    fun updatePickupStatus(
        firebasePickupId: String,
        status: String,
        officerLat: Double? = null,
        officerLng: Double? = null,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val currentUser = auth.currentUser ?: return

        val updates = mutableMapOf<String, Any>(
            "status" to status,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        officerLat?.let { updates["officerLatitude"] = it }
        officerLng?.let { updates["officerLongitude"] = it }

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("pickups")
            .document(firebasePickupId)
            .update(updates)
            .addOnSuccessListener {
                Log.d(TAG, "Pickup status updated to: $status")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to update pickup status: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Listen to pickup updates (real-time tracking)
     */
    fun listenToPickupUpdates(
        firebasePickupId: String,
        onUpdate: (Map<String, Any>?) -> Unit
    ) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .collection("pickups")
            .document(firebasePickupId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Listen failed: ${error.message}")
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    onUpdate(snapshot.data)
                } else {
                    onUpdate(null)
                }
            }
    }

    // ========================== SCHEDULE SYNC ==========================

    /**
     * Get schedules from Firestore (shared untuk semua RT/RW)
     */
    fun getSchedulesFromFirebase(
        rt: String,
        rw: String,
        onSuccess: (List<Map<String, Any>>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        firestore.collection("schedules")
            .whereEqualTo("rt", rt)
            .whereEqualTo("rw", rw)
            .get()
            .addOnSuccessListener { documents ->
                val schedules = documents.map { it.data }
                onSuccess(schedules)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get schedules: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Sync schedule ke Firestore (untuk admin)
     */
    fun syncSchedule(
        schedule: Schedule,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val scheduleData = hashMapOf(
            "localId" to schedule.id,
            "rt" to schedule.rt,
            "rw" to schedule.rw,
            "day" to schedule.day,
            "time" to schedule.time,
            "wasteType" to schedule.wasteType,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("schedules")
            .add(scheduleData)
            .addOnSuccessListener {
                Log.d(TAG, "Schedule synced successfully")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to sync schedule: ${e.message}")
                onFailure(e)
            }
    }

    // ========================== RECYCLING POINTS SYNC ==========================

    /**
     * Get recycling points from Firestore
     */
    fun getRecyclingPointsFromFirebase(
        onSuccess: (List<Map<String, Any>>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        firestore.collection("recyclingPoints")
            .get()
            .addOnSuccessListener { documents ->
                val points = documents.map { it.data }
                onSuccess(points)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get recycling points: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Sync recycling point ke Firestore (untuk admin)
     */
    fun syncRecyclingPoint(
        point: RecyclingPoint,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val pointData = hashMapOf(
            "localId" to point.id,
            "name" to point.name,
            "latitude" to point.latitude,
            "longitude" to point.longitude,
            "type" to point.type,
            "address" to point.address,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("recyclingPoints")
            .add(pointData)
            .addOnSuccessListener {
                Log.d(TAG, "Recycling point synced successfully")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to sync recycling point: ${e.message}")
                onFailure(e)
            }
    }

    // ========================== POINTS & GAMIFICATION ==========================

    /**
     * Add points to user
     */
    fun addUserPoints(points: Int, onSuccess: () -> Unit = {}) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .update("points", FieldValue.increment(points.toLong()))
            .addOnSuccessListener {
                Log.d(TAG, "Added $points points to user")
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to add points: ${e.message}")
            }
    }

    /**
     * Increment user report count
     */
    private fun incrementUserReportCount() {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .update("totalReports", FieldValue.increment(1))
            .addOnSuccessListener {
                Log.d(TAG, "Incremented report count")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to increment report count: ${e.message}")
            }
    }

    /**
     * Get user points
     */
    fun getUserPoints(onSuccess: (Int) -> Unit, onFailure: (Exception) -> Unit = {}) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users")
            .document(currentUser.uid)
            .get()
            .addOnSuccessListener { document ->
                val points = document.getLong("points")?.toInt() ?: 0
                onSuccess(points)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get points: ${e.message}")
                onFailure(e)
            }
    }

    /**
     * Get leaderboard (top users by points)
     */
    fun getLeaderboard(
        limit: Int = 10,
        onSuccess: (List<Map<String, Any>>) -> Unit,
        onFailure: (Exception) -> Unit = {}
    ) {
        firestore.collection("users")
            .orderBy("points", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get()
            .addOnSuccessListener { documents ->
                val leaderboard = documents.map { it.data }
                onSuccess(leaderboard)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to get leaderboard: ${e.message}")
                onFailure(e)
            }
    }

    // ========================== OFFLINE SYNC ==========================

    /**
     * Check if there are pending syncs
     */
    fun hasPendingSyncs(): Boolean {
        // Firestore handles offline sync automatically
        // This is for manual checking if needed
        return false
    }

    /**
     * Force sync all pending data
     */
    fun forceSyncAll(onComplete: () -> Unit = {}) {
        // Firestore automatically syncs when online
        // Enable offline persistence in Application class:
        // FirebaseFirestore.getInstance().firestoreSettings =
        //     FirebaseFirestoreSettings.Builder()
        //         .setPersistenceEnabled(true)
        //         .build()
        onComplete()
    }
}