package com.example.studenthelper3.fragments

import com.example.studenthelper3.data.Grade

/**
 * Класс-помощник для объединения объекта Grade с названием Subject.
 * Вынесен в отдельный файл для избежания конфликтов имен и упрощения адаптера.
 */
data class GradeWithSubject(
    val grade: Grade,
    val subjectName: String
)