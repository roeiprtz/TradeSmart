package com.example.tradesmart

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.tradesmart.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCompatDelegate.setDefaultNightMode(
            if (Prefs.darkMode(this)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        // Already logged in -> straight to the app
        if (auth.currentUser != null) { goMain(); return }

        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        // SharedPreferences: remember the username
        b.etEmail.setText(Prefs.username(this))

        b.btnLogin.setOnClickListener {
            val email = b.etEmail.text.toString().trim()
            val pass = b.etPassword.text.toString()
            if (email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "מלא אימייל וסיסמה", Toast.LENGTH_SHORT).show(); return@setOnClickListener
            }
            auth.signInWithEmailAndPassword(email, pass)
                .addOnSuccessListener {
                    if (b.cbRemember.isChecked) Prefs.saveUsername(this, email)
                    goMain()
                }
                .addOnFailureListener { Toast.makeText(this, "שגיאה: ${it.message}", Toast.LENGTH_LONG).show() }
        }

        b.btnGoRegister.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
