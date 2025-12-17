// com/example/studenthelper3/RegisterActivity.kt

package com.example.studenthelper3

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.studenthelper3.databinding.ActivityRegisterBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.buttonConfirmRegister.setOnClickListener {
            registerUserWithDisplayName()
        }

        binding.buttonBackToLogin.setOnClickListener {
            finish() // Закрываем эту Activity, чтобы вернуться к AuthActivity
        }
    }

    private fun registerUserWithDisplayName() {
        val name = binding.editTextDisplayName.text.toString().trim()
        val email = binding.editTextEmail.text.toString().trim()
        val password = binding.editTextPassword.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || password.length < 6) {
            Toast.makeText(this, "Введите корректные Имя, Email и Пароль (минимум 6 символов)", Toast.LENGTH_LONG).show()
            return
        }

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    if (user != null) {
                        // Сохраняем имя пользователя в Firebase Profile
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()

                        user.updateProfile(profileUpdates)
                            .addOnCompleteListener { updateTask ->
                                if (updateTask.isSuccessful) {
                                    Toast.makeText(this, "Регистрация успешна! Имя сохранено.", Toast.LENGTH_SHORT).show()
                                    goToMainActivity()
                                } else {
                                    // Регистрация завершена, но имя не удалось сохранить (не критично)
                                    Toast.makeText(this, "Регистрация успешна, но не удалось сохранить имя.", Toast.LENGTH_LONG).show()
                                    goToMainActivity()
                                }
                            }
                    }
                } else {
                    Toast.makeText(this, "Ошибка регистрации: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}