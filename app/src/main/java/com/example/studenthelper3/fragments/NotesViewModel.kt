package com.example.studenthelper3.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Note
import com.example.studenthelper3.data.NoteDao
import com.example.studenthelper3.data.SubjectDao
import kotlinx.coroutines.launch

class NotesViewModel(
    private val noteDao: NoteDao,
    private val subjectDao: SubjectDao
) : ViewModel() {

    // Получаем список всех предметов для выпадающего списка
    val allSubjects = subjectDao.getAllSubjects().asLiveData()

    // Получаем список всех конспектов, отсортированных по дате создания
    val allNotes = noteDao.getAllNotes().asLiveData()

    // Функция для вставки нового конспекта
    fun insertNote(note: Note) = viewModelScope.launch {
        noteDao.insert(note)
    }

    // Функция для обновления существующего конспекта
    fun updateNote(note: Note) = viewModelScope.launch {
        noteDao.update(note)
    }

    // Функция для удаления конспекта
    fun deleteNote(note: Note) = viewModelScope.launch {
        noteDao.delete(note)
    }

    // Функция быстрого поиска (сортировка и фильтрация будет в самом фрагменте)
    fun searchNotes(query: String) = noteDao.searchNotes(query).asLiveData()

    // В будущем тут будут функции для фильтрации по предмету и категории
}

// Фабрика для создания ViewModel
class NotesViewModelFactory(
    private val noteDao: NoteDao,
    private val subjectDao: SubjectDao
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NotesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NotesViewModel(noteDao, subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}