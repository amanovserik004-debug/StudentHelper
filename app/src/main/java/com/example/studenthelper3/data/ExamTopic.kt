package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "exam_topics",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ExamTopic(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectId: Int,
    val title: String,
    val status: String,
    val relatedNoteId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val weekNumber: Int = 0 // <<< НОВОЕ ПОЛЕ
)