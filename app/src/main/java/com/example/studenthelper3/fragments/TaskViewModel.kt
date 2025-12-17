package com.example.studenthelper3.fragments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.data.TaskDao
import com.example.studenthelper3.data.SubjectDao
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.studenthelper3.data.Subject
import androidx.lifecycle.LiveData // Убедимся, что LiveData импортирована

class TaskViewModel(
    private val taskDao: TaskDao,
    private val subjectDao: SubjectDao
) : ViewModel() {

    // Получаем список всех предметов
    private val subjectsFlow = subjectDao.getAllSubjects()
    val allSubjects = subjectsFlow.asLiveData()

    // LiveData, содержащая Map<Int, Subject> для быстрого доступа по ID
    val subjectMap = subjectsFlow.map { subjects ->
        subjects.associateBy { it.id }
    }.asLiveData()


    // Получаем список всех заданий
    val allTasks = taskDao.getAllTasks().asLiveData()

    // Получаем все завершенные задачи для статистики
    val allCompletedTasks = taskDao.getCompletedTasks().asLiveData()

    // !!! ИСПРАВЛЕНИЕ: Теперь getTaskById существует в DAO и возвращает LiveData<Task?> !!!
    fun getTaskById(taskId: Int): LiveData<Task?> {
        // Явно указываем возвращаемый тип LiveData<Task?>
        return taskDao.getTaskById(taskId).asLiveData(viewModelScope.coroutineContext)
    }


    // Функция добавления задания (возвращает ID)
    fun insertTask(task: Task, onTaskInserted: (Long) -> Unit) = viewModelScope.launch {
        val newId = taskDao.insert(task)
        onTaskInserted(newId)
    }

    // Функция обновления задания (используется для редактирования)
    fun updateTask(task: Task) = viewModelScope.launch {
        taskDao.update(task)
    }

    // Обновление статуса с фиксацией даты завершения
    fun updateTaskCompletion(task: Task, isCompleted: Boolean) = viewModelScope.launch {
        val dateString: String? = if (isCompleted) {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        } else {
            null
        }
        // Используем taskDao.update(task.copy(...))
        taskDao.update(task.copy(isCompleted = isCompleted, completionDate = dateString))
    }

    // Функция удаления
    fun deleteTask(task: Task) = viewModelScope.launch {
        taskDao.delete(task.id)
    }
}

// Специальный класс для создания ViewModel с двумя DAO
class TaskViewModelFactory(
    private val taskDao: TaskDao,
    private val subjectDao: SubjectDao
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TaskViewModel(taskDao, subjectDao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}