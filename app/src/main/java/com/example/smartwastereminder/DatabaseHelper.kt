package com.example.smartwastereminder.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.smartwastereminder.models.PickupSchedule
import com.example.smartwastereminder.models.RecyclingPoint
import com.example.smartwastereminder.models.Report
import com.example.smartwastereminder.models.Schedule
import com.example.smartwastereminder.models.User
import java.io.ByteArrayOutputStream

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "SmartWasteReminder.db"
        private const val DATABASE_VERSION = 4  // Increment untuk kolom baru

        // Table Users
        private const val TABLE_USERS = "users"
        private const val COL_USER_ID = "id"
        private const val COL_USERNAME = "username"
        private const val COL_EMAIL = "email"
        private const val COL_PASSWORD = "password"
        private const val COL_RT = "rt"
        private const val COL_RW = "rw"
        private const val COL_ADDRESS = "address"
        private const val COL_FIREBASE_UID = "firebase_uid"
        private const val COL_POINTS = "points"  // NEW
        private const val COL_COINS = "coins"    // NEW

        // Table Reports
        private const val TABLE_REPORTS = "reports"
        private const val COL_REPORT_ID = "id"
        private const val COL_REPORT_USER_ID = "user_id"
        private const val COL_DATE = "date"
        private const val COL_LOCATION = "location"
        private const val COL_LATITUDE = "latitude"
        private const val COL_LONGITUDE = "longitude"
        private const val COL_DESCRIPTION = "description"
        private const val COL_IMAGE = "image"
        private const val COL_STATUS = "status"
        private const val COL_FIREBASE_ID = "firebase_id"
        private const val COL_SYNCED = "synced"

        // Table Schedules
        private const val TABLE_SCHEDULES = "schedules"
        private const val COL_SCHEDULE_ID = "id"
        private const val COL_SCHEDULE_RT = "rt"
        private const val COL_SCHEDULE_RW = "rw"
        private const val COL_DAY = "day"
        private const val COL_TIME = "time"
        private const val COL_WASTE_TYPE = "waste_type"

        // Table Recycling Points
        private const val TABLE_RECYCLING_POINTS = "recycling_points"
        private const val COL_POINT_ID = "id"
        private const val COL_POINT_NAME = "name"
        private const val COL_POINT_LAT = "latitude"
        private const val COL_POINT_LNG = "longitude"
        private const val COL_POINT_TYPE = "type"
        private const val COL_POINT_ADDRESS = "address"

        // Table Pickup Schedules
        private const val TABLE_PICKUPS = "pickup_schedules"
        private const val COL_PICKUP_ID = "id"
        private const val COL_PICKUP_REPORT_ID = "report_id"
        private const val COL_PICKUP_USER_ID = "user_id"
        private const val COL_PICKUP_DATE = "pickup_date"
        private const val COL_ESTIMATED_TIME = "estimated_time"
        private const val COL_OFFICER_NAME = "officer_name"
        private const val COL_OFFICER_PHONE = "officer_phone"
        private const val COL_OFFICER_LAT = "officer_latitude"
        private const val COL_OFFICER_LNG = "officer_longitude"
        private const val COL_PICKUP_STATUS = "status"
        private const val COL_PICKUP_ADDRESS = "pickup_address"
        private const val COL_PICKUP_LAT = "pickup_latitude"
        private const val COL_PICKUP_LNG = "pickup_longitude"
    }

    override fun onCreate(db: SQLiteDatabase) {
        // Create Users table - UPDATED dengan points dan coins
        val createUsersTable = """
            CREATE TABLE $TABLE_USERS (
                $COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_USERNAME TEXT NOT NULL,
                $COL_EMAIL TEXT UNIQUE NOT NULL,
                $COL_PASSWORD TEXT NOT NULL,
                $COL_RT TEXT,
                $COL_RW TEXT,
                $COL_ADDRESS TEXT,
                $COL_FIREBASE_UID TEXT,
                $COL_POINTS INTEGER DEFAULT 0,
                $COL_COINS INTEGER DEFAULT 0
            )
        """.trimIndent()

        // Create Reports table
        val createReportsTable = """
            CREATE TABLE $TABLE_REPORTS (
                $COL_REPORT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_REPORT_USER_ID INTEGER NOT NULL,
                $COL_DATE TEXT NOT NULL,
                $COL_LOCATION TEXT,
                $COL_LATITUDE REAL,
                $COL_LONGITUDE REAL,
                $COL_DESCRIPTION TEXT,
                $COL_IMAGE BLOB,
                $COL_STATUS TEXT DEFAULT 'Pending',
                $COL_FIREBASE_ID TEXT,
                $COL_SYNCED INTEGER DEFAULT 0,
                FOREIGN KEY ($COL_REPORT_USER_ID) REFERENCES $TABLE_USERS($COL_USER_ID)
            )
        """.trimIndent()

        // Create Schedules table
        val createSchedulesTable = """
            CREATE TABLE $TABLE_SCHEDULES (
                $COL_SCHEDULE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SCHEDULE_RT TEXT NOT NULL,
                $COL_SCHEDULE_RW TEXT NOT NULL,
                $COL_DAY TEXT NOT NULL,
                $COL_TIME TEXT NOT NULL,
                $COL_WASTE_TYPE TEXT NOT NULL
            )
        """.trimIndent()

        // Create Recycling Points table
        val createRecyclingPointsTable = """
            CREATE TABLE $TABLE_RECYCLING_POINTS (
                $COL_POINT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_POINT_NAME TEXT NOT NULL,
                $COL_POINT_LAT REAL NOT NULL,
                $COL_POINT_LNG REAL NOT NULL,
                $COL_POINT_TYPE TEXT,
                $COL_POINT_ADDRESS TEXT
            )
        """.trimIndent()

        // Create Pickup Schedules table
        val createPickupsTable = """
            CREATE TABLE $TABLE_PICKUPS (
                $COL_PICKUP_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PICKUP_REPORT_ID INTEGER,
                $COL_PICKUP_USER_ID INTEGER NOT NULL,
                $COL_PICKUP_DATE TEXT NOT NULL,
                $COL_ESTIMATED_TIME TEXT,
                $COL_OFFICER_NAME TEXT,
                $COL_OFFICER_PHONE TEXT,
                $COL_OFFICER_LAT REAL,
                $COL_OFFICER_LNG REAL,
                $COL_PICKUP_STATUS TEXT DEFAULT 'scheduled',
                $COL_PICKUP_ADDRESS TEXT,
                $COL_PICKUP_LAT REAL,
                $COL_PICKUP_LNG REAL,
                FOREIGN KEY ($COL_PICKUP_USER_ID) REFERENCES $TABLE_USERS($COL_USER_ID)
            )
        """.trimIndent()

        db.execSQL(createUsersTable)
        db.execSQL(createReportsTable)
        db.execSQL(createSchedulesTable)
        db.execSQL(createRecyclingPointsTable)
        db.execSQL(createPickupsTable)

        insertSampleData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COL_FIREBASE_UID TEXT")
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE $TABLE_REPORTS ADD COLUMN $COL_FIREBASE_ID TEXT")
                db.execSQL("ALTER TABLE $TABLE_REPORTS ADD COLUMN $COL_SYNCED INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // Columns might already exist
            }
        }
        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COL_POINTS INTEGER DEFAULT 0")
                db.execSQL("ALTER TABLE $TABLE_USERS ADD COLUMN $COL_COINS INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // Columns might already exist
            }
        }
    }

    private fun insertSampleData(db: SQLiteDatabase) {
        // Sample schedules
        val schedules = listOf(
            ContentValues().apply {
                put(COL_SCHEDULE_RT, "01")
                put(COL_SCHEDULE_RW, "01")
                put(COL_DAY, "Senin")
                put(COL_TIME, "07:00")
                put(COL_WASTE_TYPE, "Organik")
            },
            ContentValues().apply {
                put(COL_SCHEDULE_RT, "01")
                put(COL_SCHEDULE_RW, "01")
                put(COL_DAY, "Kamis")
                put(COL_TIME, "07:00")
                put(COL_WASTE_TYPE, "Anorganik")
            }
        )
        schedules.forEach { db.insert(TABLE_SCHEDULES, null, it) }

        // Sample recycling points
        val points = listOf(
            ContentValues().apply {
                put(COL_POINT_NAME, "Bank Sampah RW 01")
                put(COL_POINT_LAT, -6.2088)
                put(COL_POINT_LNG, 106.8456)
                put(COL_POINT_TYPE, "Bank Sampah")
                put(COL_POINT_ADDRESS, "Jl. Contoh No. 1")
            }
        )
        points.forEach { db.insert(TABLE_RECYCLING_POINTS, null, it) }
    }

    // ========================== USER METHODS ==========================

    fun registerUser(
        username: String,
        email: String,
        password: String,
        rt: String,
        rw: String,
        address: String,
        firebaseUid: String? = null
    ): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USERNAME, username)
            put(COL_EMAIL, email)
            put(COL_PASSWORD, password)
            put(COL_RT, rt)
            put(COL_RW, rw)
            put(COL_ADDRESS, address)
            put(COL_FIREBASE_UID, firebaseUid)
            put(COL_POINTS, 0)
            put(COL_COINS, 0)
        }
        return db.insert(TABLE_USERS, null, values)
    }

    fun loginUser(email: String, password: String): User? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_EMAIL = ? AND $COL_PASSWORD = ?",
            arrayOf(email, password),
            null, null, null
        )

        return if (cursor.moveToFirst()) {
            val user = User(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                rt = cursor.getString(cursor.getColumnIndexOrThrow(COL_RT)) ?: "",
                rw = cursor.getString(cursor.getColumnIndexOrThrow(COL_RW)) ?: "",
                address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ADDRESS)) ?: ""
            )
            cursor.close()
            user
        } else {
            cursor.close()
            null
        }
    }

    fun getUserPoints(userId: Int): Pair<Int, Int> {
        var points = 0
        var coins = 0
        val db = this.readableDatabase

        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COL_POINTS, COL_COINS),
            "$COL_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, null
        )

        if (cursor.moveToFirst()) {
            points = cursor.getInt(cursor.getColumnIndexOrThrow(COL_POINTS))
            coins = cursor.getInt(cursor.getColumnIndexOrThrow(COL_COINS))
        }
        cursor.close()

        return Pair(points, coins)
    }

    fun addUserPoints(userId: Int, pointsToAdd: Int, coinsToAdd: Int = 0) {
        val db = writableDatabase
        db.execSQL(
            "UPDATE $TABLE_USERS SET $COL_POINTS = $COL_POINTS + ?, $COL_COINS = $COL_COINS + ? WHERE $COL_USER_ID = ?",
            arrayOf(pointsToAdd, coinsToAdd, userId)
        )
    }

    fun getUserById(userId: Int): User? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null, null
        )

        return if (cursor.moveToFirst()) {
            val user = User(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                rt = cursor.getString(cursor.getColumnIndexOrThrow(COL_RT)) ?: "",
                rw = cursor.getString(cursor.getColumnIndexOrThrow(COL_RW)) ?: "",
                address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ADDRESS)) ?: ""
            )
            cursor.close()
            user
        } else {
            cursor.close()
            null
        }
    }

    fun getUserByEmail(email: String): User? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            null,
            "$COL_EMAIL = ?",
            arrayOf(email),
            null, null, null
        )

        return if (cursor.moveToFirst()) {
            val user = User(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                email = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMAIL)),
                rt = cursor.getString(cursor.getColumnIndexOrThrow(COL_RT)) ?: "",
                rw = cursor.getString(cursor.getColumnIndexOrThrow(COL_RW)) ?: "",
                address = cursor.getString(cursor.getColumnIndexOrThrow(COL_ADDRESS)) ?: ""
            )
            cursor.close()
            user
        } else {
            cursor.close()
            null
        }
    }

    fun updateUserPassword(userId: Int, newPassword: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_PASSWORD, newPassword)
        }
        return db.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString()))
    }

    fun updateUserProfile(userId: Int, username: String, rt: String, rw: String, address: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_USERNAME, username)
            put(COL_RT, rt)
            put(COL_RW, rw)
            put(COL_ADDRESS, address)
        }
        return db.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString()))
    }

    fun updateUserFirebaseUid(userId: Int, firebaseUid: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_FIREBASE_UID, firebaseUid)
        }
        return db.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString()))
    }

    // ========================== REPORT METHODS ==========================

    fun insertReport(
        userId: Int,
        date: String,
        location: String,
        latitude: Double,
        longitude: Double,
        description: String,
        image: Bitmap?,
        status: String = "Pending"
    ): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_REPORT_USER_ID, userId)
            put(COL_DATE, date)
            put(COL_LOCATION, location)
            put(COL_LATITUDE, latitude)
            put(COL_LONGITUDE, longitude)
            put(COL_DESCRIPTION, description)
            put(COL_STATUS, status)
            put(COL_SYNCED, 0)

            image?.let {
                val stream = ByteArrayOutputStream()
                it.compress(Bitmap.CompressFormat.JPEG, 70, stream)
                put(COL_IMAGE, stream.toByteArray())
            }
        }

        val reportId = db.insert(TABLE_REPORTS, null, values)

        // Add points to user after successful report
        if (reportId != -1L) {
            addUserPoints(userId, 10, 5) // +10 points, +5 coins
        }

        return reportId
    }

    fun updateReportFirebaseId(reportId: Int, firebaseId: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_FIREBASE_ID, firebaseId)
            put(COL_SYNCED, 1)
        }
        return db.update(TABLE_REPORTS, values, "$COL_REPORT_ID = ?", arrayOf(reportId.toString()))
    }

    fun updateReportStatus(reportId: Int, status: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_STATUS, status)
        }
        return db.update(TABLE_REPORTS, values, "$COL_REPORT_ID = ?", arrayOf(reportId.toString()))
    }

    fun getReportsByUserId(userId: Int): List<Report> {
        val reports = mutableListOf<Report>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_REPORTS,
            null,
            "$COL_REPORT_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$COL_DATE DESC"
        )

        while (cursor.moveToNext()) {
            val imageBlob = cursor.getBlob(cursor.getColumnIndexOrThrow(COL_IMAGE))
            val imageBitmap = imageBlob?.let {
                BitmapFactory.decodeByteArray(it, 0, it.size)
            }

            reports.add(
                Report(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_ID)),
                    userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_USER_ID)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    location = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCATION)) ?: "",
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)) ?: "",
                    image = imageBitmap,
                    status = cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)) ?: "Pending"
                )
            )
        }
        cursor.close()
        return reports
    }

    fun getAllReports(): List<Report> {
        val reports = mutableListOf<Report>()
        val db = this.readableDatabase

        val cursor = db.query(TABLE_REPORTS, null, null, null, null, null, "$COL_DATE DESC")

        while (cursor.moveToNext()) {
            val imageBlob = cursor.getBlob(cursor.getColumnIndexOrThrow(COL_IMAGE))
            val imageBitmap = imageBlob?.let {
                BitmapFactory.decodeByteArray(it, 0, it.size)
            }

            val report = Report(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_ID)),
                userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_USER_ID)),
                date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                location = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCATION)) ?: "",
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)) ?: "",
                image = imageBitmap,
                status = cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)) ?: "Pending"
            )
            reports.add(report)
        }
        cursor.close()
        return reports
    }

    fun getUnsyncedReports(): List<Report> {
        val reports = mutableListOf<Report>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_REPORTS,
            null,
            "$COL_SYNCED = 0",
            null, null, null, null
        )

        while (cursor.moveToNext()) {
            val imageBlob = cursor.getBlob(cursor.getColumnIndexOrThrow(COL_IMAGE))
            val imageBitmap = imageBlob?.let {
                BitmapFactory.decodeByteArray(it, 0, it.size)
            }

            reports.add(
                Report(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_ID)),
                    userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_REPORT_USER_ID)),
                    date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE)),
                    location = cursor.getString(cursor.getColumnIndexOrThrow(COL_LOCATION)) ?: "",
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LATITUDE)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LONGITUDE)),
                    description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)) ?: "",
                    image = imageBitmap,
                    status = cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)) ?: "Pending"
                )
            )
        }
        cursor.close()
        return reports
    }

    // ========================== SCHEDULE METHODS ==========================

    fun getSchedulesByRTRW(rt: String, rw: String): List<Schedule> {
        val schedules = mutableListOf<Schedule>()
        val db = this.readableDatabase

        val cursor = db.query(
            TABLE_SCHEDULES,
            null,
            "$COL_SCHEDULE_RT = ? AND $COL_SCHEDULE_RW = ?",
            arrayOf(rt, rw),
            null, null,
            "$COL_DAY ASC"
        )

        while (cursor.moveToNext()) {
            val schedule = Schedule(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCHEDULE_ID)),
                rt = cursor.getString(cursor.getColumnIndexOrThrow(COL_SCHEDULE_RT)),
                rw = cursor.getString(cursor.getColumnIndexOrThrow(COL_SCHEDULE_RW)),
                day = cursor.getString(cursor.getColumnIndexOrThrow(COL_DAY)),
                time = cursor.getString(cursor.getColumnIndexOrThrow(COL_TIME)),
                wasteType = cursor.getString(cursor.getColumnIndexOrThrow(COL_WASTE_TYPE))
            )
            schedules.add(schedule)
        }
        cursor.close()
        return schedules
    }

    fun getAllSchedules(): List<Schedule> {
        val schedules = mutableListOf<Schedule>()
        val db = readableDatabase
        val cursor = db.query(TABLE_SCHEDULES, null, null, null, null, null, null)

        while (cursor.moveToNext()) {
            schedules.add(
                Schedule(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_SCHEDULE_ID)),
                    rt = cursor.getString(cursor.getColumnIndexOrThrow(COL_SCHEDULE_RT)),
                    rw = cursor.getString(cursor.getColumnIndexOrThrow(COL_SCHEDULE_RW)),
                    day = cursor.getString(cursor.getColumnIndexOrThrow(COL_DAY)),
                    time = cursor.getString(cursor.getColumnIndexOrThrow(COL_TIME)),
                    wasteType = cursor.getString(cursor.getColumnIndexOrThrow(COL_WASTE_TYPE))
                )
            )
        }
        cursor.close()
        return schedules
    }

    // ========================== RECYCLING POINTS METHODS ==========================

    fun getAllRecyclingPoints(): List<RecyclingPoint> {
        val points = mutableListOf<RecyclingPoint>()
        val db = readableDatabase
        val cursor = db.query(TABLE_RECYCLING_POINTS, null, null, null, null, null, null)

        while (cursor.moveToNext()) {
            points.add(
                RecyclingPoint(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_POINT_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COL_POINT_NAME)),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_POINT_LAT)),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_POINT_LNG)),
                    type = cursor.getString(cursor.getColumnIndexOrThrow(COL_POINT_TYPE)) ?: "",
                    address = cursor.getString(cursor.getColumnIndexOrThrow(COL_POINT_ADDRESS)) ?: ""
                )
            )
        }
        cursor.close()
        return points
    }

    // ========================== PICKUP SCHEDULE METHODS ==========================

    fun insertPickupSchedule(pickup: PickupSchedule): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_PICKUP_REPORT_ID, pickup.reportId)
            put(COL_PICKUP_USER_ID, pickup.userId)
            put(COL_PICKUP_DATE, pickup.pickupDate)
            put(COL_ESTIMATED_TIME, pickup.estimatedTime)
            put(COL_OFFICER_NAME, pickup.officerName)
            put(COL_OFFICER_PHONE, pickup.officerPhone)
            put(COL_OFFICER_LAT, pickup.officerLatitude)
            put(COL_OFFICER_LNG, pickup.officerLongitude)
            put(COL_PICKUP_STATUS, pickup.status)
            put(COL_PICKUP_ADDRESS, pickup.pickupAddress)
            put(COL_PICKUP_LAT, pickup.pickupLatitude)
            put(COL_PICKUP_LNG, pickup.pickupLongitude)
        }
        return db.insert(TABLE_PICKUPS, null, values)
    }

    fun getPickupSchedulesByUserId(userId: Int): List<PickupSchedule> {
        val pickups = mutableListOf<PickupSchedule>()
        val db = this.readableDatabase

        val cursor = db.query(
            TABLE_PICKUPS,
            null,
            "$COL_PICKUP_USER_ID = ?",
            arrayOf(userId.toString()),
            null, null,
            "$COL_PICKUP_DATE DESC"
        )

        while (cursor.moveToNext()) {
            val schedule = PickupSchedule(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_ID)),
                reportId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_REPORT_ID)),
                userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_USER_ID)),
                pickupDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_DATE)),
                estimatedTime = cursor.getString(cursor.getColumnIndexOrThrow(COL_ESTIMATED_TIME)) ?: "",
                officerName = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_NAME)) ?: "",
                officerPhone = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_PHONE)) ?: "",
                officerLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LAT)),
                officerLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LNG)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_STATUS)) ?: "scheduled",
                pickupAddress = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_ADDRESS)) ?: "",
                pickupLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LAT)),
                pickupLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LNG))
            )
            pickups.add(schedule)
        }
        cursor.close()
        return pickups
    }

    fun getPickupScheduleById(scheduleId: Int): PickupSchedule? {
        val db = this.readableDatabase
        var schedule: PickupSchedule? = null

        val cursor = db.query(
            TABLE_PICKUPS,
            null,
            "$COL_PICKUP_ID = ?",
            arrayOf(scheduleId.toString()),
            null, null, null
        )

        if (cursor.moveToFirst()) {
            schedule = PickupSchedule(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_ID)),
                reportId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_REPORT_ID)),
                userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_USER_ID)),
                pickupDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_DATE)),
                estimatedTime = cursor.getString(cursor.getColumnIndexOrThrow(COL_ESTIMATED_TIME)) ?: "",
                officerName = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_NAME)) ?: "",
                officerPhone = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_PHONE)) ?: "",
                pickupLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LAT)),
                pickupLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LNG)),
                officerLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LAT)),
                officerLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LNG)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_STATUS)) ?: "scheduled",
                pickupAddress = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_ADDRESS)) ?: ""
            )
        }
        cursor.close()
        return schedule
    }

    fun updatePickupStatus(pickupId: Int, status: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_PICKUP_STATUS, status)
        }
        return db.update(TABLE_PICKUPS, values, "$COL_PICKUP_ID = ?", arrayOf(pickupId.toString()))
    }

    fun updateOfficerLocation(pickupId: Int, latitude: Double, longitude: Double): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_OFFICER_LAT, latitude)
            put(COL_OFFICER_LNG, longitude)
        }
        return db.update(TABLE_PICKUPS, values, "$COL_PICKUP_ID = ?", arrayOf(pickupId.toString()))
    }
    fun getActivePickupSchedulesByUserId(userId: Int): List<PickupSchedule> {
        val pickups = mutableListOf<PickupSchedule>()
        val db = this.readableDatabase

        val cursor = db.query(
            TABLE_PICKUPS,
            null,
            "$COL_PICKUP_USER_ID = ? AND $COL_PICKUP_STATUS != ?",
            arrayOf(userId.toString(), "completed"),
            null, null,
            "$COL_PICKUP_DATE DESC"
        )

        while (cursor.moveToNext()) {
            val schedule = PickupSchedule(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_ID)),
                reportId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_REPORT_ID)),
                userId = cursor.getInt(cursor.getColumnIndexOrThrow(COL_PICKUP_USER_ID)),
                pickupDate = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_DATE)),
                estimatedTime = cursor.getString(cursor.getColumnIndexOrThrow(COL_ESTIMATED_TIME)) ?: "",
                officerName = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_NAME)) ?: "",
                officerPhone = cursor.getString(cursor.getColumnIndexOrThrow(COL_OFFICER_PHONE)) ?: "",
                officerLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LAT)),
                officerLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_OFFICER_LNG)),
                status = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_STATUS)) ?: "scheduled",
                pickupAddress = cursor.getString(cursor.getColumnIndexOrThrow(COL_PICKUP_ADDRESS)) ?: "",
                pickupLatitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LAT)),
                pickupLongitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PICKUP_LNG))
            )
            pickups.add(schedule)
        }
        cursor.close()
        return pickups
    }

    /**
     * Cleanup old completed schedules (7 hari)
     */
    fun cleanupOldCompletedSchedules() {
        val db = this.writableDatabase

        // Hapus yang completed dan lebih dari 7 hari
        val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        val cutoffDate = dateFormat.format(java.util.Date(sevenDaysAgo))

        val deleted = db.delete(
            TABLE_PICKUPS,
            "$COL_PICKUP_STATUS = ? AND $COL_PICKUP_DATE < ?",
            arrayOf("completed", cutoffDate)
        )

        if (deleted > 0) {
            android.util.Log.d("DatabaseHelper", "Cleaned up $deleted old completed schedules")
        }
    }
}