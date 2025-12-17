package com.example.studenthelper3.data

import kotlinx.coroutines.flow.Flow

class SubjectRepository(private val subjectDao: SubjectDao) {

    // Получаем список только АКТИВНЫХ предметов
    val allSubjects: Flow<List<Subject>> = subjectDao.getAllSubjects()

    // Получаем список только АРХИВНЫХ предметов
    val archivedSubjects: Flow<List<Subject>> = subjectDao.getArchivedSubjects()

    suspend fun insert(subject: Subject) {
        subjectDao.insert(subject)
    }

    // <<< ДОБАВЛЕНА ФУНКЦИЯ UPDATE
    suspend fun update(subject: Subject) {
        subjectDao.update(subject)
    }

    suspend fun delete(subject: Subject) {
        subjectDao.delete(subject)
    }

    suspend fun getSubject(id: Int): Subject? {
        return subjectDao.getSubject(id)
    }
}