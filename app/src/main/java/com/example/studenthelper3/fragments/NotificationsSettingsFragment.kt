package com.example.studenthelper3.fragments

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.studenthelper3.databinding.FragmentNotificationsSettingsBinding

class NotificationsSettingsFragment : Fragment() {

    private var _binding: FragmentNotificationsSettingsBinding? = null
    private val binding get() = _binding!!

    // Имя для SharedPreferences
    private val PREFS_NAME = "notification_prefs"

    // Ключи настроек
    private val KEY_MASTER = "master_notifications_enabled"
    private val KEY_TASKS = "task_reminders_enabled"
    private val KEY_DEADLINES = "deadline_alerts_enabled"
    private val KEY_LESSONS = "lesson_reminders_enabled"
    private val KEY_SCHEDULE = "schedule_changes_enabled"
    private val KEY_GRADES = "grade_updates_enabled"


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Загрузка сохраненных настроек (или значений по умолчанию)
        loadSettings()

        // 2. Установка слушателей для сохранения настроек при изменении
        setupListeners()

        // 3. Установка логики главного переключателя
        setupMasterSwitchLogic()
    }

    private fun loadSettings() {
        // Используем SharedPreferences (для реального сохранения настроек)
        val prefs = activity?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return

        binding.switchMasterNotifications.isChecked = prefs.getBoolean(KEY_MASTER, true)
        binding.switchTaskReminders.isChecked = prefs.getBoolean(KEY_TASKS, true)
        binding.switchDeadlineAlerts.isChecked = prefs.getBoolean(KEY_DEADLINES, true)
        binding.switchLessonReminders.isChecked = prefs.getBoolean(KEY_LESSONS, true)
        binding.switchScheduleChanges.isChecked = prefs.getBoolean(KEY_SCHEDULE, false)
        binding.switchGradeUpdates.isChecked = prefs.getBoolean(KEY_GRADES, true)

        // При загрузке блокируем/разблокируем дочерние элементы в зависимости от главного переключателя
        setChildSwitchesEnabled(binding.switchMasterNotifications.isChecked)
    }

    private fun setupListeners() {
        val switches = listOf(
            binding.switchMasterNotifications to KEY_MASTER,
            binding.switchTaskReminders to KEY_TASKS,
            binding.switchDeadlineAlerts to KEY_DEADLINES,
            binding.switchLessonReminders to KEY_LESSONS,
            binding.switchScheduleChanges to KEY_SCHEDULE,
            binding.switchGradeUpdates to KEY_GRADES
        )

        val prefs = activity?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.edit() ?: return

        switches.forEach { (switchView, key) ->
            switchView.setOnCheckedChangeListener { _, isChecked ->
                // Сохранение состояния
                prefs.putBoolean(key, isChecked).apply()
                Toast.makeText(context, "Настройка '$key' сохранена: $isChecked", Toast.LENGTH_SHORT).show()

                // Дополнительная логика для главного переключателя
                if (key == KEY_MASTER) {
                    setChildSwitchesEnabled(isChecked)
                }
            }
        }
    }

    private fun setChildSwitchesEnabled(isEnabled: Boolean) {
        binding.switchTaskReminders.isEnabled = isEnabled
        binding.switchDeadlineAlerts.isEnabled = isEnabled
        binding.switchLessonReminders.isEnabled = isEnabled
        binding.switchScheduleChanges.isEnabled = isEnabled
        binding.switchGradeUpdates.isEnabled = isEnabled
    }

    private fun setupMasterSwitchLogic() {
        binding.switchMasterNotifications.setOnCheckedChangeListener { _, isChecked ->
            // Это уже обрабатывается в setupListeners, но на случай ручной логики:
            setChildSwitchesEnabled(isChecked)

            if (!isChecked) {
                Toast.makeText(context, "Все уведомления отключены", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}