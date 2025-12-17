package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lessons_table")
data class Lesson(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectId: Int,             // ID предмета, к которому привязан урок
    val lessonType: String,         // Тип: Лекция, Практика, Лабораторная
    val dayOfWeek: Int,             // День недели (1=Пн, 2=Вт, и т.д.)
    val startTime: String,          // Время начала (например, "10:00")
    val endTime: String,            // НОВОЕ: Время окончания
    val durationMinutes: Int,       // Длительность занятия в минутах (рассчитывается из startTime и endTime)
    val roomLocation: String?,      // Кабинет (может быть null)
    val recurrence: String = "Weekly", // Повторяемость: Weekly
    // НОВЫЕ ПОЛЯ
    val course: Int?,               // Курс (например, 2)
    val semester: Int?              // Семестр (например, 3)
)