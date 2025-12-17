package com.example.studenthelper3.data

import kotlinx.coroutines.flow.Flow

/**
 * Репозиторий для управления учетными данными (Credentials).
 * Предоставляет чистый API для доступа к данным из CredentialsDao.
 */
class CredentialsRepository(private val credentialsDao: CredentialsDao) {

    // Получаем все учетные записи (Flow для реактивных обновлений UI)
    val allCredentials: Flow<List<Credentials>> = credentialsDao.getAllCredentials()

    // Функция для получения только Wi-Fi учетных данных
    fun getWifiCredentials(): Flow<List<Credentials>> {
        // Мы используем строковые константы для типов, но для простоты здесь просто строка
        return credentialsDao.getCredentialsByType("Wi-Fi")
    }

    // Функция для получения только учетных данных порталов
    fun getPortalCredentials(): Flow<List<Credentials>> {
        return credentialsDao.getCredentialsByType("Портал")
    }

    /**
     * Сохраняет новую учетную запись.
     */
    suspend fun insert(credentials: Credentials) {
        credentialsDao.insert(credentials)
    }

    /**
     * Обновляет существующую учетную запись.
     */
    suspend fun update(credentials: Credentials) {
        credentialsDao.update(credentials)
    }

    /**
     * Удаляет учетную запись.
     */
    suspend fun delete(credentials: Credentials) {
        credentialsDao.delete(credentials)
    }

    /**
     * Получает одну учетную запись по ID.
     */
    suspend fun getCredentials(id: Int): Credentials? {
        return credentialsDao.getCredentials(id)
    }
}