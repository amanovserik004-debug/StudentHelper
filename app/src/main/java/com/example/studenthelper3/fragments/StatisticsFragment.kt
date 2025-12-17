package com.example.studenthelper3.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.FragmentStatisticsBinding
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.*
import kotlin.collections.ArrayList

class StatisticsFragment : Fragment() {

    private var _binding: FragmentStatisticsBinding? = null
    private val binding get() = _binding!!

    // ИСПРАВЛЕНИЕ: Используем lateinit для инициализации в onViewCreated
    private lateinit var viewModel: TaskViewModel

    // Константы цветов для диаграмм
    private val CHART_COLORS = listOf(
        Color.rgb(103, 58, 183), // Purple (0)
        Color.rgb(255, 152, 0),  // Orange (1)
        Color.rgb(76, 175, 80),  // Green (2)
        Color.rgb(244, 67, 54),  // Red (3)
        Color.rgb(0, 150, 136),  // Teal (4)
        Color.rgb(3, 169, 244),  // Blue (5)
        Color.rgb(255, 87, 34),  // Deep Orange (6)
        Color.rgb(121, 85, 72),  // Brown (7)
        Color.rgb(158, 158, 158) // Grey (8)
    )

    private var allSubjects: List<Subject> = emptyList()
    private val taskTypeNames: Array<String> by lazy {
        resources.getStringArray(R.array.task_types_full)
    }

    // Переменные для состояния фильтрации
    private var selectedSubjectId: Int? = null
    private var selectedCourse: Int = 0 // 0 = Все курсы
    private var selectedSemester: Int = 0 // 0 = Все семестры

    // LiveData для отфильтрованных задач (будет инициализировано после ViewModel)
    private lateinit var filteredTasksLiveData: LiveData<List<Task>>


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStatisticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ИНИЦИАЛИЗАЦИЯ: ViewModel и LiveData
        val application = requireActivity().application as StudentApplication
        val factory = TaskViewModelFactory(application.database.taskDao(), application.database.subjectDao())
        viewModel = androidx.lifecycle.ViewModelProvider(this, factory).get(TaskViewModel::class.java)

        // Инициализация LiveData после ViewModel
        filteredTasksLiveData = MediatorLiveData<List<Task>>().apply {
            var allTasks: List<Task> = emptyList()

            // Источник 1: Все задачи
            addSource(viewModel.allTasks) { tasks ->
                allTasks = tasks
                value = applyFilters(allTasks)
            }

            // Источник 2: Изменения фильтров
            val filterChangeNotifier = MutableLiveData(Unit)
            addSource(filterChangeNotifier) {
                value = applyFilters(allTasks)
            }

            // Обновление при изменении любого фильтра
            fun notifyFilterChange() {
                filterChangeNotifier.value = Unit
            }

            (this as MediatorLiveData<List<Task>>).addSource(viewModel.allSubjects) { subjects ->
                allSubjects = subjects
                notifyFilterChange()
            }
        }
        // Конец ИНИЦИАЛИЗАЦИИ

        setupChartAppearance()
        setupFilters() // Настраиваем спиннеры и слушателей

        filteredTasksLiveData.observe(viewLifecycleOwner) { filteredTasks ->
            // Фильтрация выполненных и незавершенных задач
            val completedTasks = filteredTasks.filter { it.isCompleted }
            val pendingTasks = filteredTasks.filter { !it.isCompleted }

            binding.textViewTotalCompleted.text = completedTasks.size.toString()

            // Обновление всех графиков на основе отфильтрованных данных
            displayTaskStatusPieChart(completedTasks.size, pendingTasks.size)
            displayPriorityBarChart(pendingTasks)
            displayTaskTypePieChart(filteredTasks)
            // displayWeeklyLineChart(filteredTasks)
        }
    }

    // --- Логика Фильтрации ---

    private fun setupFilters() {
        // 1. Настройка спиннера предметов
        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            val subjectNames = listOf("Все предметы") + subjects.map { it.name }
            val subjectAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, subjectNames)
            binding.spinnerStatsSubject.adapter = subjectAdapter
        }

        // 2. Настройка спиннеров Курса и Семестра
        val courseAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.default_courses, android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerStatsCourse.adapter = courseAdapter

        val semesterAdapter = ArrayAdapter.createFromResource(requireContext(), R.array.default_semesters, android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerStatsSemester.adapter = semesterAdapter

        // 3. Слушатели для спиннеров
        val itemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (parent?.id) {
                    R.id.spinnerStatsCourse -> selectedCourse = position
                    R.id.spinnerStatsSemester -> selectedSemester = position
                    R.id.spinnerStatsSubject -> {
                        val subjectName = parent.getItemAtPosition(position).toString()
                        selectedSubjectId = if (position == 0) null else allSubjects.find { it.name == subjectName }?.id
                    }
                }
                // Принудительное обновление LiveData
                (filteredTasksLiveData as? MediatorLiveData<List<Task>>)?.value = applyFilters(viewModel.allTasks.value ?: emptyList())
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.spinnerStatsCourse.onItemSelectedListener = itemSelectedListener
        binding.spinnerStatsSemester.onItemSelectedListener = itemSelectedListener
        binding.spinnerStatsSubject.onItemSelectedListener = itemSelectedListener
    }

    private fun applyFilters(allTasks: List<Task>): List<Task> {
        return allTasks.filter { task ->
            // Фильтр по предмету
            val subjectMatch = selectedSubjectId == null || task.subjectId == selectedSubjectId

            // Фильтр по курсу и семестру (оставлено как заглушка, так как Task/Subject не содержат этих полей)
            val courseMatch = selectedCourse == 0
            val semesterMatch = selectedSemester == 0

            subjectMatch && courseMatch && semesterMatch
        }
    }


    // --- Логика Графиков ---

    private fun setupChartAppearance() {
        // Настройка круговой диаграммы Статуса
        binding.pieChartStatus.apply {
            description.isEnabled = false
            setEntryLabelColor(Color.BLACK)
            setHoleColor(Color.TRANSPARENT)
            setTransparentCircleAlpha(0)
            centerText = "Статус Задач"
            setCenterTextSize(10f)
            legend.isEnabled = true
        }

        // Настройка круговой диаграммы Типов
        binding.pieChartTaskType.apply {
            description.isEnabled = false
            setEntryLabelColor(Color.BLACK)
            setHoleColor(Color.TRANSPARENT)
            setTransparentCircleAlpha(0)
            centerText = "Типы Задач"
            setCenterTextSize(10f)
            legend.isEnabled = true
        }

        // Настройка гистограммы
        binding.barChartPriority.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            axisRight.isEnabled = false
            axisLeft.setDrawGridLines(true)
            axisLeft.granularity = 1f
            axisLeft.axisMinimum = 0f
        }

        // Настройка линейного графика
        binding.lineChartWeekly.apply {
            description.isEnabled = false
            legend.isEnabled = false
            setDrawGridBackground(false)
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.setDrawGridLines(false)
            axisRight.isEnabled = false
            axisLeft.setDrawGridLines(true)
        }
    }


    private fun displayTaskStatusPieChart(completedCount: Int, pendingCount: Int) {
        val entries = ArrayList<PieEntry>()

        if (completedCount > 0) entries.add(PieEntry(completedCount.toFloat(), "Выполнено ($completedCount)"))
        if (pendingCount > 0) entries.add(PieEntry(pendingCount.toFloat(), "В процессе ($pendingCount)"))

        val dataSet = PieDataSet(entries, "").apply {
            colors = listOf(CHART_COLORS[2], CHART_COLORS[1]) // Green and Orange
            sliceSpace = 2f
            valueTextSize = 12f
            valueTextColor = Color.BLACK
        }

        val data = PieData(dataSet)
        binding.pieChartStatus.data = data
        binding.pieChartStatus.animateY(900)
        binding.pieChartStatus.invalidate()
    }

    // Круговая диаграмма по типам заданий
    private fun displayTaskTypePieChart(tasks: List<Task>) {
        val typeCounts = tasks.groupBy { it.taskTypeIndex }.mapValues { it.value.size }
        val entries = ArrayList<PieEntry>()
        val colors = ArrayList<Int>()

        // Сортируем по индексу для стабильности
        typeCounts.entries.sortedBy { it.key }.forEach { (typeIndex, count) ->
            if (count > 0) {
                val typeName = taskTypeNames.getOrNull(typeIndex) ?: "Неизвестно"
                entries.add(PieEntry(count.toFloat(), "$typeName ($count)"))
                colors.add(CHART_COLORS[typeIndex % CHART_COLORS.size]) // Используем цвета по модулю
            }
        }

        val dataSet = PieDataSet(entries, "").apply {
            this.colors = colors
            sliceSpace = 2f
            valueTextSize = 12f
            valueTextColor = Color.BLACK
        }

        val data = PieData(dataSet)
        binding.pieChartTaskType.data = data
        binding.pieChartTaskType.animateY(900)
        binding.pieChartTaskType.invalidate()
    }


    private fun displayPriorityBarChart(pendingTasks: List<Task>) {
        // Используем только незавершенные задачи, как было в вашем первоначальном коде
        val low = pendingTasks.count { it.priority == 0 } // Низкий (0)
        val medium = pendingTasks.count { it.priority == 1 } // Средний (1)
        val high = pendingTasks.count { it.priority == 2 } // Высокий (2)

        val entries = ArrayList<BarEntry>()
        entries.add(BarEntry(0f, low.toFloat()))
        entries.add(BarEntry(1f, medium.toFloat()))
        entries.add(BarEntry(2f, high.toFloat()))

        val dataSet = BarDataSet(entries, "Приоритет").apply {
            colors = listOf(CHART_COLORS[0], CHART_COLORS[1], CHART_COLORS[3]) // Purple, Orange, Red
            valueTextColor = Color.BLACK
            valueTextSize = 12f
        }

        val data = BarData(dataSet)
        data.barWidth = 0.5f

        binding.barChartPriority.data = data

        val labels = listOf("Низкий", "Средний", "Высокий")
        binding.barChartPriority.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        binding.barChartPriority.xAxis.labelCount = entries.size

        binding.barChartPriority.animateY(900)
        binding.barChartPriority.invalidate()
    }

    // ... (displayWeeklyLineChart остается заглушкой)

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}