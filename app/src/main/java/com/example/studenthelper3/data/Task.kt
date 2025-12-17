// com/example/studenthelper3/data/Task.kt (ОБНОВЛЕННЫЙ)

package com.example.studenthelper3.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey

@Entity(
    tableName = "tasks_table",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Task(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val subjectId: Int,
    val title: String, // Название/Заголовок задания
    val taskTypeIndex: Int = 0, // НОВОЕ: Индекс типа задания из массива strings.xml/task_types_full
    val description: String?,
    val dueDate: String,
    val priority: Int = 0,
    val isCompleted: Boolean = false,
    val completionDate: String? = null,
    val notificationOffsetDays: Int = 1,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val weekNumber: Int = 0,
    val attachedFileUri: String? = null,
    val attachedFileType: String? = null
)