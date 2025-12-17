package com.example.studenthelper3.fragments

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Lesson
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.FragmentPlannerBinding
import java.util.Calendar
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Locale

class PlannerFragment : Fragment() {

    private var _binding: FragmentPlannerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PlannerViewModel by viewModels {
        val application = activity?.application as StudentApplication
        PlannerViewModelFactory(application.database.lessonDao(), application.database.subjectDao())
    }

    private lateinit var subjectMap: Map<Int, Subject>
    private var selectedStartTime: Calendar = Calendar.getInstance()
    private var selectedEndTime: Calendar = Calendar.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Получаем список предметов
        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            if (subjects.isNotEmpty()) {
                subjectMap = subjects.associateBy { it.id }
            } else {
                subjectMap = emptyMap()
            }

            // 2. Настройка списка занятий
            // ИСПОЛЬЗУЕМ НОВЫЙ КОНСТРУКТОР LessonAdapter, который принимает обработчик удаления
            val adapter = LessonAdapter(subjectMap, ::confirmDeleteLesson)
            binding.recyclerViewLessons.adapter = adapter
            binding.recyclerViewLessons.layoutManager = LinearLayoutManager(context)

            // 3. Наблюдаем за расписанием
            viewModel.allLessons.observe(viewLifecycleOwner) { lessons ->
                adapter.submitList(lessons)
                // Отображение заглушки
                // binding.textViewEmptyList.visibility = if (lessons.isEmpty()) View.VISIBLE else View.GONE
            }
        }

        // 4. Кнопка добавления занятия
        binding.fabAddLesson.setOnClickListener {
            showAddLessonDialog()
        }
    }

    // ----------------------------------------------------------------------
    // --- ЛОГИКА УДАЛЕНИЯ ---
    // ----------------------------------------------------------------------

    /**
     * Диалог подтверждения удаления занятия. Вызывается из LessonAdapter.
     */
    private fun confirmDeleteLesson(lesson: Lesson) {
        val subjectName = subjectMap[lesson.subjectId]?.name ?: "Неизвестный предмет"
        val dayName = resources.getStringArray(R.array.days_of_week)[lesson.dayOfWeek - 1]

        AlertDialog.Builder(requireContext())
            .setTitle("Удалить занятие")
            .setMessage("Вы уверены, что хотите удалить занятие по предмету '${subjectName}' (${lesson.lessonType}) в ${dayName} с ${lesson.startTime}?")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteLesson(lesson)
                Toast.makeText(context, "Занятие удалено.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ----------------------------------------------------------------------
    // --- ЛОГИКА ДОБАВЛЕНИЯ (БЕЗ ИЗМЕНЕНИЙ) ---
    // ----------------------------------------------------------------------

    private fun showAddLessonDialog() {
        if (!::subjectMap.isInitialized || subjectMap.isEmpty()) {
            Toast.makeText(context, "Сначала добавьте предмет в разделе 'Учебная программа'!", Toast.LENGTH_LONG).show()
            return
        }

        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_lesson, null)
        val spinnerSubjects = dialogView.findViewById<Spinner>(R.id.spinnerSubjects)
        val spinnerDay = dialogView.findViewById<Spinner>(R.id.spinnerDay)
        val spinnerType = dialogView.findViewById<Spinner>(R.id.spinnerType)
        val buttonStartTime = dialogView.findViewById<Button>(R.id.buttonStartTime)
        val buttonEndTime = dialogView.findViewById<Button>(R.id.buttonEndTime)
        val editTextRoomLocation = dialogView.findViewById<EditText>(R.id.editTextRoomLocation)
        val editTextCourse = dialogView.findViewById<EditText>(R.id.editTextCourse)
        val editTextSemester = dialogView.findViewById<EditText>(R.id.editTextSemester)

        // Настройка Spinner (Предметы)
        val subjectNames = subjectMap.values.map { it.name }
        spinnerSubjects.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            subjectNames
        )

        // Инициализация времени по умолчанию
        selectedStartTime = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 8); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        selectedEndTime = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }

        updateTimeButton(buttonStartTime, selectedStartTime)
        updateTimeButton(buttonEndTime, selectedEndTime)

        // Выбор времени начала
        buttonStartTime.setOnClickListener {
            showTimePicker(buttonStartTime, selectedStartTime) { hour, minute ->
                selectedStartTime.set(Calendar.HOUR_OF_DAY, hour)
                selectedStartTime.set(Calendar.MINUTE, minute)
                updateTimeButton(buttonStartTime, selectedStartTime)

                if (selectedEndTime.timeInMillis <= selectedStartTime.timeInMillis) {
                    selectedEndTime.timeInMillis = selectedStartTime.timeInMillis + TimeUnit.HOURS.toMillis(1)
                    updateTimeButton(buttonEndTime, selectedEndTime)
                }
            }
        }

        // Выбор времени окончания
        buttonEndTime.setOnClickListener {
            showTimePicker(buttonEndTime, selectedEndTime) { hour, minute ->
                val tempEndTime = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val tempStartTime = selectedStartTime.clone() as Calendar
                tempStartTime.set(Calendar.SECOND, 0)
                tempStartTime.set(Calendar.MILLISECOND, 0)

                if (tempEndTime.timeInMillis <= tempStartTime.timeInMillis) {
                    Toast.makeText(context, "Время окончания должно быть позже времени начала!", Toast.LENGTH_LONG).show()
                } else {
                    selectedEndTime.set(Calendar.HOUR_OF_DAY, hour)
                    selectedEndTime.set(Calendar.MINUTE, minute)
                    updateTimeButton(buttonEndTime, selectedEndTime)
                }
            }
        }

        AlertDialog.Builder(context)
            .setTitle("Добавить занятие")
            .setView(dialogView)
            .setPositiveButton("Добавить") { _, _ ->
                saveLesson(
                    spinnerSubjects, spinnerDay, spinnerType, editTextRoomLocation,
                    editTextCourse, editTextSemester
                )
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showTimePicker(button: Button, calendar: Calendar, onTimeSet: (Int, Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                onTimeSet(hourOfDay, minute)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true // 24-часовой формат
        ).show()
    }

    private fun updateTimeButton(button: Button, calendar: Calendar) {
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        button.text = format.format(calendar.time)
    }

    private fun saveLesson(
        spinnerSubjects: Spinner,
        spinnerDay: Spinner,
        spinnerType: Spinner,
        editTextRoomLocation: EditText,
        editTextCourse: EditText,
        editTextSemester: EditText
    ) {
        val selectedSubjectName = spinnerSubjects.selectedItem.toString()
        val subjectId = subjectMap.entries.find { it.value.name == selectedSubjectName }?.key
        val dayOfWeek = spinnerDay.selectedItemPosition + 1
        val lessonType = spinnerType.selectedItem.toString()
        val roomLocation = editTextRoomLocation.text.toString().trim().ifEmpty { null }
        val course = editTextCourse.text.toString().toIntOrNull()
        val semester = editTextSemester.text.toString().toIntOrNull()

        if (subjectId == null || selectedStartTime.timeInMillis >= selectedEndTime.timeInMillis) {
            Toast.makeText(context, "Неверные данные: Выберите предмет и проверьте, что время окончания позже времени начала.", Toast.LENGTH_LONG).show()
            return
        }

        val diffMillis = selectedEndTime.timeInMillis - selectedStartTime.timeInMillis
        val durationMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis).toInt()

        val lesson = Lesson(
            subjectId = subjectId,
            dayOfWeek = dayOfWeek,
            startTime = updateTimeFormat(selectedStartTime),
            endTime = updateTimeFormat(selectedEndTime),
            durationMinutes = durationMinutes,
            lessonType = lessonType,
            roomLocation = roomLocation,
            course = course,
            semester = semester
        )

        viewModel.insertLesson(lesson)
        Toast.makeText(context, "Занятие добавлено: $durationMinutes мин", Toast.LENGTH_SHORT).show()
    }

    private fun updateTimeFormat(calendar: Calendar): String {
        val format = SimpleDateFormat("HH:mm", Locale.getDefault())
        return format.format(calendar.time)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}