package com.example.studenthelper3.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Update // <--- ДОБАВЛЕНА ФУНКЦИЯ UPDATE
    suspend fun update(note: Note)

    @Delete
    suspend fun delete(note: Note)

    // Получить все конспекты, отсортированные по дате создания
    @Query("SELECT * FROM notes_table ORDER BY createdAt DESC")
    fun getAllNotes(): Flow<List<Note>>

    // Получить конспекты по конкретному предмету
    @Query("SELECT * FROM notes_table WHERE subjectId = :subjectId ORDER BY createdAt DESC")
    fun getNotesBySubject(subjectId: Int): Flow<List<Note>>

    // Получить конспекты по предмету и категории (фильтр)
    @Query("SELECT * FROM notes_table WHERE subjectId = :subjectId AND category = :category ORDER BY createdAt DESC")
    fun getNotesBySubjectAndCategory(subjectId: Int, category: String): Flow<List<Note>>

    // Поиск по заголовку или URI
    @Query("SELECT * FROM notes_table WHERE title LIKE '%' || :query || '%' OR fileUri LIKE '%' || :query || '%' ORDER BY createdAt DESC")
    fun searchNotes(query: String): Flow<List<Note>>

    /**
     * НОВАЯ ФУНКЦИЯ: Получить один конспект по ID
     */
    @Query("SELECT * FROM notes_table WHERE id = :id")
    fun getNote(id: Int): Flow<Note>
}