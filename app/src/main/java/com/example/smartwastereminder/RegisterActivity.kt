package com.example.smartwastereminder

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.User
import com.example.smartwastereminder.utils.FirebaseSyncHelper
import com.example.smartwastereminder.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    private lateinit var etUsername: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var etRT: EditText
    private lateinit var etRW: EditText
    private lateinit var etAddress: EditText
    private lateinit var btnRegister: Button
    private lateinit var btnBackToLogin: Button

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        auth = FirebaseAuth.getInstance()

        initViews()
        setupListeners()
    }

    private fun initViews() {
        etUsername = findViewById(R.id.etUsername)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        etRT = findViewById(R.id.etRT)
        etRW = findViewById(R.id.etRW)
        etAddress = findViewById(R.id.etAddress)
        btnRegister = findViewById(R.id.btnRegister)
        btnBackToLogin = findViewById(R.id.btnBackToLogin)
    }

    private fun setupListeners() {
        btnRegister.setOnClickListener {
            performRegistration()
        }

        btnBackToLogin.setOnClickListener {
            finish()
        }
    }

    private fun performRegistration() {
        val username = etUsername.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val confirmPassword = etConfirmPassword.text.toString().trim()
        val rt = etRT.text.toString().trim()
        val rw = etRW.text.toString().trim()
        val address = etAddress.text.toString().trim()

        // Validasi input
        if (username.isEmpty() || email.isEmpty() || password.isEmpty() ||
            confirmPassword.isEmpty() || rt.isEmpty() || rw.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "❌ Mohon isi semua field", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != confirmPassword) {
            Toast.makeText(this, "❌ Password tidak cocok", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 6) {
            Toast.makeText(this, "❌ Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
            return
        }

        // Disable buttons dan ubah text
        btnRegister.isEnabled = false
        btnBackToLogin.isEnabled = false
        btnRegister.text = "Mendaftar..."

        // Register ke Firebase Auth
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val firebaseUser = authResult.user

                // Simpan ke SQLite
                val localUserId = dbHelper.registerUser(
                    username, email, password, rt, rw, address,
                    firebaseUid = firebaseUser?.uid
                )

                if (localUserId != -1L) {
                    val user = User(
                        id = localUserId.toInt(),
                        username = username,
                        email = email,
                        rt = rt,
                        rw = rw,
                        address = address
                    )

                    // Sync ke Firestore
                    FirebaseSyncHelper.syncUserToFirebase(
                        user = user,
                        onSuccess = {
                            // BERHASIL SYNC
                            handleSuccessfulRegistration()
                        },
                        onFailure = { e ->
                            // GAGAL SYNC TAPI USER SUDAH TERDAFTAR
                            handleSuccessfulRegistration()
                        }
                    )
                } else {
                    // SQLite gagal
                    runOnUiThread {
                        btnRegister.isEnabled = true
                        btnBackToLogin.isEnabled = true
                        btnRegister.text = "Daftar"

                        Toast.makeText(
                            this,
                            "❌ Email sudah terdaftar",
                            Toast.LENGTH_SHORT
                        ).show()

                        firebaseUser?.delete()
                    }
                }
            }
            .addOnFailureListener { e ->
                // Firebase Auth gagal
                runOnUiThread {
                    btnRegister.isEnabled = true
                    btnBackToLogin.isEnabled = true
                    btnRegister.text = "Daftar"

                    val errorMessage = when {
                        e.message?.contains("email address is already in use") == true ->
                            "❌ Email sudah terdaftar"
                        e.message?.contains("badly formatted") == true ->
                            "❌ Format email tidak valid"
                        e.message?.contains("weak password") == true ->
                            "❌ Password terlalu lemah (min 6 karakter)"
                        e.message?.contains("network") == true ->
                            "❌ Tidak ada koneksi internet"
                        else -> "❌ Registrasi gagal: ${e.message}"
                    }

                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun handleSuccessfulRegistration() {
        runOnUiThread {
            // Sign out dari Firebase agar user harus login manual
            auth.signOut()

            // Tampilkan pesan sukses
            Toast.makeText(
                this,
                "✅ Registrasi berhasil! Silakan login dengan akun Anda",
                Toast.LENGTH_LONG
            ).show()

            // Ubah text button
            btnRegister.text = "Berhasil!"

            // Tunggu 1.5 detik lalu kembali ke Login
            Handler(Looper.getMainLooper()).postDelayed({
                finish() // Kembali ke LoginActivity
            }, 1500)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}