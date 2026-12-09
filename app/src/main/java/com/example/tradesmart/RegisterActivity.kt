package com.example.tradesmart

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.tradesmart.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class RegisterActivity : AppCompatActivity() {
    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnRegister.setOnClickListener {
            val first = b.etFirstName.text.toString().trim()
            val last = b.etLastName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            val pass = b.etPassword.text.toString()
            val pass2 = b.etPassword2.text.toString()

            when {
                first.isEmpty() || last.isEmpty() || email.isEmpty() ->
                    toast("מלא את כל השדות")
                pass.length < 6 -> toast("סיסמה חייבת להיות לפחות 6 תווים")
                pass != pass2 -> toast("הסיסמאות לא זהות")
                else -> {
                    val auth = FirebaseAuth.getInstance()
                    auth.createUserWithEmailAndPassword(email, pass)
                        .addOnSuccessListener { result ->
                            val update = UserProfileChangeRequest.Builder()
                                .setDisplayName("$first $last").build()
                            result.user?.updateProfile(update)?.addOnCompleteListener {
                                Prefs.saveUsername(this, email)
                                startActivity(Intent(this, MainActivity::class.java))
                                finishAffinity()
                            }
                        }
                        .addOnFailureListener { toast("שגיאה: ${it.message}") }
                }
            }
        }
        b.btnBack.setOnClickListener { finish() }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
