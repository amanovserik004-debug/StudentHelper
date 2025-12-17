// com/example/studenthelper3/AuthActivity.kt (ОБНОВЛЕННЫЙ КОД)

package com.example.studenthelper3

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log // Добавим для отладки
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.studenthelper3.databinding.ActivityAuthBinding
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class AuthActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAuthBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var googleSignInLauncher: ActivityResultLauncher<Intent>

    private val TAG = "AuthActivity" // Тег для Logcat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // --- 1. Настройка Google Sign-In ---
        // Идентификатор 'R.string.default_web_client_id' должен быть корректным
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        googleSignInLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            Log.d(TAG, "Google Sign-In Result Received. Code: ${result.resultCode}")
            if (result.resultCode == RESULT_OK) {
                val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                try {
                    // Это место, где может возникнуть ошибка ApiException (если SHA-1 неверен)
                    val account = task.getResult(ApiException::class.java)!!
                    Log.d(TAG, "Google Sign-In success, ID Token: ${account.idToken}")
                    firebaseAuthWithGoogle(account.idToken!!)
                } catch (e: ApiException) {
                    // ЕСЛИ НЕТ ПЕРЕХОДА, СМОТРИТЕ НА ЭТО СООБЩЕНИЕ!
                    Log.w(TAG, "Google Sign-In failed", e)
                    Toast.makeText(this, "Сбой Google Sign-In: проверьте конфигурацию SHA-1! Код ошибки: ${e.statusCode}", Toast.LENGTH_LONG).show()
                } catch (e: Exception) {
                    Log.e(TAG, "Other error during Google Sign-In result handling", e)
                    Toast.makeText(this, "Неизвестная ошибка: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } else if (result.resultCode == RESULT_CANCELED) {
                Toast.makeText(this, "Вход через Google отменен.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Ошибка входа Google. Код: ${result.resultCode}", Toast.LENGTH_SHORT).show()
            }
        }
        // ------------------------------------

        if (auth.currentUser != null) {
            goToMainActivity()
            return
        }

        binding.buttonLogin.setOnClickListener {
            loginUser()
        }

        binding.buttonRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        binding.buttonGoogleSignIn.setOnClickListener {
            signInWithGoogle()
        }

        binding.textViewForgotPassword.setOnClickListener {
            showPasswordResetDialog()
        }
    }

    private fun loginUser() {
        val email = binding.editTextEmail.text.toString().trim()
        val password = binding.editTextPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Введите Email и Пароль", Toast.LENGTH_SHORT).show()
            return
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "Вход успешен!", Toast.LENGTH_SHORT).show()
                    goToMainActivity()
                } else {
                    Toast.makeText(this, "Ошибка входа: проверьте данные. ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    // НОВОЕ: Логика Google Sign-In
    private fun signInWithGoogle() {
        // Очистка предыдущего входа, если нужно (обычно не обязательно)
        // googleSignInClient.signOut()
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Firebase Auth with Google success.")
                    Toast.makeText(this, "Вход через Google успешен!", Toast.LENGTH_SHORT).show()
                    goToMainActivity()
                } else {
                    Log.e(TAG, "Firebase Auth failed: ${task.exception?.message}", task.exception)
                    Toast.makeText(this, "Ошибка аутентификации Firebase: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun showPasswordResetDialog() {
        val email = binding.editTextEmail.text.toString().trim()

        if (email.isEmpty()) {
            Toast.makeText(this, "Введите Email в поле выше, чтобы сбросить пароль.", Toast.LENGTH_LONG).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Сброс пароля")
            .setMessage("Отправить письмо для сброса пароля на адрес $email?")
            .setPositiveButton("Отправить") { _, _ ->
                auth.sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            Toast.makeText(this, "Письмо для сброса пароля отправлено на $email.", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(this, "Ошибка отправки: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun goToMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }
}