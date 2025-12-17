package com.example.studenthelper3.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.Toast // <<< ИМПОРТ ИСПРАВЛЕНИЯ ОШИБКИ
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.receivers.TaskNotificationReceiver
import java.util.Calendar
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat // Добавлено для явного импорта

// Константы для уведомлений
object NotificationConstants {
    const val TASK_CHANNEL_ID = "TASK_CHANNEL_ID"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_ID = "extra_task_id"
}

// Класс для планирования уведомлений
object NotificationScheduler {

    // Запланировать уведомление о дедлайне
    fun scheduleTaskNotification(context: Context, task: Task) {
        if (task.id == 0) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val intent = Intent(context, TaskNotificationReceiver::class.java).apply {
            putExtra(NotificationConstants.EXTRA_TASK_TITLE, task.title)
            putExtra(NotificationConstants.EXTRA_TASK_ID, task.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 3. Вычисляем время для будильника с учетом пользовательских настроек
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())

        try {
            val date = dateFormat.parse(task.dueDate)
            val calendar = Calendar.getInstance().apply {
                if (date != null) {
                    time = date
                }

                // === ИСПОЛЬЗУЕМ ПОЛЬЗОВАТЕЛЬСКИЕ НАСТРОЙКИ ЧАСА И МИНУТЫ ===
                set(Calendar.HOUR_OF_DAY, task.notificationHour)
                set(Calendar.MINUTE, task.notificationMinute)
                set(Calendar.SECOND, 0)

                // === ИСПОЛЬЗУЕМ ПОЛЬЗОВАТЕЛЬСКОЕ СМЕЩЕНИЕ ПО ДНЯМ ===
                add(Calendar.DAY_OF_YEAR, -task.notificationOffsetDays)
            }

            val triggerTime = calendar.timeInMillis

            if (triggerTime <= System.currentTimeMillis()) {
                Toast.makeText(context, "Напоминание о задании '${task.title}' должно было сработать раньше. Проверьте дату.", Toast.LENGTH_LONG).show()
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
                Toast.makeText(context, "Уведомление о задании '${task.title}' запланировано (примерно).", Toast.LENGTH_SHORT).show()
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
                Toast.makeText(context, "Уведомление о задании '${task.title}' запланировано (точно).", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            // Используем Log.e, чтобы не зависеть от Toast в случае контекста
            Log.e("NotificationScheduler", "Ошибка планирования уведомления: ${e.message}")
            Toast.makeText(context, "Ошибка планирования уведомления.", Toast.LENGTH_SHORT).show()
        }
    }

    // Функция для отмены уведомления (остается без изменений)
    fun cancelTaskNotification(context: Context, taskId: Int) {
        val intent = Intent(context, TaskNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
    }
}