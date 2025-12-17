package com.example.studenthelper3.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.*
import kotlinx.coroutines.launch

class ExamTopicsViewModel(
    private val examTopicDao: ExamTopicDao,
    private val noteDao: NoteDao,
    private val subjectDao: SubjectDao
) : ViewModel() {

    // Извлекаем все предметы для выбора
    val allSubjects = subjectDao.getAllSubjects().asLiveData()

    /**
     * Возвращает Flow списка тем для конкретного предмета.
     */
    fun getTopicsForSubject(subjectId: Int) = examTopicDao.getTopicsForSubject(subjectId).asLiveData()

    /**
     * Извлекает конспект по ID.
     */
    // Используем функцию getNote(), которая теперь существует в NoteDao и возвращает Flow<Note>, и преобразуем в LiveData
    fun getNoteById(noteId: Int) = noteDao.getNote(noteId).asLiveData()

    /**
     * Вставка новой темы.
     */
    fun insertTopic(topic: ExamTopic) = viewModelScope.launch {
        examTopicDao.insert(topic)
    }

    /**
     * Обновление статуса темы.
     */
    fun updateTopic(topic: ExamTopic) = viewModelScope.launch {
        examTopicDao.update(topic)
    }

    /**
     * Удаление темы.
     */
    fun deleteTopic(topic: ExamTopic) = viewModelScope.launch {
        examTopicDao.delete(topic)
    }
}

/**
 * Фабрика для создания ExamTopicsViewModel.
 */
class ExamTopicsViewModelFactory(
    private val examTopicDao: ExamTopicDao,
    private val noteDao: NoteDao,
    private val subjectDao: SubjectDao
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExamTopicsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExamTopicsViewModel(examTopicDao, noteDao, subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}