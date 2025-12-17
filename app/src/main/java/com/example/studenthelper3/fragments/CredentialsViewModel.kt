package com.example.studenthelper3.fragments

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Credentials
import com.example.studenthelper3.data.CredentialsDao
import com.example.studenthelper3.data.CredentialsRepository // Импорт репозитория
import kotlinx.coroutines.launch

/**
 * ViewModel для управления учетными данными (Credentials).
 * Использует CredentialsRepository.
 */
class CredentialsViewModel(private val repository: CredentialsRepository) : ViewModel() {

    // Все учетные записи (для общего списка)
    val allCredentials: LiveData<List<Credentials>> = repository.allCredentials.asLiveData()

    // Учетные записи типа Wi-Fi
    val wifiCredentials: LiveData<List<Credentials>> = repository.getWifiCredentials().asLiveData()

    // Учетные записи типа "Портал" (для порталов и прочих аккаунтов)
    // В реальном приложении можно создать больше специализированных LiveData или использовать Repository
    val portalCredentials: LiveData<List<Credentials>> = repository.getPortalCredentials().asLiveData()


    /**
     * Добавляет новую учетную запись.
     */
    fun insert(credentials: Credentials) = viewModelScope.launch {
        repository.insert(credentials)
    }

    /**
     * Обновляет существующую учетную запись.
     */
    fun update(credentials: Credentials) = viewModelScope.launch {
        repository.update(credentials)
    }

    /**
     * Удаляет учетную запись.
     */
    fun delete(credentials: Credentials) = viewModelScope.launch {
        repository.delete(credentials)
    }

    // Дополнительно: получение одной записи по ID (пригодится для редактирования)
    suspend fun getCredentials(id: Int): Credentials? {
        return repository.getCredentials(id)
    }
}

/**
 * Фабрика для создания CredentialsViewModel, поскольку у нее есть зависимость (CredentialsDao,
 * которую мы используем для создания Repository).
 */
class CredentialsViewModelFactory(private val credentialsDao: CredentialsDao) : ViewModelProvider.Factory {

    // Инициализация CredentialsRepository внутри Фабрики
    private val repository: CredentialsRepository = CredentialsRepository(credentialsDao)

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CredentialsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            // Передаем Repository в ViewModel
            return CredentialsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}