package com.example.studenthelper3.fragments

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.data.SubjectDao
import com.example.studenthelper3.data.SubjectRepository
import kotlinx.coroutines.launch

// ViewModel теперь принимает SubjectRepository
class CurriculumViewModel(private val repository: SubjectRepository) : ViewModel() {

    // Списко активных предметов.
    val allSubjects: LiveData<List<Subject>> = repository.allSubjects.asLiveData()

    // Функция добавления
    fun insert(subject: Subject) = viewModelScope.launch {
        repository.insert(subject)
    }

    // Функция обновления (для редактирования и изменения isArchived)
    fun update(subject: Subject) = viewModelScope.launch {
        repository.update(subject)
    }

    // НОВАЯ ФУНКЦИЯ: Удаление предмета
    fun delete(subject: Subject) = viewModelScope.launch {
        repository.delete(subject)
    }

    // НОВАЯ ФУНКЦИЯ: Переключение статуса архивации
    fun archiveOrRestore(subject: Subject, archive: Boolean) {
        val updatedSubject = subject.copy(isArchived = archive)
        update(updatedSubject)
    }
}

// CurriculumViewModelFactory (БЕЗ ИЗМЕНЕНИЙ - остаётся как у вас)
class CurriculumViewModelFactory(private val subjectDao: SubjectDao) : ViewModelProvider.Factory {

    private val repository: SubjectRepository = SubjectRepository(subjectDao)

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CurriculumViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CurriculumViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}