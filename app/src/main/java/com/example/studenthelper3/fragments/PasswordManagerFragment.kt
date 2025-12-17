package com.example.studenthelper3.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Credentials
import com.example.studenthelper3.databinding.DialogAddCredentialsBinding
import com.example.studenthelper3.databinding.FragmentPasswordManagerBinding
import com.google.android.material.textfield.TextInputLayout

class PasswordManagerFragment : Fragment() {

    private var _binding: FragmentPasswordManagerBinding? = null
    private val binding get() = _binding!!

    private val credentialsViewModel: CredentialsViewModel by viewModels {
        CredentialsViewModelFactory((activity?.application as StudentApplication).database.credentialsDao())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPasswordManagerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = CredentialsAdapter(
            onCredentialClicked = ::onCredentialClicked,
            onDeleteClicked = ::confirmAndDeleteCredentials
        )
        binding.recyclerViewCredentials.adapter = adapter
        binding.recyclerViewCredentials.layoutManager = LinearLayoutManager(context)

        credentialsViewModel.allCredentials.observe(viewLifecycleOwner) { credentialsList ->
            credentialsList?.let { adapter.submitList(it) }
        }

        // Обработчики кнопок добавления
        binding.cardWifiPasswords.setOnClickListener { showAddCredentialsDialog("Wi-Fi") }
        binding.cardUniversityPortal.setOnClickListener { showAddCredentialsDialog("Портал") }
        binding.cardOtherAccounts.setOnClickListener { showAddCredentialsDialog("Прочее") }

        binding.cardChangePassword.setOnClickListener {
            Toast.makeText(context, "Функция в разработке", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmAndDeleteCredentials(credentials: Credentials) {
        AlertDialog.Builder(context)
            .setTitle("Удалить запись?")
            .setMessage("Удалить ${credentials.name}?")
            .setPositiveButton("Удалить") { _, _ ->
                credentialsViewModel.delete(credentials)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun onCredentialClicked(credentials: Credentials) {
        // Здесь можно реализовать редактирование
    }

    private fun showAddCredentialsDialog(type: String) {
        val dialogBinding = DialogAddCredentialsBinding.inflate(LayoutInflater.from(context))
        dialogBinding.dialogTitle.text = "Добавить $type"

        // ИСПРАВЛЕНИЕ НАЛОЖЕНИЯ ТЕКСТА:
        // Находим родительские TextInputLayout, чтобы менять hint правильно
        val layoutName = dialogBinding.editTextName.parent.parent as? TextInputLayout
        val layoutUser = dialogBinding.editTextUsername.parent.parent as? TextInputLayout

        if (type == "Wi-Fi") {
            layoutName?.hint = "Название сети (SSID)"
            layoutUser?.hint = "Логин (опционально)"
        } else {
            layoutName?.hint = "Название сервиса"
            layoutUser?.hint = "Логин / Почта"
        }

        AlertDialog.Builder(context)
            .setView(dialogBinding.root)
            .setPositiveButton("Сохранить") { _, _ ->
                val name = dialogBinding.editTextName.text.toString().trim()
                val username = dialogBinding.editTextUsername.text.toString().trim()
                val password = dialogBinding.editTextPassword.text.toString().trim()
                val notes = dialogBinding.editTextNotes.text.toString().trim()

                if (name.isNotEmpty() && password.isNotEmpty()) {
                    val newCredentials = Credentials(
                        accountType = type,
                        name = name,
                        username = if (username.isEmpty()) null else username,
                        password = password,
                        notes = if (notes.isEmpty()) null else notes
                    )
                    credentialsViewModel.insert(newCredentials)
                } else {
                    Toast.makeText(context, "Заполните обязательные поля!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}