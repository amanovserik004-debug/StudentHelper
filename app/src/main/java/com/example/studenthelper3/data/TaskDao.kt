package com.example.studenthelper3.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    // !!! НОВЫЙ МЕТОД: Получение задачи по ID !!!
    @Query("SELECT * FROM tasks_table WHERE id = :taskId")
    fun getTaskById(taskId: Int): Flow<Task?> // Возвращаем Flow<Task?>, так как задача может быть не найдена

    // Получить все задания, сначала невыполненные, отсортированные по дедлайну и приоритету
    @Query("SELECT * FROM tasks_table ORDER BY isCompleted ASC, dueDate ASC, priority DESC")
    fun getAllTasks(): Flow<List<Task>>

    // Добавляем метод для удаления
    @Query("DELETE FROM tasks_table WHERE id = :taskId")
    suspend fun delete(taskId: Int)

    // НОВЫЕ МЕТОДЫ ДЛЯ СТАТИСТИКИ:

    // Получить ВСЕ задачи (завершенные и незавершенные) для общей статистики
    @Query("SELECT * FROM tasks_table ORDER BY dueDate ASC")
    fun getAllTasksForStats(): Flow<List<Task>>

    // Получить только завершенные задачи для статистики
    @Query("SELECT * FROM tasks_table WHERE isCompleted = 1 ORDER BY completionDate DESC")
    fun getCompletedTasks(): Flow<List<Task>>

    // Получить количество выполненных задач за определенный период (например, месяц/неделю)
    @Query("SELECT COUNT(id) FROM tasks_table WHERE isCompleted = 1 AND completionDate BETWEEN :startDate AND :endDate")
    suspend fun countCompletedTasksInPeriod(startDate: String, endDate: String): Int

    // Обновить статус задачи и дату завершения (поскольку update(task) используется в ViewModel, этот метод пока не нужен, но оставляем его, если он был)
    @Query("UPDATE tasks_table SET isCompleted = :isCompleted, completionDate = :completionDate WHERE id = :taskId")
    suspend fun updateTaskCompletion(taskId: Int, isCompleted: Boolean, completionDate: String?)
}