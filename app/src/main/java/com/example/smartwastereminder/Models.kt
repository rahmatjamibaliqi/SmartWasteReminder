package com.example.smartwastereminder.models

import android.graphics.Bitmap

/**
 * User data class - represents a registered user
 */
data class User(
    val id: Int,
    val username: String,
    val email: String,
    val rt: String,
    val rw: String,
    val address: String
)

/**
 * Schedule data class - represents waste pickup schedule
 */
data class Schedule(
    val id: Int,
    val rt: String,
    val rw: String,
    val day: String,
    val time: String,
    val wasteType: String
)

/**
 * Report data class - represents user waste report
 */
data class Report(
    val id: Int,
    val userId: Int,
    val date: String,
    val location: String,
    val latitude: Double,
    val longitude: Double,
    val description: String,
    val image: Bitmap?,
    val status: String
)

/**
 * RecyclingPoint data class - represents recycling location
 */
data class RecyclingPoint(
    val id: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val type: String,
    val address: String
)

/**
 * PickupSchedule data class - represents scheduled pickup for a report
 */
data class PickupSchedule(
    val id: Int,
    val reportId: Int,
    val userId: Int,
    val pickupDate: String,
    val estimatedTime: String,
    val officerName: String,
    val officerPhone: String,
    val officerLatitude: Double,
    val officerLongitude: Double,
    val status: String, // "scheduled", "on_the_way", "arrived", "completed"
    val pickupAddress: String,
    val pickupLatitude: Double,
    val pickupLongitude: Double
)

/**
 * ArticleItem data class - represents news article
 */
data class ArticleItem(
    val title: String,
    val description: String,
    val source: String,
    val date: String,
    val imageUrl: String? = null,
    val url: String? = null
)

/**
 * BannerItem data class - represents banner in carousel
 */
data class BannerItem(
    val title: String,
    val description: String,
    val color: Int
)

// WasteCategory removed - was unused