// com/example/studenthelper3/fragments/TasksFragment.kt (ОБНОВЛЕННЫЙ)

package com.example.studenthelper3.fragments

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.databinding.FragmentTasksBinding
import com.example.studenthelper3.utils.NotificationScheduler
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URI
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.Executors

class TasksFragment : Fragment() {
    private var _binding: FragmentTasksBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TaskViewModel by viewModels {
        val application = activity?.application as StudentApplication
        TaskViewModelFactory(application.database.taskDao(), application.database.subjectDao())
    }

    private lateinit var subjectMap: Map<Int, Subject>
    private var selectedDate: Calendar = Calendar.getInstance()

    private var attachedFileUri: String? = null
    private var attachedFileType: String? = null
    private var attachedFileNameTextView: TextView? = null

    private var notificationHour: Int = 9
    private var notificationMinute: Int = 0
    private var notificationTimeString: String = "09:00"

    // Загружаем массив типов заданий
    private val taskTypeNames: Array<String> by lazy {
        resources.getStringArray(R.array.task_types_full)
    }

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        attachedFileNameTextView?.let { textView ->
            handleFilePickerResult(result, textView)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTasksBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            subjectMap = subjects.associateBy { it.id }

            val adapter = TaskAdapter(
                subjectMap,
                onTaskChecked = { task, isChecked -> onTaskCompletionChanged(task, isChecked) },
                onTaskLongClicked = { task -> showTaskContextMenu(task); true },
                onTaskClicked = { task -> openTaskDetails(task) }
            )
            binding.recyclerViewTasks.adapter = adapter
            binding.recyclerViewTasks.layoutManager = LinearLayoutManager(context)

            viewModel.allTasks.observe(viewLifecycleOwner) { tasks ->
                adapter.submitList(tasks)
            }
        }

        binding.fabAddTask.setOnClickListener {
            showTaskDialog()
        }

        binding.buttonShowStats.setOnClickListener {
            findNavController().navigate(R.id.action_nav_tasks_to_statisticsFragment)
        }
    }

    private fun showTaskContextMenu(task: Task) {
        val optionsList = mutableListOf("Редактировать", "Удалить")
        if (!task.attachedFileUri.isNullOrEmpty()) {
            optionsList.add("Открыть прикрепленный файл")
        }
        val options = optionsList.toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle("${taskTypeNames[task.taskTypeIndex]}: ${task.title}") // Отображаем тип
            .setItems(options) { _, which ->
                when (options[which]) {
                    "Редактировать" -> showTaskDialog(taskToEdit = task)
                    "Удалить" -> confirmDeleteTask(task)
                    "Открыть прикрепленный файл" -> openAttachedFile(task)
                }
            }
            .show()
    }

    private fun openTaskDetails(task: Task) {
        try {
            val bundle = Bundle().apply { putInt("taskId", task.id) }
            // Проверить, что navigation action корректно настроен в mobile_navigation.xml
            findNavController().navigate(R.id.action_nav_tasks_to_taskDetailsFragment, bundle)
        } catch (e: Exception) {
            Toast.makeText(context, "Ошибка навигации: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun openAttachedFile(task: Task) {
        val localFileUriString = task.attachedFileUri
        val noteType = task.attachedFileType
        if (localFileUriString.isNullOrEmpty()) {
            Toast.makeText(context, "Файл не привязан.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            // Файлы, сохраненные локально через saveFileLocally, имеют схему file:///.
            val file = File(URI(localFileUriString))
            if (!file.exists()) {
                Toast.makeText(context, "Файл не найден. ${file.path}", Toast.LENGTH_SHORT).show()
                return
            }
            val mimeType = when (noteType) {
                "PDF" -> "application/pdf"
                "PHOTO" -> "image/*"
                else -> "*/*"
            }

            // Получаем FileProvider URI для доступа
            val fileUri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                // Добавляем флаг, чтобы избежать FileUriExposedException в будущих версиях
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Ошибка открытия: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }
    }

    private fun confirmDeleteTask(task: Task) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удаление задания")
            .setMessage("Удалить задание '${task.title}'?")
            .setPositiveButton("Удалить") { _, _ ->
                NotificationScheduler.cancelTaskNotification(requireContext(), task.id)
                deleteAttachedFile(task)
                viewModel.deleteTask(task)
                Toast.makeText(context, "Удалено.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun deleteAttachedFile(task: Task) {
        try {
            if (!task.attachedFileUri.isNullOrEmpty()) {
                val file = File(URI(task.attachedFileUri))
                if (file.exists()) file.delete()
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun showTaskDialog(taskToEdit: Task? = null) {
        if (!::subjectMap.isInitialized || subjectMap.isEmpty()) {
            Toast.makeText(context, "Сначала добавьте предмет!", Toast.LENGTH_LONG).show()
            return
        }

        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_task, null)
        val editTitle = dialogView.findViewById<EditText>(R.id.editTextTaskTitle)
        val spinnerTaskType = dialogView.findViewById<Spinner>(R.id.spinnerTaskType) // НОВОЕ
        val editDescription = dialogView.findViewById<EditText>(R.id.editTextTaskDescription)
        val spinnerSubjects = dialogView.findViewById<Spinner>(R.id.spinnerTaskSubjects)
        val buttonDueDate = dialogView.findViewById<Button>(R.id.buttonDueDate)
        val spinnerPriority = dialogView.findViewById<Spinner>(R.id.spinnerPriority)
        val spinnerTaskWeek = dialogView.findViewById<Spinner>(R.id.spinnerTaskWeek)
        val editTextNotificationDays = dialogView.findViewById<EditText>(R.id.editTextNotificationDays)
        val buttonNotificationTime = dialogView.findViewById<Button>(R.id.buttonNotificationTime)
        val buttonAttachFile = dialogView.findViewById<Button>(R.id.buttonAttachFile)
        val textViewAttachedFileName = dialogView.findViewById<TextView>(R.id.textViewAttachedFileName)
        attachedFileNameTextView = textViewAttachedFileName

        // Устанавливаем адаптер для SpinnerTaskType
        spinnerTaskType.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, taskTypeNames)

        // Инициализация при редактировании
        attachedFileUri = taskToEdit?.attachedFileUri
        attachedFileType = taskToEdit?.attachedFileType

        val subjectNames = subjectMap.values.map { it.name }
        spinnerSubjects.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, subjectNames)
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

        if (taskToEdit != null) {
            editTitle.setText(taskToEdit.title)
            spinnerTaskType.setSelection(taskToEdit.taskTypeIndex) // НОВОЕ
            editDescription.setText(taskToEdit.description)
            val subjectName = subjectMap[taskToEdit.subjectId]?.name
            val subjectIndex = subjectNames.indexOf(subjectName)
            if (subjectIndex != -1) spinnerSubjects.setSelection(subjectIndex)
            spinnerPriority.setSelection(taskToEdit.priority)
            spinnerTaskWeek.setSelection(taskToEdit.weekNumber)
            try { selectedDate.time = dateFormat.parse(taskToEdit.dueDate) ?: Date() } catch (e: Exception) {}
            editTextNotificationDays.setText(taskToEdit.notificationOffsetDays.toString())
            notificationHour = taskToEdit.notificationHour
            notificationMinute = taskToEdit.notificationMinute
            notificationTimeString = String.format("%02d:%02d", notificationHour, notificationMinute)

            if (!taskToEdit.attachedFileUri.isNullOrEmpty()) {
                // Если файл привязан, отображаем имя файла (или "Файл привязан" как заглушку)
                // Если нужно отображать реальное имя файла, потребуется его хранить (или извлекать из URI)
                textViewAttachedFileName.text = "Файл привязан"
                buttonAttachFile.text = "Сменить/Удалить Файл"
            }
        } else {
            selectedDate = Calendar.getInstance()
            notificationHour = 9; notificationMinute = 0; notificationTimeString = "09:00"
            editTextNotificationDays.setText("1")
            textViewAttachedFileName.text = "Файл не прикреплен"
        }

        updateDueDateButton(buttonDueDate)
        buttonNotificationTime.text = notificationTimeString

        buttonDueDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, year, month, day ->
                selectedDate.set(year, month, day)
                updateDueDateButton(buttonDueDate)
            }, selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH)).show()
        }

        buttonNotificationTime.setOnClickListener {
            TimePickerDialog(requireContext(), { _, h, m ->
                notificationHour = h; notificationMinute = m
                notificationTimeString = String.format("%02d:%02d", h, m)
                buttonNotificationTime.text = notificationTimeString
            }, notificationHour, notificationMinute, true).show()
        }

        buttonAttachFile.setOnClickListener { showFileSelectionOptions() }

        AlertDialog.Builder(context)
            .setTitle(if (taskToEdit == null) "Добавить" else "Редактировать")
            .setView(dialogView)
            .setPositiveButton(if (taskToEdit == null) "Создать" else "Сохранить") { _, _ ->
                val title = editTitle.text.toString().trim()

                if (title.isNotEmpty()) {
                    if (taskToEdit != null && attachedFileUri.isNullOrEmpty()) deleteAttachedFile(taskToEdit)

                    val description = editDescription.text.toString().ifEmpty { null }
                    val selectedSubjectId = subjectMap.entries.find { it.value.name == spinnerSubjects.selectedItem.toString() }?.key ?: return@setPositiveButton
                    val dueDateString = dateFormat.format(selectedDate.time)
                    val offsetDays = editTextNotificationDays.text.toString().toIntOrNull() ?: 1
                    val weekNumber = spinnerTaskWeek.selectedItemPosition
                    val taskTypeIndex = spinnerTaskType.selectedItemPosition // НОВОЕ

                    // Используем Task::class.java.newInstance() для создания временного объекта (требует пустого конструктора или использования .copy)
                    // Поскольку мы обновили Task, используем .copy()
                    val task = (taskToEdit ?: Task(id=0, subjectId=0, title="", description=null, dueDate="")).copy(
                        title = title,
                        taskTypeIndex = taskTypeIndex, // НОВОЕ
                        description = description,
                        subjectId = selectedSubjectId,
                        dueDate = dueDateString,
                        priority = spinnerPriority.selectedItemPosition,
                        notificationOffsetDays = offsetDays,
                        notificationHour = notificationHour,
                        notificationMinute = notificationMinute,
                        weekNumber = weekNumber,
                        attachedFileUri = attachedFileUri,
                        attachedFileType = attachedFileType
                    )

                    if (taskToEdit == null) viewModel.insertTask(task) { newId ->
                        if (newId > 0) {
                            NotificationScheduler.scheduleTaskNotification(requireContext(), task.copy(id = newId.toInt()))
                            Toast.makeText(context, "Создано.", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        viewModel.updateTask(task)
                        NotificationScheduler.scheduleTaskNotification(requireContext(), task)
                        Toast.makeText(context, "Обновлено.", Toast.LENGTH_SHORT).show()
                    }
                    attachedFileUri = null; attachedFileType = null; attachedFileNameTextView = null
                } else {
                    Toast.makeText(context, "Заголовок не может быть пустым.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ... (Остальные функции handleFilePickerResult, saveFileLocally, onTaskCompletionChanged, updateDueDateButton остаются без изменений)
    // ... (функция showFileSelectionOptions также остается без изменений, кроме логики UI при удалении)
    private fun showFileSelectionOptions() {
        val options = arrayOf("PDF", "Фото")

        val dialog = AlertDialog.Builder(requireContext())
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openFilePicker("application/pdf", "PDF")
                    1 -> openFilePicker("image/*", "PHOTO")
                }
            }

        // Если есть привязанный файл, добавляем опцию "Удалить"
        if (!attachedFileUri.isNullOrEmpty()) {
            dialog.setNeutralButton("Удалить файл") { _, _ ->
                attachedFileUri = null
                attachedFileType = null
                attachedFileNameTextView?.text = "Файл не прикреплен"
            }
        }
        dialog.show()
    }

    private fun openFilePicker(mimeType: String, fileType: String) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
        }
        attachedFileType = fileType
        filePickerLauncher.launch(intent)
    }

    private fun handleFilePickerResult(result: ActivityResult, textView: TextView) {
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                // Используем ContextCompat для получения доступа
                requireContext().contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                saveFileLocally(uri) { localUri, name ->
                    attachedFileUri = localUri
                    textView.text = name
                }
            }
        }
    }

    private fun saveFileLocally(uri: android.net.Uri, callback: (String, String) -> Unit) {
        Executors.newSingleThreadExecutor().execute {
            try {
                var fileName = "file_${System.currentTimeMillis()}"

                requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            fileName = cursor.getString(nameIndex)
                        }
                    }
                }

                val file = File(requireContext().filesDir, fileName)
                requireContext().contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(file).use { output -> input.copyTo(output) }
                }
                requireActivity().runOnUiThread { callback(file.toURI().toString(), fileName) }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun onTaskCompletionChanged(task: Task, isChecked: Boolean) {
        viewModel.updateTaskCompletion(task, isChecked)
        if (isChecked) NotificationScheduler.cancelTaskNotification(requireContext(), task.id)
        else NotificationScheduler.scheduleTaskNotification(requireContext(), task)
    }

    private fun updateDueDateButton(button: Button) {
        button.text = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(selectedDate.time)
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}