package com.example.studenthelper3.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Сущность (таблица) для хранения учетных данных студента.
 * Используется для Wi-Fi, порталов и прочих аккаунтов.
 */
@Entity(tableName = "credentials_table")
data class Credentials(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    // Тип учетной записи (например, "Wi-Fi", "Портал Moodle", "Библиотека")
    @ColumnInfo(name = "account_type")
    val accountType: String,

    // Имя учетной записи (например, "Wi-Fi Сеть Общаги", "Логин Moodle", "Сайт Library.ru")
    @ColumnInfo(name = "name")
    val name: String,

    // Логин или имя пользователя (для Wi-Fi это может быть SSID или оставлено пустым)
    @ColumnInfo(name = "username")
    val username: String? = null,

    // Пароль или ключ доступа
    // В реальном приложении: должен храниться в зашифрованном виде!
    @ColumnInfo(name = "password")
    val password: String,

    // Дополнительные примечания (например, "Срок действия до...")
    @ColumnInfo(name = "notes")
    val notes: String? = null
)