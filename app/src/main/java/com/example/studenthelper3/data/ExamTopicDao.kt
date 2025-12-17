package com.example.studenthelper3.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamTopicDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(topic: ExamTopic)

    @Update
    suspend fun update(topic: ExamTopic)

    @Delete
    suspend fun delete(topic: ExamTopic)

    @Query("SELECT * FROM exam_topics WHERE subjectId = :subjectId ORDER BY id ASC")
    fun getTopicsForSubject(subjectId: Int): Flow<List<ExamTopic>>

    @Query("SELECT * FROM exam_topics WHERE id = :id")
    fun getTopic(id: Int): Flow<ExamTopic>

    @Query("SELECT * FROM exam_topics ORDER BY id ASC")
    fun getAllTopics(): Flow<List<ExamTopic>>

}