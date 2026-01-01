package com.example.smartwastereminder

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.smartwastereminder.database.DatabaseHelper
import com.example.smartwastereminder.models.User
import com.example.smartwastereminder.utils.FirebaseSyncHelper
import com.example.smartwastereminder.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var btnSkip: MaterialButton
    private lateinit var btnRegisterText: MaterialButton

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        dbHelper = DatabaseHelper(this)
        sessionManager = SessionManager(this)
        auth = FirebaseAuth.getInstance()

        // Cek jika sudah login
        if (sessionManager.isLoggedIn()) {
            navigateToMain()
            return
        }

        initViews()
        setupListeners()
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnSkip = findViewById(R.id.btnSkip)
        btnRegisterText = findViewById(R.id.btnRegisterText)
    }

    private fun setupListeners() {
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Mohon isi semua field", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Disable button sementara
            btnLogin.isEnabled = false
            btnLogin.text = "Masuk..."

            // STEP 1: Login ke Firebase Auth
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    // STEP 2: Cek data di SQLite lokal
                    val localUser = dbHelper.loginUser(email, password)

                    if (localUser != null) {
                        // User ada di lokal, langsung login
                        createSessionAndNavigate(localUser)
                    } else {
                        // User tidak ada di lokal, ambil dari Firestore
                        syncUserFromFirestore(email, password)
                    }
                }
                .addOnFailureListener { e ->
                    btnLogin.isEnabled = true
                    btnLogin.text = "Login"

                    val errorMessage = when {
                        e.message?.contains("no user record") == true ->
                            "Email tidak terdaftar"
                        e.message?.contains("password is invalid") == true ->
                            "Password salah"
                        e.message?.contains("blocked") == true ->
                            "Akun diblokir sementara. Coba lagi nanti."
                        else -> "Login gagal: ${e.message}"
                    }

                    Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
                }
        }

        btnSkip.setOnClickListener {
            // Login sebagai guest
            sessionManager.createGuestSession()
            navigateToMain()
        }

        btnRegisterText.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    /**
     * Sync user data dari Firestore ke SQLite lokal
     * Untuk kasus user login di device baru
     */
    private fun syncUserFromFirestore(email: String, password: String) {
        FirebaseSyncHelper.getUserFromFirebase(
            onSuccess = { userData ->
                if (userData != null) {
                    // Simpan ke SQLite lokal
                    val username = userData["username"] as? String ?: "User"
                    val rt = userData["rt"] as? String ?: ""
                    val rw = userData["rw"] as? String ?: ""
                    val address = userData["address"] as? String ?: ""

                    val localUserId = dbHelper.registerUser(
                        username = username,
                        email = email,
                        password = password,
                        rt = rt,
                        rw = rw,
                        address = address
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
                        createSessionAndNavigate(user)
                    } else {
                        // Mungkin user sudah ada tapi password berbeda
                        // Coba login dengan email saja
                        val existingUser = dbHelper.getUserByEmail(email)
                        if (existingUser != null) {
                            // Update password lokal
                            dbHelper.updateUserPassword(existingUser.id, password)
                            createSessionAndNavigate(existingUser)
                        } else {
                            showErrorAndReset("Gagal menyimpan data lokal")
                        }
                    }
                } else {
                    // User tidak ada di Firestore juga
                    showErrorAndReset("Data user tidak ditemukan")
                }
            },
            onFailure = { e ->
                showErrorAndReset("Gagal mengambil data: ${e.message}")
            }
        )
    }

    private fun createSessionAndNavigate(user: User) {
        sessionManager.createLoginSession(
            userId = user.id,
            username = user.username,
            email = user.email
        )

        Toast.makeText(this, "Selamat datang, ${user.username}!", Toast.LENGTH_SHORT).show()
        navigateToMain()
    }

    private fun showErrorAndReset(message: String) {
        btnLogin.isEnabled = true
        btnLogin.text = "Login"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}