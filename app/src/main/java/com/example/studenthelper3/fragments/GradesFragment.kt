package com.example.studenthelper3.fragments

import android.app.AlertDialog
import android.app.DatePickerDialog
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
import com.example.studenthelper3.data.Grade
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.FragmentGradesBinding
import java.text.SimpleDateFormat
import java.util.*

class GradesFragment : Fragment() {

    private var _binding: FragmentGradesBinding? = null
    private val binding get() = _binding!!

    // ИЗМЕНЕНИЕ: Теперь GradesViewModelFactory доступен
    private val viewModel: GradesViewModel by viewModels {
        val application = activity?.application as StudentApplication
        GradesViewModelFactory(application.database.gradeDao(), application.database.subjectDao())
    }

    private lateinit var gradeAdapter: GradeAdapter
    private lateinit var subjectMap: Map<Int, Subject>
    private var selectedDate: Calendar = Calendar.getInstance()

    // Константа для "Все оценки"
    private val ALL_SUBJECTS_NAME = "Все оценки"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGradesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Инициализация адаптера и RecyclerView
        gradeAdapter = GradeAdapter(
            onItemClicked = { grade ->
                showAddGradeDialog(grade) // Клик по элементу: Редактировать
            },
            onDeleteClicked = { grade ->
                confirmAndDeleteGrade(grade) // Клик по кнопке: Удалить
            }
        )
        binding.recyclerViewGrades.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewGrades.adapter = gradeAdapter

        // 2. Настройка фильтра
        setupSubjectFilter()

        // 3. Наблюдение за оценками и расчет GPA
        viewModel.filteredGradesWithSubjects.observe(viewLifecycleOwner) { gradesWithSubjects ->
            gradeAdapter.submitList(gradesWithSubjects)

            val gradesList = gradesWithSubjects.map { it.grade }

            // Обновление GPA/Итогового балла
            updateGpaDisplay(gradesList)
        }

        // 4. Кнопка добавления/редактирования
        binding.fabAddGrade.setOnClickListener {
            showAddGradeDialog(null) // Передаем null для создания новой оценки
        }
    }

    private fun setupSubjectFilter() {
        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            subjectMap = subjects.associateBy { it.id }

            // Создаем список для Spinner: "Все оценки" + Предметы
            val spinnerList = mutableListOf(ALL_SUBJECTS_NAME)
            spinnerList.addAll(subjects.map { it.name })

            val adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                spinnerList
            )
            binding.spinnerSubjectFilter.adapter = adapter

            // Восстанавливаем предыдущий выбор, если он был
            val currentId = viewModel.selectedSubjectId.value
            val currentSubject = subjectMap.entries.find { it.key == currentId }?.value
            val selectionIndex = if (currentSubject != null) spinnerList.indexOf(currentSubject.name) else 0
            binding.spinnerSubjectFilter.setSelection(selectionIndex)


            binding.spinnerSubjectFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val selectedName = spinnerList[position]
                    val selectedId = if (position == 0) {
                        null // Все оценки (ID = null)
                    } else {
                        subjectMap.entries.find { it.value.name == selectedName }?.key
                    }

                    // Обновляем ViewModel
                    viewModel.setSelectedSubjectId(selectedId)

                    // Обновляем заголовок
                    binding.textViewGradesTitle.text = if (selectedId == null) {
                        "Все оценки"
                    } else {
                        "Оценки по предмету: $selectedName"
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    // Ничего не делаем
                }
            }
        }
    }

    // Обновление отображения GPA/Итоговой оценки
    private fun updateGpaDisplay(grades: List<Grade>) {
        val selectedId = viewModel.selectedSubjectId.value

        // Находим TextView внутри CardView. Обратите внимание, что ID 'textViewOverallGpa' уже находится в корне CardView.
        val gpaTextView = binding.textViewOverallGpa
        val titleTextView = binding.cardOverallGpa.getChildAt(0).findViewById<TextView>(R.id.textViewOverallGpa).parent as LinearLayout
        val titleGpaTextView = titleTextView.getChildAt(0) as TextView


        if (selectedId != null) {
            // Выбран конкретный предмет: Показываем итоговую оценку по формуле
            val finalScore = viewModel.calculateSubjectFinalScore(grades)
            gpaTextView.text = String.format("%.2f", finalScore)
            titleGpaTextView.text = "Итоговая оценка (%):"
        } else {
            // Выбраны все предметы: Показываем общий средний балл (Platonus Score)
            val platonusScores = viewModel.calculatePlatonusSubjectScores(grades)
            val overallPlatonusScore = if (platonusScores.isNotEmpty()) platonusScores.values.average() else 0.0
            gpaTextView.text = String.format("%.2f", overallPlatonusScore)
            titleGpaTextView.text = "Общий средний балл (%):"
        }
    }


    private fun confirmAndDeleteGrade(grade: Grade) {
        val subjectName = subjectMap[grade.subjectId]?.name ?: "Неизвестно"
        AlertDialog.Builder(requireContext())
            .setTitle("Подтвердите удаление")
            .setMessage("Вы уверены, что хотите удалить оценку '${grade.assignmentName}' по предмету '$subjectName'? Это действие необратимо.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteGrade(grade.id)
                Toast.makeText(context, "Оценка удалена: ${grade.assignmentName}", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAddGradeDialog(gradeToEdit: Grade?) {
        if (!::subjectMap.isInitialized || subjectMap.isEmpty()) {
            Toast.makeText(context, "Сначала добавьте предмет в разделе 'Учебная программа'!", Toast.LENGTH_LONG).show()
            return
        }

        val isEditing = gradeToEdit != null

        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_grade, null)
        val spinnerSubjects = dialogView.findViewById<Spinner>(R.id.spinnerGradeSubjects)
        val spinnerGradeType = dialogView.findViewById<Spinner>(R.id.spinnerGradeType)
        val editAssignmentName = dialogView.findViewById<EditText>(R.id.editTextAssignmentName)
        val editScore = dialogView.findViewById<EditText>(R.id.editTextScore)
        val spinnerGradeWeek = dialogView.findViewById<Spinner>(R.id.spinnerGradeWeek)
        val buttonDate = dialogView.findViewById<Button>(R.id.buttonGradeDate)

        // Настройка Spinner (Предметы)
        val subjectNames = subjectMap.values.map { it.name }
        spinnerSubjects.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            subjectNames
        )

        // Установка значений для редактирования
        if (isEditing && gradeToEdit != null) {
            editAssignmentName.setText(gradeToEdit.assignmentName)
            editScore.setText(gradeToEdit.score.toString())

            // Установка выбранного предмета
            val currentSubjectName = subjectMap[gradeToEdit.subjectId]?.name
            val subjectPosition = subjectNames.indexOf(currentSubjectName)
            if (subjectPosition != -1) spinnerSubjects.setSelection(subjectPosition)

            // Установка выбранного типа оценки
            spinnerGradeType.setSelection(gradeToEdit.typeIndex)

            // Установка выбранной недели
            spinnerGradeWeek.setSelection(gradeToEdit.weekNumber)

            // Установка даты
            try {
                val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                selectedDate.time = dbDateFormat.parse(gradeToEdit.date) ?: Date()
            } catch (e: Exception) {
                // Использовать текущую дату
            }
        } else {
            // Установка текущей даты для новой оценки
            selectedDate = Calendar.getInstance()
            // Установим тип по умолчанию в "Прочее" (индекс 9)
            spinnerGradeType.setSelection(9)
        }

        updateGradeDateButton(buttonDate)

        // Выбор даты
        buttonDate.setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    selectedDate.set(year, month, dayOfMonth)
                    updateGradeDateButton(buttonDate)
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(if (isEditing) "Редактировать оценку" else "Добавить оценку")
            .setView(dialogView)
            .setPositiveButton(if (isEditing) "Сохранить" else "Добавить") { _, _ ->
                saveGrade(
                    isEditing,
                    gradeToEdit,
                    spinnerSubjects,
                    spinnerGradeType,
                    editAssignmentName,
                    editScore,
                    spinnerGradeWeek
                )
            }
            .setNegativeButton("Отмена", null)
            .create()

        // Скрываем кнопку удаления в диалоге, так как теперь она есть в списке
        dialogView.findViewById<Button>(R.id.buttonDeleteGrade)?.visibility = View.GONE


        dialog.show()
    }

    private fun saveGrade(
        isEditing: Boolean,
        gradeToEdit: Grade?,
        spinnerSubjects: Spinner,
        spinnerGradeType: Spinner,
        editAssignmentName: EditText,
        editScore: EditText,
        spinnerGradeWeek: Spinner
    ) {
        val assignmentName = editAssignmentName.text.toString().trim()
        val score = editScore.text.toString().toDoubleOrNull()

        val weight = 1.0

        if (assignmentName.isEmpty() || score == null) {
            Toast.makeText(context, "Заполните все поля (Оценка должна быть числом).", Toast.LENGTH_LONG).show()
            return
        }

        val selectedSubjectName = spinnerSubjects.selectedItem.toString()
        val selectedSubjectId = subjectMap.entries.find { it.value.name == selectedSubjectName }?.key ?: return

        val selectedTypeIndex = spinnerGradeType.selectedItemPosition
        val selectedWeekNumber = spinnerGradeWeek.selectedItemPosition

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateString = dateFormat.format(selectedDate.time)

        if (isEditing && gradeToEdit != null) {
            val updatedGrade = gradeToEdit.copy(
                assignmentName = assignmentName,
                score = score,
                weight = weight,
                typeIndex = selectedTypeIndex,
                date = dateString,
                weekNumber = selectedWeekNumber,
                subjectId = selectedSubjectId
            )
            viewModel.insertGrade(updatedGrade)
            Toast.makeText(context, "Оценка обновлена.", Toast.LENGTH_SHORT).show()
        } else {
            val newGrade = Grade(
                subjectId = selectedSubjectId,
                assignmentName = assignmentName,
                score = score,
                weight = weight,
                date = dateString,
                typeIndex = selectedTypeIndex,
                weekNumber = selectedWeekNumber
            )
            viewModel.insertGrade(newGrade) {
                Toast.makeText(context, "Оценка добавлена.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateGradeDateButton(button: Button) {
        val format = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        button.text = format.format(selectedDate.time)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}