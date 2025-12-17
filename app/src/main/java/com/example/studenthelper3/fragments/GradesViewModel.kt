package com.example.studenthelper3.fragments

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Grade
import com.example.studenthelper3.data.GradeDao
import com.example.studenthelper3.data.SubjectDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class GradesViewModel(
    private val gradeDao: GradeDao,
    private val subjectDao: SubjectDao
) : ViewModel() {

    // 1. Управление фильтром (НОВОЕ)
    private val _selectedSubjectId = MutableStateFlow<Int?>(null)
    val selectedSubjectId: StateFlow<Int?> = _selectedSubjectId

    // 2. Список всех предметов
    val allSubjects = subjectDao.getAllSubjects().asLiveData()

    // 3. Комбинированный LiveData для отображения отфильтрованных оценок (ИЗМЕНЕНИЕ)
    val filteredGradesWithSubjects: LiveData<List<GradeWithSubject>> =
        _selectedSubjectId.flatMapLatest { subjectId ->
            val gradesFlow = if (subjectId == null) {
                // Если выбран "Все предметы"
                gradeDao.getAllGrades()
            } else {
                // Если выбран конкретный предмет
                gradeDao.getGradesForSubject(subjectId)
            }

            gradesFlow.combine(subjectDao.getAllSubjects()) { grades, subjects ->
                val subjectMap = subjects.associateBy { it.id }
                grades.map { grade ->
                    GradeWithSubject(
                        grade = grade,
                        subjectName = subjectMap[grade.subjectId]?.name ?: "Неизвестный предмет"
                    )
                }
            }
        }.asLiveData()

    // Функция для установки выбранного предмета
    fun setSelectedSubjectId(id: Int?) {
        _selectedSubjectId.value = id
    }

    // --- CRUD операции ---
    fun insertGrade(grade: Grade, onGradeInserted: (Long) -> Unit = {}) = viewModelScope.launch {
        val newId = gradeDao.insert(grade)
        onGradeInserted(newId)
    }

    fun deleteGrade(gradeId: Int) = viewModelScope.launch {
        gradeDao.delete(gradeId)
    }
    // ----------------------


    // --- Расчеты ---

    /**
     * Рассчитывает средний балл (в процентах, 0-100) по всем предметам,
     * исключая экзамены (typeIndex = 8), для отображения текущей успеваемости.
     */
    fun calculatePlatonusSubjectScores(grades: List<Grade>): Map<Int, Double> {
        if (grades.isEmpty()) return emptyMap()

        val subjectScores = mutableMapOf<Int, Double>()
        val gradesBySubject = grades.groupBy { it.subjectId }
        val EXAM_TYPE_INDEX = 8 // Индекс 8 для "Экзамен"

        for ((subjectId, subjectGrades) in gradesBySubject) {
            var totalScoreTimesWeight = 0.0
            var totalWeight = 0.0

            // Расчет только по рейтинговым событиям (исключаем финальный Экзамен)
            for (grade in subjectGrades.filter { it.typeIndex != EXAM_TYPE_INDEX }) {
                val effectiveWeight = if (grade.weight > 0.0) grade.weight else 1.0

                totalScoreTimesWeight += grade.score * effectiveWeight
                totalWeight += effectiveWeight
            }

            val currentScore = if (totalWeight > 0) totalScoreTimesWeight / totalWeight else 0.0
            subjectScores[subjectId] = currentScore
        }

        return subjectScores
    }

    /**
     * Расчет итоговой оценки по формуле: Итог = (РК1 * 0.30) + (РК2 * 0.30) + (Экз * 0.40)
     */
    fun calculateSubjectFinalScore(grades: List<Grade>): Double {
        if (grades.isEmpty()) return 0.0

        // **ВАЖНО:** Проверьте индексы в R.array.grade_assignment_types
        val RK_TYPE_INDEX = 6 // Предполагаем, что 6 = "РК (Рубежный контроль)"
        val EXAM_TYPE_INDEX = 8 // Индекс 8 = "Экзамен"

        val rkGrades = grades.filter { it.typeIndex == RK_TYPE_INDEX }
        val examGrades = grades.filter { it.typeIndex == EXAM_TYPE_INDEX }

        // Упрощенная логика: берем два первых найденных РК
        val rkScores = rkGrades.map { it.score }

        val rk1Score: Double
        val rk2Score: Double

        if (rkScores.size >= 2) {
            rk1Score = rkScores[0]
            rk2Score = rkScores[1]
        } else if (rkScores.size == 1) {
            rk1Score = rkScores[0]
            rk2Score = 0.0 // Если нет РК2
        } else {
            rk1Score = 0.0
            rk2Score = 0.0
        }

        // Находим оценку за Экзамен (первую, если их несколько)
        val examScore = examGrades.firstOrNull()?.score ?: 0.0

        // Применяем формулу
        val finalScore = (rk1Score * 0.30) + (rk2Score * 0.30) + (examScore * 0.40)

        return finalScore.coerceAtMost(100.0)
    }
}

// ФАБРИКА ДОБАВЛЕНА: (Решает Unresolved reference 'GradesViewModelFactory')
class GradesViewModelFactory(
    private val gradeDao: GradeDao,
    private val subjectDao: SubjectDao
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GradesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GradesViewModel(gradeDao, subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}