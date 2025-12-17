// com/example/studenthelper3/fragments/ProfileFragment.kt

package com.example.studenthelper3.fragments

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.studenthelper3.R
import com.example.studenthelper3.AuthActivity
import com.example.studenthelper3.databinding.FragmentProfileBinding
import com.google.firebase.auth.FirebaseAuth

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth

    // Контракт для получения результата из галереи
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val imageUri = result.data?.data
            if (imageUri != null) {
                binding.imageViewProfilePicture.setImageURI(imageUri)
                // TODO: Реализовать сохранение URI изображения в SharedPreferences или базу данных
                Toast.makeText(context, "Аватар обновлен!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        auth = FirebaseAuth.getInstance()
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // НОВОЕ: Отображаем данные пользователя
        displayUserProfile()

        // --- ЛОГИКА СМЕНЫ АВАТАРА ---
        binding.imageViewProfilePicture.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            imagePickerLauncher.launch(intent)
        }
        // --------------------------

        // --- ДОПОЛНИТЕЛЬНЫЕ ФУНКЦИИ (Остаются без изменений) ---
        binding.cardStatistics.setOnClickListener { findNavController().navigate(R.id.nav_statistics) }
        binding.cardGrades.setOnClickListener { findNavController().navigate(R.id.nav_grades) }
        binding.cardExamTopics.setOnClickListener { findNavController().navigate(R.id.nav_exam_topics) }
        binding.cardArchive.setOnClickListener { findNavController().navigate(R.id.nav_archive) }

        // --- НАСТРОЙКИ АККАУНТА (Остаются без изменений) ---
        binding.cardNotifications.setOnClickListener { findNavController().navigate(R.id.nav_notifications) }
        binding.cardPasswordManager.setOnClickListener { findNavController().navigate(R.id.nav_password_manager) }

        // ОБНОВЛЕННЫЙ ОБРАБОТЧИК ДЛЯ КНОПКИ ВЫХОД
        binding.buttonLogout.setOnClickListener {
            logoutUser()
        }
    }

    // НОВАЯ ФУНКЦИЯ: Отображение имени и email
    private fun displayUserProfile() {
        val user = auth.currentUser

        if (user == null) {
            binding.textViewUserName.text = "Гость"
            binding.textViewUserEmail.text = "Не авторизован"
            return
        }

        // Используем displayName (установленный при регистрации или Google Sign-In)
        val displayName = user.displayName
        val email = user.email

        binding.textViewUserName.text = if (displayName.isNullOrEmpty()) "Пользователь" else displayName
        binding.textViewUserEmail.text = email ?: "Email не указан"

        // TODO: Если вы загружаете фото профиля, добавьте логику здесь
    }


    private fun logoutUser() {
        auth.signOut()
        Toast.makeText(context, "Вы успешно вышли из аккаунта!", Toast.LENGTH_SHORT).show()

        val intent = Intent(activity, AuthActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)

        activity?.finish()
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}