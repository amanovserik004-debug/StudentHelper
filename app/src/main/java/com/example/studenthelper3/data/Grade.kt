package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

// Старый enum class GradeType удален, используем Int index (typeIndex)

@Entity(
    tableName = "grades_table",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Grade(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectId: Int,
    val assignmentName: String,
    val score: Double,
    val weight: Double,
    val date: String,
    val typeIndex: Int = 9, // ИЗМЕНЕНИЕ: Индекс в массиве R.array.grade_assignment_types. 9 = "Прочее"
    val weekNumber: Int = 0
)