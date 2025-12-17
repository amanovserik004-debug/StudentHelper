package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects_table")
data class Subject(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val teacherName: String,
    val roomLocation: String,
    val isArchived: Boolean = false // <<< ДОБАВЛЕНО ПОЛЕ ДЛЯ АРХИВАЦИИ
)