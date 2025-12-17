package com.example.studenthelper3.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update // <<< ИМПОРТ ПРИСУТСТВУЕТ
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(subject: Subject)

    // <<< ФУНКЦИЯ UPDATE ПРИСУТСТВУЕТ
    @Update
    suspend fun update(subject: Subject)

    @Delete
    suspend fun delete(subject: Subject)

    // Получить ВСЕ АКТИВНЫЕ предметы
    @Query("SELECT * FROM subjects_table WHERE isArchived = 0 ORDER BY name ASC")
    fun getAllSubjects(): Flow<List<Subject>>

    // Получить ВСЕ АРХИВНЫЕ предметы
    @Query("SELECT * FROM subjects_table WHERE isArchived = 1 ORDER BY name ASC")
    fun getArchivedSubjects(): Flow<List<Subject>>

    // Получить один предмет по ID
    @Query("SELECT * FROM subjects_table WHERE id = :id")
    suspend fun getSubject(id: Int): Subject?
}