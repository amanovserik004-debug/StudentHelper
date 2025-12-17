package com.example.studenthelper3.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.ExamTopic
import com.example.studenthelper3.data.Note
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.DialogAddExamTopicBinding
import com.example.studenthelper3.databinding.FragmentExamTopicsBinding
import kotlinx.coroutines.launch
import java.net.URI
import androidx.core.content.FileProvider
import java.io.File // *** ДОБАВЛЕН НЕОБХОДИМЫЙ ИМПОРТ ***
import androidx.lifecycle.asLiveData // *** ДОБАВЛЕН НЕОБХОДИМЫЙ ИМПОРТ ***

class ExamTopicsFragment : Fragment() {

    private var _binding: FragmentExamTopicsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExamTopicsViewModel by viewModels {
        val application = activity?.application as StudentApplication
        ExamTopicsViewModelFactory(
            application.database.examTopicDao(),
            application.database.noteDao(),
            application.database.subjectDao()
        )
    }

    private lateinit var adapter: ExamTopicAdapter
    private var allSubjects: List<Subject> = emptyList()
    private var selectedSubjectId: Int? = null
    private val TOPIC_STATUSES = arrayOf("Не изучено", "В процессе", "Готово")
    private var allNotes: List<Note> = emptyList() // Для быстрого поиска конспектов

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExamTopicsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Инициализация адаптера
        adapter = ExamTopicAdapter(::onTopicStatusClicked, ::onNoteClicked, ::onTopicDelete, ::getNoteTitleById)
        binding.recyclerViewExamTopics.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewExamTopics.adapter = adapter

        setupObservers()
        setupListeners()
    }

    private fun setupObservers() {
        // Наблюдатель за всеми предметами для заполнения Spinner
        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            allSubjects = subjects
            val subjectNames = subjects.map { it.name }.toMutableList()

            if (subjectNames.isEmpty()) {
                subjectNames.add("Нет доступных предметов")
            }

            binding.spinnerExamSubject.adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_dropdown_item,
                subjectNames
            )

            // Если есть предметы, выбираем первый и начинаем наблюдение за его темами
            if (subjects.isNotEmpty()) {
                selectedSubjectId = subjects.first().id
                observeTopics(selectedSubjectId!!)
            } else {
                adapter.submitList(emptyList())
            }
        }

        // Наблюдатель за всеми конспектами (для привязки в диалоге).
        // Используем asLiveData() из Flow
        (activity?.application as StudentApplication).database.noteDao().getAllNotes().asLiveData().observe(viewLifecycleOwner) { notes ->
            allNotes = notes
        }
    }

    private fun setupListeners() {
        // Обработчик выбора предмета в Spinner
        binding.spinnerExamSubject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedSubject = allSubjects.getOrNull(position)
                selectedSubjectId = selectedSubject?.id
                if (selectedSubjectId != null) {
                    observeTopics(selectedSubjectId!!)
                } else {
                    adapter.submitList(emptyList())
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.fabAddExamTopic.setOnClickListener {
            showAddTopicDialog()
        }
    }

    private fun observeTopics(subjectId: Int) {
        viewModel.getTopicsForSubject(subjectId).observe(viewLifecycleOwner) { topics ->
            adapter.submitList(topics)
        }
    }

    private fun getNoteTitleById(noteId: Int?): String? {
        if (noteId == null) return null
        return allNotes.find { it.id == noteId }?.title
    }

    // --- Обработчики действий RecyclerView ---

    private fun onTopicStatusClicked(topic: ExamTopic) {
        // Переключение статуса: Не изучено -> В процессе -> Готово -> Не изучено
        val currentIndex = TOPIC_STATUSES.indexOf(topic.status)
        val nextIndex = (currentIndex + 1) % TOPIC_STATUSES.size
        val newStatus = TOPIC_STATUSES[nextIndex]

        val updatedTopic = topic.copy(status = newStatus)
        viewModel.updateTopic(updatedTopic)
        Toast.makeText(context, "Статус '${topic.title}' изменен на $newStatus", Toast.LENGTH_SHORT).show()
    }

    private fun onTopicDelete(topic: ExamTopic) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удалить Тему")
            .setMessage("Вы уверены, что хотите удалить тему '${topic.title}'?")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteTopic(topic)
                Toast.makeText(context, "Тема удалена.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun onNoteClicked(tempNote: Note) {
        // 1. Находим реальный конспект по ID
        val note = allNotes.find { it.id == tempNote.id }

        if (note == null || note.fileUri.isNullOrEmpty()) {
            Toast.makeText(context, "Конспект не найден или не имеет файла.", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Реализуем логику открытия файла (как в NotesFragment)
        try {
            val file = File(URI(note.fileUri))
            if (!file.exists()) {
                Toast.makeText(context, "Ошибка: Файл конспекта не найден.", Toast.LENGTH_LONG).show()
                return
            }

            val mimeType = when (note.noteType) {
                "PDF" -> "application/pdf"
                "PHOTO" -> "image/*"
                else -> "*/*"
            }

            val fileUri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                file
            )

            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Ошибка открытия файла: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // --- Диалог добавления темы ---

    private fun showAddTopicDialog() {
        if (selectedSubjectId == null) {
            Toast.makeText(context, "Сначала выберите предмет.", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBinding = DialogAddExamTopicBinding.inflate(LayoutInflater.from(context))
        var selectedNoteId: Int? = null

        // Настройка Spinner статуса
        dialogBinding.spinnerTopicStatus.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            TOPIC_STATUSES
        )

        // Обработчик выбора конспекта (сложный диалог, требует отдельного макета)
        dialogBinding.buttonSelectNote.setOnClickListener {
            showNoteSelectionDialog { noteId, noteTitle ->
                selectedNoteId = noteId
                dialogBinding.textViewSelectedNote.text = noteTitle ?: "Конспект не привязан"
            }
        }

        // Устанавливаем начальный текст, если пользователь отменит выбор
        dialogBinding.textViewSelectedNote.text = "Конспект не привязан"


        AlertDialog.Builder(requireContext())
            .setTitle("Добавить Тему для Подготовки")
            .setView(dialogBinding.root)
            .setPositiveButton("Сохранить") { _, _ ->
                val title = dialogBinding.editTextTopicTitle.text.toString().trim()
                val status = dialogBinding.spinnerTopicStatus.selectedItem.toString()

                if (title.isEmpty()) {
                    Toast.makeText(context, "Введите название темы.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val newTopic = ExamTopic(
                    subjectId = selectedSubjectId!!,
                    title = title,
                    status = status,
                    relatedNoteId = selectedNoteId
                )
                viewModel.insertTopic(newTopic)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // --- Диалог выбора конспекта ---

    private fun showNoteSelectionDialog(onNoteSelected: (Int?, String?) -> Unit) {
        val notesForSubject = allNotes.filter { it.subjectId == selectedSubjectId }

        if (notesForSubject.isEmpty()) {
            Toast.makeText(context, "Нет конспектов для этого предмета.", Toast.LENGTH_SHORT).show()
            return
        }

        val noteTitles = notesForSubject.map { "${it.title} (${it.noteType})" }.toTypedArray()
        var selectedIndex = -1

        AlertDialog.Builder(requireContext())
            .setTitle("Привязать Конспект")
            .setSingleChoiceItems(noteTitles, -1) { _, which ->
                selectedIndex = which
            }
            .setPositiveButton("Выбрать") { _, _ ->
                if (selectedIndex != -1) {
                    val selectedNote = notesForSubject[selectedIndex]
                    onNoteSelected(selectedNote.id, noteTitles[selectedIndex])
                } else {
                    onNoteSelected(null, null) // Отправляем null, если ничего не выбрано
                }
            }
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Очистить") { _, _ ->
                onNoteSelected(null, null) // Очищаем выбор
            }
            .show()
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}