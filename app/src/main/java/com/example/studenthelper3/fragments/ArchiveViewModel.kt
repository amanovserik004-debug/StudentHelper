package com.example.studenthelper3.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.data.SubjectDao
import kotlinx.coroutines.launch

class ArchiveViewModel(private val subjectDao: SubjectDao) : ViewModel() {

    // Получаем только архивные предметы
    val archivedSubjects = subjectDao.getArchivedSubjects().asLiveData()

    // Функция для восстановления предмета
    fun restoreSubject(subject: Subject) = viewModelScope.launch {
        // Устанавливаем isArchived = false
        val restoredSubject = subject.copy(isArchived = false)
        subjectDao.update(restoredSubject)
    }

    // Функция для полного удаления предмета
    fun deleteSubject(subject: Subject) = viewModelScope.launch {
        subjectDao.delete(subject)
    }
}

class ArchiveViewModelFactory(private val subjectDao: SubjectDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ArchiveViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ArchiveViewModel(subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}