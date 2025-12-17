package com.example.studenthelper3.fragments

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.databinding.FragmentTaskDetailsBinding
import com.example.studenthelper3.utils.NotificationScheduler
import java.io.File
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale

class TaskDetailsFragment : Fragment() {

    private var _binding: FragmentTaskDetailsBinding? = null
    private val binding get() = _binding!!

    private val taskId: Int by lazy {
        requireArguments().getInt("taskId", -1)
    }

    private val viewModel: TaskViewModel by viewModels {
        val application = activity?.application as StudentApplication
        TaskViewModelFactory(application.database.taskDao(), application.database.subjectDao())
    }

    private var currentTask: Task? = null
    // Используем lazy для загрузки массивов из ресурсов
    private val priorityArray: Array<String> by lazy { resources.getStringArray(R.array.task_priority) }
    private val weekArray: Array<String> by lazy { resources.getStringArray(R.array.week_numbers) }
    private val taskTypeNames: Array<String> by lazy { resources.getStringArray(R.array.task_types_full) }


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTaskDetailsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (taskId == -1) {
            Toast.makeText(context, "Ошибка: ID задания не передан.", Toast.LENGTH_SHORT).show()
            findNavController().popBackStack()
            return
        }

        // Наблюдаем за заданием
        viewModel.getTaskById(taskId).observe(viewLifecycleOwner) { task ->
            if (task != null) {
                currentTask = task
                // Наблюдаем за картой предметов (убеждаемся, что она загружена)
                viewModel.subjectMap.observe(viewLifecycleOwner) {
                    bindTaskDetails(task)
                }
            } else {
                Toast.makeText(context, "Задание не найдено.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

        // Слушатель для чекбокса
        binding.checkBoxDetailCompleted.setOnClickListener {
            currentTask?.let { task ->
                val isChecked = binding.checkBoxDetailCompleted.isChecked
                viewModel.updateTaskCompletion(task, isChecked)
                updateCompletionNotification(task, isChecked)
            }
        }

        binding.buttonDeleteTask.setOnClickListener {
            currentTask?.let { confirmDeleteTask(it) }
        }

        binding.buttonOpenFile.setOnClickListener {
            currentTask?.let { openAttachedFile(it) }
        }
    }

    private fun bindTaskDetails(task: Task) {
        val subjectName = viewModel.subjectMap.value?.get(task.subjectId)?.name ?: "Предмет не найден"
        val displayFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

        binding.textViewDetailTitle.text = task.title
        binding.textViewDetailSubject.text = "Предмет: $subjectName"

        // НОВОЕ: Тип задания (используем taskTypeIndex)
        val taskType = taskTypeNames.getOrNull(task.taskTypeIndex) ?: "Неизвестно"
        binding.textViewDetailTaskType.text = taskType

        // Дедлайн
        try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(task.dueDate)
            binding.textViewDetailDueDate.text = date?.let { displayFormat.format(it) } ?: task.dueDate
        } catch (e: Exception) {
            binding.textViewDetailDueDate.text = task.dueDate
        }

        // Приоритет
        val priorityName = priorityArray.getOrNull(task.priority) ?: "Низкий"
        binding.textViewDetailPriority.text = priorityName
        val priorityColor = when (task.priority) {
            2 -> ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark)
            1 -> ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark)
            else -> ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark)
        }
        binding.textViewDetailPriority.setTextColor(priorityColor)

        // Неделя
        val weekName = weekArray.getOrNull(task.weekNumber) ?: task.weekNumber.toString()
        binding.textViewDetailWeekNumber.text = weekName

        // Уведомление
        val timeString = String.format("%02d:%02d", task.notificationHour, task.notificationMinute)
        binding.textViewDetailNotification.text = "за ${task.notificationOffsetDays} дней в $timeString"

        // Описание
        binding.textViewDetailDescription.text = task.description ?: "Нет описания."

        // Статус выполнения
        binding.checkBoxDetailCompleted.isChecked = task.isCompleted

        // Файл
        setupFileDisplay(task)
    }

    private fun setupFileDisplay(task: Task) {
        if (!task.attachedFileUri.isNullOrEmpty()) {
            binding.buttonOpenFile.visibility = View.VISIBLE
            binding.textViewNoFile.visibility = View.GONE

            // Пытаемся отобразить имя файла (последний сегмент URI)
            val fileName = try {
                task.attachedFileUri?.substringAfterLast('/') ?: "Прикрепленный файл"
            } catch (e: Exception) {
                "Прикрепленный файл"
            }
            binding.buttonOpenFile.text = "Открыть Файл: $fileName"
        } else {
            binding.buttonOpenFile.visibility = View.GONE
            binding.textViewNoFile.visibility = View.VISIBLE
        }
    }

    private fun updateCompletionNotification(task: Task, isChecked: Boolean) {
        if (isChecked) {
            NotificationScheduler.cancelTaskNotification(requireContext(), task.id)
            Toast.makeText(context, "Задание выполнено! 🎉", Toast.LENGTH_SHORT).show()
        } else {
            NotificationScheduler.scheduleTaskNotification(requireContext(), task)
            Toast.makeText(context, "Задание снова активно.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmDeleteTask(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удаление задания")
            .setMessage("Вы уверены, что хотите удалить задание: '${task.title}'? Прикрепленный файл также будет удален.")
            .setPositiveButton("Удалить") { _, _ ->
                NotificationScheduler.cancelTaskNotification(requireContext(), task.id)
                deleteAttachedFile(task)
                viewModel.deleteTask(task)
                Toast.makeText(context, "Задание удалено.", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun deleteAttachedFile(task: Task) {
        try {
            if (!task.attachedFileUri.isNullOrEmpty()) {
                // Файлы сохранены через file.toURI().toString(), поэтому используем URI для создания объекта File
                val fileToDelete = File(URI(task.attachedFileUri))
                if (fileToDelete.exists()) {
                    fileToDelete.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Обычно не показываем это пользователю, но для отладки можно оставить:
            // Toast.makeText(context, "Ошибка при удалении файла: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAttachedFile(task: Task) {
        val localFileUriString = task.attachedFileUri
        val noteType = task.attachedFileType
        if (localFileUriString.isNullOrEmpty() || noteType.isNullOrEmpty()) return

        try {
            val file = File(URI(localFileUriString))
            if (!file.exists()) {
                Toast.makeText(context, "Ошибка: Файл задания не найден.", Toast.LENGTH_LONG).show()
                return
            }

            val mimeType = when (noteType) {
                "PDF" -> "application/pdf"
                "PHOTO" -> "image/*"
                else -> "*/*"
            }

            val fileUri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) // Добавлен флаг для безопасности
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Ошибка открытия файла: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}