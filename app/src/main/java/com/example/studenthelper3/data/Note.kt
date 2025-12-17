package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    tableName = "notes_table",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE // Удаление предмета удаляет все его конспекты
        )
    ]
)
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectId: Int,
    val title: String,
    val category: String, // Категория: "Лекция", "Практика", "Лаба" (для фильтров)
    val fileUri: String,  // Строка для хранения URI файла (PDF, Фото) или текста заметки
    val noteType: String, // Тип: "FILE", "TEXT", "PHOTO" (для разного отображения)
    val createdAt: Long = System.currentTimeMillis() // Время создания для сортировки
)