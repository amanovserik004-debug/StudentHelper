package com.example.studenthelper3

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.studenthelper3.data.*
import com.example.studenthelper3.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val chatHistory = mutableListOf<ChatMessage>()

    // API Ключ Cohere
    private val COHERE_API_KEY = "xM0qnN2Y97DboeYasld6OVRnHyCr0SNFcWNGMevF"

    private val cohereApi: CohereApi by lazy {
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://api.cohere.ai/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CohereApi::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Настройка Navigation Component
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        binding.navView.setupWithNavController(navController)

        // Инициализация кнопки ИИ
        setupDraggableFab()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupDraggableFab() {
        val fab = binding.fabAiAssistant
        fab.setOnTouchListener(object : View.OnTouchListener {
            private var dX = 0f
            private var dY = 0f
            private var lastAction = 0
            private var startClickTime = 0L

            override fun onTouch(view: View, event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        dX = view.x - event.rawX
                        dY = view.y - event.rawY
                        lastAction = MotionEvent.ACTION_DOWN
                        startClickTime = System.currentTimeMillis()
                    }
                    MotionEvent.ACTION_MOVE -> {
                        // Ограничиваем перемещение, чтобы кнопка не улетала за экран
                        view.y = event.rawY + dY
                        view.x = event.rawX + dX
                        lastAction = MotionEvent.ACTION_MOVE
                    }
                    MotionEvent.ACTION_UP -> {
                        val clickDuration = System.currentTimeMillis() - startClickTime
                        // Если перемещения почти не было и нажатие было коротким — это клик
                        if (clickDuration < 200 && lastAction == MotionEvent.ACTION_DOWN) {
                            showChatDialog()
                        }
                    }
                }
                return true
            }
        })
    }

    private fun showChatDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_ai_chat, null)
        val chatContainer = dialogView.findViewById<TextView>(R.id.tv_chat_history)
        val inputField = dialogView.findViewById<EditText>(R.id.et_user_input)

        updateChatDisplay(chatContainer)

        AlertDialog.Builder(this)
            .setTitle("AI Ассистент (Доступ к БД)")
            .setView(dialogView)
            .setPositiveButton("Отправить", null)
            .setNegativeButton("Закрыть", null)
            .create().apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val message = inputField.text.toString()
                        if (message.isNotBlank()) {
                            inputField.text.clear()
                            askAi(message, chatContainer)
                        }
                    }
                }
                show()
            }
    }

    private fun askAi(userMessage: String, display: TextView) {
        chatHistory.add(ChatMessage("USER", userMessage))
        updateChatDisplay(display)

        lifecycleScope.launch {
            try {
                val db = StudentDatabase.getDatabase(this@MainActivity)

                // Безопасный сбор данных (если таблицы пусты, будет выведено "Нет данных")
                val subjects = db.subjectDao().getAllSubjects().first().let { list ->
                    if (list.isEmpty()) "Нет данных" else list.joinToString("; ") { "${it.name} (каб. ${it.roomLocation})" }
                }
                val tasks = db.taskDao().getAllTasks().first().let { list ->
                    if (list.isEmpty()) "Нет текущих задач" else list.joinToString("; ") { "${it.title} до ${it.dueDate}" }
                }
                val grades = db.gradeDao().getAllGrades().first().let { list ->
                    if (list.isEmpty()) "Оценок пока нет" else list.joinToString("; ") { "${it.assignmentName}: ${it.score}" }
                }
                val lessons = db.lessonDao().getAllLessons().first().let { list ->
                    if (list.isEmpty()) "Расписание пустое" else list.joinToString("; ") { "${it.dayOfWeek} ${it.startTime} (${it.lessonType})" }
                }
                val notes = db.noteDao().getAllNotes().first().let { list ->
                    if (list.isEmpty()) "Заметок нет" else list.joinToString("; ") { it.title }
                }
                val examTopics = db.examTopicDao().getAllTopics().first().let { list ->
                    if (list.isEmpty()) "Темы экзаменов не добавлены" else list.joinToString("; ") { "${it.title} - ${it.status}" }
                }
                val credentials = db.credentialsDao().getAllCredentials().first().let { list ->
                    if (list.isEmpty()) "Пароли не сохранены" else list.joinToString("; ") { it.name }
                }

                val fullContext = """
                    Ты — персональный ИИ-помощник студента. Твои ответы должны быть короткими и полезными.
                    
                    АКТУАЛЬНЫЕ ДАННЫЕ ИЗ БАЗЫ:
                    - Предметы: $subjects
                    - Задачи: $tasks
                    - Оценки: $grades
                    - Расписание: $lessons
                    - Заметки: $notes
                    - Экзамены: $examTopics
                    - Аккаунты: $credentials
                    
                    Инструкция: Отвечай на вопросы, опираясь на эти данные. Если данных нет, предложи их добавить.
                """.trimIndent()

                val response = cohereApi.chat(
                    "Bearer $COHERE_API_KEY",
                    CohereRequest(
                        message = userMessage,
                        chat_history = chatHistory.dropLast(1),
                        preamble = fullContext
                    )
                )

                chatHistory.add(ChatMessage("CHATBOT", response.text))
                updateChatDisplay(display)

            } catch (e: Exception) {
                chatHistory.add(ChatMessage("CHATBOT", "Ошибка соединения: ${e.localizedMessage}"))
                updateChatDisplay(display)
            }
        }
    }

    private fun updateChatDisplay(display: TextView) {
        val text = chatHistory.joinToString("\n\n") {
            if (it.role == "USER") "👤 Вы: ${it.message}" else "🤖 ИИ: ${it.message}"
        }
        display.text = text
    }
}