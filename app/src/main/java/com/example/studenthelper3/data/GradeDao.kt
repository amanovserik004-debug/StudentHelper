package com.example.studenthelper3.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GradeDao {

    // Вставка оценки. Возвращает ID
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(grade: Grade): Long

    // Обновление оценки
    @Query("UPDATE grades_table SET score = :score, weight = :weight, assignmentName = :name WHERE id = :id")
    suspend fun update(id: Int, score: Double, weight: Double, name: String)

    // Удаление оценки
    @Query("DELETE FROM grades_table WHERE id = :id")
    suspend fun delete(id: Int)

    // Получение всех оценок, сгруппированных по предмету, для расчета GPA
    @Query("SELECT * FROM grades_table ORDER BY date DESC")
    fun getAllGrades(): Flow<List<Grade>>

    // Получение всех оценок для конкретного предмета
    @Query("SELECT * FROM grades_table WHERE subjectId = :subjectId ORDER BY date DESC")
    fun getGradesForSubject(subjectId: Int): Flow<List<Grade>>
}