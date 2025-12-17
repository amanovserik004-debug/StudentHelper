package com.example.studenthelper3.fragments

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Note
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.DialogAddNoteBinding
import com.example.studenthelper3.databinding.FragmentNotesBinding
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URI
import java.util.concurrent.Executors

class NotesFragment : Fragment() {
    private var _binding: FragmentNotesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NotesViewModel by viewModels {
        val application = activity?.application as StudentApplication
        NotesViewModelFactory(application.database.noteDao(), application.database.subjectDao())
    }

    private lateinit var subjectMap: Map<Int, Subject>
    private lateinit var adapter: NoteAdapter

    // Переменные для диалога (общие для добавления и редактирования)
    private var selectedSubjectId: Int? = null
    private var selectedNoteUri: String? = null
    private var selectedNoteType: String? = null
    private var fileDisplayName: String = ""
    private var fileNameTextView: TextView? = null

    private val CATEGORIES = listOf("Лекция", "Практика", "Лаба", "Прочее")

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result: ActivityResult ->
        fileNameTextView?.let { textView ->
            handleFilePickerResult(result, textView)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()

        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            subjectMap = subjects.associateBy { it.id }
            // Инициализируем адаптер с обработчиками
            adapter = NoteAdapter(
                subjectMap,
                ::onNoteClicked,
                ::onNoteLongClicked // Добавлен обработчик долгого нажатия
            )
            binding.recyclerViewNotes.adapter = adapter

            viewModel.allNotes.observe(viewLifecycleOwner) { notes ->
                adapter.submitList(notes)
            }
        }

        binding.fabAddNote.setOnClickListener {
            showAddNoteDialog()
        }
        // TODO: Добавить логику поиска по editTextSearchNotes
    }

    private fun setupRecyclerView() {
        // Инициализируем адаптер с заглушками
        adapter = NoteAdapter(emptyMap(), {}, {})
        binding.recyclerViewNotes.layoutManager = LinearLayoutManager(context)
        binding.recyclerViewNotes.adapter = adapter
    }

    // --- ОБРАБОТЧИКИ КЛИКОВ И ДОЛГОГО НАЖАТИЯ ---

    private fun onNoteClicked(note: Note) {
        // Логика открытия файла/конспекта (как в оригинале)
        val localFileUriString = note.fileUri
        if (localFileUriString.isEmpty()) {
            Toast.makeText(context, "Конспект не привязан к файлу.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val file = File(URI(localFileUriString))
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
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(fileUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Ошибка открытия файла: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun onNoteLongClicked(note: Note) {
        showNoteContextMenu(note)
    }

    // --- КОНТЕКСТНОЕ МЕНЮ ---

    private fun showNoteContextMenu(note: Note) {
        val options = arrayOf("Редактировать", "Удалить")
        AlertDialog.Builder(requireContext())
            .setTitle("Действие с конспектом: ${note.title}")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showAddNoteDialog(noteToEdit = note) // Редактировать
                    1 -> confirmDeleteNote(note) // Удалить
                }
            }
            .show()
    }

    private fun confirmDeleteNote(note: Note) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удаление конспекта")
            .setMessage("Вы уверены, что хотите удалить конспект '${note.title}'? Связанный файл также будет удален.")
            .setPositiveButton("Удалить") { _, _ ->
                deleteNote(note)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun deleteNote(note: Note) {
        // 1. Удаление файла из внутренней памяти
        try {
            if (note.fileUri.isNotEmpty()) {
                // Используем try-catch, так как URI может быть не в формате 'file:'
                val fileToDelete = File(URI(note.fileUri))
                if (fileToDelete.exists()) {
                    fileToDelete.delete()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Ошибка при удалении файла: ${e.message}", Toast.LENGTH_SHORT).show()
        }
        // 2. Удаление записи из БД
        viewModel.deleteNote(note)
        Toast.makeText(context, "Конспект '${note.title}' удален.", Toast.LENGTH_SHORT).show()
    }

    // --- ДИАЛОГ ДОБАВЛЕНИЯ/РЕДАКТИРОВАНИЯ ---

    private fun showAddNoteDialog(noteToEdit: Note? = null) {
        if (!::subjectMap.isInitialized || subjectMap.isEmpty()) {
            Toast.makeText(context, "Сначала добавьте предмет!", Toast.LENGTH_LONG).show()
            return
        }

        val dialogBinding = DialogAddNoteBinding.inflate(LayoutInflater.from(context))
        fileNameTextView = dialogBinding.textViewFileName

        val isEditMode = noteToEdit != null
        val title = if (isEditMode) "Редактировать Конспект" else "Добавить Конспект"

        // Сброс или инициализация переменных диалога
        selectedNoteUri = noteToEdit?.fileUri
        selectedNoteType = noteToEdit?.noteType
        fileDisplayName = "" // Будет пересчитано в режиме редактирования

        // Настраиваем Spinner для предметов
        val subjectNames = subjectMap.values.map { it.name }
        dialogBinding.spinnerNoteSubject.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            subjectNames
        )

        // Настраиваем Spinner для категорий
        dialogBinding.spinnerNoteCategory.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            CATEGORIES
        )

        if (isEditMode && noteToEdit != null) {
            dialogBinding.editTextNoteTitle.setText(noteToEdit.title)
            // Устанавливаем предмет
            val subjectName = subjectMap[noteToEdit.subjectId]?.name
            val subjectIndex = subjectNames.indexOf(subjectName)
            if (subjectIndex != -1) dialogBinding.spinnerNoteSubject.setSelection(subjectIndex)
            // Устанавливаем категорию
            val categoryIndex = CATEGORIES.indexOf(noteToEdit.category)
            if (categoryIndex != -1) dialogBinding.spinnerNoteCategory.setSelection(categoryIndex)

            // Отображаем текущий файл
            try {
                // Пытаемся получить имя файла из URI
                val file = File(URI(noteToEdit.fileUri))
                fileDisplayName = file.name
            } catch (e: Exception) {
                fileDisplayName = "Файл (${noteToEdit.noteType})"
            }

            dialogBinding.textViewFileName.text = fileDisplayName
            dialogBinding.buttonSelectFile.text = "Сменить Файл"

        } else {
            // Режим добавления
            dialogBinding.textViewFileName.text = "Файл не выбран"
            dialogBinding.buttonSelectFile.text = "Выбрать Файл"
        }

        // Обработчик выбора файла
        dialogBinding.buttonSelectFile.setOnClickListener {
            showFileSelectionOptions()
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setView(dialogBinding.root)
            .setPositiveButton(if (isEditMode) "Сохранить" else "Создать") { _, _ ->
                val newTitle = dialogBinding.editTextNoteTitle.text.toString().trim()

                if (newTitle.isEmpty() || selectedNoteUri == null || selectedNoteType == null) {
                    Toast.makeText(context, "Введите заголовок и выберите файл!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val selectedSubjectName = dialogBinding.spinnerNoteSubject.selectedItem.toString()
                selectedSubjectId = subjectMap.entries.find { it.value.name == selectedSubjectName }?.key

                if (selectedSubjectId != null) {
                    val noteToSave = (noteToEdit ?: Note(
                        id = 0, subjectId = 0, title = "", category = "", fileUri = "", noteType = ""
                    )).copy(
                        title = newTitle,
                        subjectId = selectedSubjectId!!,
                        category = dialogBinding.spinnerNoteCategory.selectedItem.toString(),
                        fileUri = selectedNoteUri!!,
                        noteType = selectedNoteType!!
                    )

                    if (isEditMode) {
                        viewModel.updateNote(noteToSave) // <--- Теперь эта функция существует в ViewModel
                        Toast.makeText(context, "Конспект '$newTitle' обновлен!", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.insertNote(noteToSave)
                        Toast.makeText(context, "Конспект '$newTitle' сохранен!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .create()
        dialog.show()
    }


    private fun showFileSelectionOptions() {
        val options = arrayOf("Выбрать PDF", "Выбрать Фото")
        AlertDialog.Builder(requireContext())
            .setTitle("Выберите тип конспекта")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openFilePicker("application/pdf", "PDF")
                    1 -> openFilePicker("image/*", "PHOTO")
                }
            }
            .show()
    }

    private fun openFilePicker(mimeType: String, noteType: String) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            this.type = mimeType
        }
        selectedNoteType = noteType
        filePickerLauncher.launch(intent)
    }

    private fun handleFilePickerResult(result: ActivityResult, textViewFileName: TextView) {
        // ... (логика обработки выбора файла остается как в вашем оригинале)
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val contentResolver = requireContext().contentResolver
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                try {
                    contentResolver.takePersistableUriPermission(uri, flags)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                // Сохраняем файл локально и получаем его URI
                saveFileLocally(uri) { localUriString, fileName ->
                    selectedNoteUri = localUriString
                    fileDisplayName = fileName
                    // Обновляем текст в TextViewFileName
                    textViewFileName.text = fileName
                    Toast.makeText(context, "Выбран файл: $fileName", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            Toast.makeText(context, "Выбор файла отменен.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveFileLocally(uri: android.net.Uri, callback: (String, String) -> Unit) {
        // ... (логика сохранения файла локально остается как в вашем оригинале)
        Executors.newSingleThreadExecutor().execute {
            var fileName = "note_${System.currentTimeMillis()}"
            var inputStream: InputStream? = null
            var outputStream: FileOutputStream? = null
            try {
                val cursor = requireContext().contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) {
                            fileName = it.getString(nameIndex)
                        }
                    }
                }
                val timestamp = System.currentTimeMillis()
                val fileExtension = when (selectedNoteType) {
                    "PDF" -> ".pdf"
                    "PHOTO" -> {
                        if (fileName.contains('.')) {
                            "." + fileName.substringAfterLast('.')
                        } else {
                            ".jpg"
                        }
                    }
                    else -> ".bin"
                }
                val baseFileName = fileName.substringBeforeLast('.', fileName)
                val safeFileName = baseFileName.replace("[^a-zA-Z0-9_.-]".toRegex(), "_") + "_$timestamp"
                val localFile = File(requireContext().filesDir, safeFileName + fileExtension)
                inputStream = requireContext().contentResolver.openInputStream(uri)
                outputStream = FileOutputStream(localFile)
                inputStream?.copyTo(outputStream)
                requireActivity().runOnUiThread {
                    callback(localFile.toURI().toString(), fileName)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                requireActivity().runOnUiThread {
                    Toast.makeText(context, "Ошибка сохранения файла: ${e.message}", Toast.LENGTH_LONG).show()
                }
            } finally {
                inputStream?.close()
                outputStream?.close()
            }
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        fileNameTextView = null
    }
}