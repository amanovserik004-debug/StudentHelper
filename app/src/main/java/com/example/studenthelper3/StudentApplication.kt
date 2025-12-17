package com.example.studenthelper3

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.studenthelper3.data.StudentDatabase

class StudentApplication : Application() {

    // ... (оставь val database без изменений)
    val database by lazy { StudentDatabase.getDatabase(this) }

    val gradeDao by lazy { database.gradeDao() }

    // ДОБАВЬ ФУНКЦИЮ onCreate И ФУНКЦИЮ createNotificationChannel
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel() // Вызываем создание канала при запуске
    }

    private fun createNotificationChannel() {
        // Канал обязателен с Android 8.0 (API 26)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Напоминания StudentHelper"
            val descriptionText = "Уведомления о дедлайнах и занятиях"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("TASK_CHANNEL_ID", name, importance).apply {
                description = descriptionText
            }

            // Регистрируем канал в системе
            val notificationManager: NotificationManager =
                getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    // ...
}