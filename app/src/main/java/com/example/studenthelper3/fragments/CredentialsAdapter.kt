package com.example.studenthelper3.fragments

import android.text.method.PasswordTransformationMethod
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.data.Credentials
import com.example.studenthelper3.databinding.ListItemCredentialBinding

class CredentialsAdapter(
    // Обработчик для клика по элементу (для редактирования)
    private val onCredentialClicked: (Credentials) -> Unit,
    // ОБРАБОТЧИК: для клика по кнопке удаления
    private val onDeleteClicked: (Credentials) -> Unit
) : ListAdapter<Credentials, CredentialsAdapter.CredentialViewHolder>(CredentialsDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CredentialViewHolder {
        val binding = ListItemCredentialBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CredentialViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CredentialViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)

        // Обработчик клика по карточке (для редактирования)
        holder.itemView.setOnClickListener {
            onCredentialClicked(current)
        }
    }

    inner class CredentialViewHolder(private val binding: ListItemCredentialBinding) : RecyclerView.ViewHolder(binding.root) {

        private var isPasswordVisible = false

        fun bind(credentials: Credentials) {
            binding.textViewCredentialName.text = credentials.name
            binding.textViewCredentialType.text = credentials.accountType

            // --- НОВАЯ ЛОГИКА: Установка иконки по типу ---
            val iconRes = when (credentials.accountType) {
                "Wi-Fi" -> android.R.drawable.ic_menu_rotate // Иконка для Wi-Fi
                "Портал" -> android.R.drawable.ic_menu_myplaces // Иконка для Портала
                else -> android.R.drawable.ic_menu_camera // Иконка для Прочего
            }
            binding.imageViewTypeIcon.setImageResource(iconRes)
            // ---------------------------------------------

            val usernameText = credentials.username ?: "Не указан"
            binding.textViewCredentialUsername.text = "Логин: $usernameText"

            binding.textViewCredentialPassword.text = credentials.password
            setPasswordVisibility(false)

            // 1. ОБРАБОТЧИК "ПОКАЗАТЬ/СКРЫТЬ"
            binding.imageViewTogglePassword.setOnClickListener {
                isPasswordVisible = !isPasswordVisible
                setPasswordVisibility(isPasswordVisible)
            }

            // 2. ОБРАБОТЧИК УДАЛЕНИЯ
            binding.imageViewDelete.setOnClickListener {
                onDeleteClicked(credentials)
            }
        }

        private fun setPasswordVisibility(visible: Boolean) {
            if (visible) {
                // Показать пароль
                binding.textViewCredentialPassword.transformationMethod = null
                binding.imageViewTogglePassword.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            } else {
                // Скрыть пароль
                binding.textViewCredentialPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                binding.imageViewTogglePassword.setImageResource(android.R.drawable.ic_menu_view)
            }
        }
    }
}

class CredentialsDiffCallback : DiffUtil.ItemCallback<Credentials>() {
    override fun areItemsTheSame(oldItem: Credentials, newItem: Credentials): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Credentials, newItem: Credentials): Boolean {
        return oldItem == newItem
    }
}