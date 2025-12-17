package com.example.studenthelper3.data

import androidx.room.Dao
import androidx.room.Delete // Импорт для удаления
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lesson: Lesson)

    // НОВОЕ: Метод для удаления
    @Delete
    suspend fun delete(lesson: Lesson)

    // Получить все уроки, отсортированные по дню недели и времени
    @Query("SELECT * FROM lessons_table ORDER BY dayOfWeek ASC, startTime ASC")
    fun getAllLessons(): Flow<List<Lesson>>

    // Получить уроки для конкретного дня недели
    @Query("SELECT * FROM lessons_table WHERE dayOfWeek = :day ORDER BY startTime ASC")
    fun getLessonsByDay(day: Int): Flow<List<Lesson>>
}