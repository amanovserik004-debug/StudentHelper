package com.example.studenthelper3.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Lesson
import com.example.studenthelper3.data.LessonDao
import com.example.studenthelper3.data.SubjectDao
import kotlinx.coroutines.launch

class PlannerViewModel(
    private val lessonDao: LessonDao,
    private val subjectDao: SubjectDao
) : ViewModel() {

    // 1. Получаем все предметы для выпадающего списка
    val allSubjects = subjectDao.getAllSubjects().asLiveData()

    // 2. Получаем всё расписание
    val allLessons = lessonDao.getAllLessons().asLiveData()

    // 3. Функция добавления занятия в базу
    fun insertLesson(lesson: Lesson) = viewModelScope.launch {
        lessonDao.insert(lesson)
    }

    // НОВАЯ ФУНКЦИЯ: Удаление занятия
    fun deleteLesson(lesson: Lesson) = viewModelScope.launch {
        lessonDao.delete(lesson)
    }
}

// PlannerViewModelFactory (БЕЗ ИЗМЕНЕНИЙ)
class PlannerViewModelFactory(
    private val lessonDao: LessonDao,
    private val subjectDao: SubjectDao
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PlannerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PlannerViewModel(lessonDao, subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}