package com.example.studenthelper3.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.studenthelper3.R
import com.example.studenthelper3.utils.NotificationConstants

class TaskNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationConstants.EXTRA_TASK_TITLE) ?: "Неизвестное задание"
        val taskId = intent.getIntExtra(NotificationConstants.EXTRA_TASK_ID, 0)

        // 1. Создание уведомления
        val builder = NotificationCompat.Builder(context, NotificationConstants.TASK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Замени на свою иконку!
            .setContentTitle("🔔 Дедлайн приближается!")
            .setContentText("Задание: $title истекает завтра.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        // 2. Отображение уведомления
        with(NotificationManagerCompat.from(context)) {
            // notificationId должен быть уникальным, используем ID задания
            notify(taskId, builder.build())
        }
    }
}