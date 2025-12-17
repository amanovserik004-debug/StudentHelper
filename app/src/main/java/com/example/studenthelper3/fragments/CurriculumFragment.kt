package com.example.studenthelper3.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthelper3.R
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.FragmentCurriculumBinding
import com.example.studenthelper3.databinding.DialogAddSubjectBinding

class CurriculumFragment : Fragment() {
    private var _binding: FragmentCurriculumBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CurriculumViewModel by viewModels {
        CurriculumViewModelFactory((activity?.application as StudentApplication).database.subjectDao())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCurriculumBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Настройка списка (RecyclerView) с НОВЫМИ обработчиками кнопок
        val adapter = SubjectAdapter(
            onItemClick = ::onSubjectClicked,      // Клик по карточке
            onEditClick = ::showEditSubjectDialog, // Кнопка "Изменить"
            onArchiveClick = ::confirmArchive,      // Кнопка "Архивировать"
            onDeleteClick = ::confirmDeleteSubject // Кнопка "Удалить"
        )
        binding.recyclerViewSubjects.adapter = adapter
        binding.recyclerViewSubjects.layoutManager = LinearLayoutManager(context)

        // 2. Следим за данными из базы (только АКТИВНЫЕ предметы)
        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            subjects?.let { adapter.submitList(it) }
            // Добавляем логику для пустого списка
            binding.textViewEmptyList.visibility = if (subjects.isEmpty()) View.VISIBLE else View.GONE
        }

        // 3. Обработка нажатия на кнопку добавления
        binding.fabAddSubject.setOnClickListener {
            showEditSubjectDialog(null) // Используем общую функцию для добавления
        }
    }

    // ----------------------------------------------------------------------
    // --- ОБРАБОТЧИКИ КЛИКОВ ИЗ АДАПТЕРА ---
    // ----------------------------------------------------------------------

    // Обработчик короткого клика по карточке (для перехода к деталям предмета)
    private fun onSubjectClicked(subject: Subject) {
        Toast.makeText(context, "Открыть детали предмета: ${subject.name}", Toast.LENGTH_SHORT).show()
        // TODO: Реализовать навигацию к деталям предмета (урокам, заданиям)
        // Пример навигации: findNavController().navigate(CurriculumFragmentDirections.actionCurriculumFragmentToSubjectDetailsFragment(subject.id))
    }

    // ----------------------------------------------------------------------
    // --- ДИАЛОГИ ---
    // ----------------------------------------------------------------------

    /**
     * Показывает диалог для добавления (subjectToEdit = null) или редактирования предмета.
     */
    private fun showEditSubjectDialog(subjectToEdit: Subject?) {
        val dialogBinding = DialogAddSubjectBinding.inflate(LayoutInflater.from(context))

        val isEditMode = subjectToEdit != null
        val title = if (isEditMode) "Редактировать предмет" else "Добавить предмет"

        if (isEditMode && subjectToEdit != null) {
            dialogBinding.editTextName.setText(subjectToEdit.name)
            dialogBinding.editTextTeacher.setText(subjectToEdit.teacherName)
            dialogBinding.editTextRoom.setText(subjectToEdit.roomLocation)
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(dialogBinding.root)
            .setPositiveButton(if (isEditMode) "Сохранить" else "Добавить") { _, _ ->
                saveSubject(subjectToEdit, dialogBinding)
            }
            .setNegativeButton("Отмена", null)
            .create()

        dialog.show()
    }

    /**
     * Логика сохранения/обновления предмета из диалога.
     */
    private fun saveSubject(subjectToEdit: Subject?, dialogBinding: DialogAddSubjectBinding) {
        val name = dialogBinding.editTextName.text.toString().trim()
        val teacher = dialogBinding.editTextTeacher.text.toString().trim()
        val room = dialogBinding.editTextRoom.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(context, "Введите название предмета!", Toast.LENGTH_SHORT).show()
            return
        }

        if (subjectToEdit != null) {
            // Редактирование
            val updatedSubject = subjectToEdit.copy(
                name = name,
                teacherName = teacher,
                roomLocation = room
                // isArchived сохраняется из subjectToEdit
            )
            viewModel.update(updatedSubject)
            Toast.makeText(context, "Предмет ${name} обновлен.", Toast.LENGTH_SHORT).show()
        } else {
            // Добавление
            val newSubject = Subject(name = name, teacherName = teacher, roomLocation = room)
            viewModel.insert(newSubject)
            Toast.makeText(context, "Предмет ${name} добавлен.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Диалог подтверждения архивации.
     */
    private fun confirmArchive(subject: Subject) {
        val action = if (subject.isArchived) "Восстановить" else "Архивировать"
        val message = if (subject.isArchived) {
            "Вы действительно хотите восстановить предмет '${subject.name}' из Архива?"
        } else {
            "Вы действительно хотите архивировать предмет '${subject.name}'? Вы сможете найти его в Архиве."
        }

        AlertDialog.Builder(context)
            .setTitle("$action предмет")
            .setMessage(message)
            .setPositiveButton(action) { _, _ ->
                // Используем универсальную функцию. archive = true для архивации, false для восстановления
                val archiveStatus = !subject.isArchived
                viewModel.archiveOrRestore(subject, archiveStatus)

                val toastMessage = if (archiveStatus) "${subject.name} архивирован." else "${subject.name} восстановлен."
                Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /**
     * Диалог подтверждения удаления.
     */
    private fun confirmDeleteSubject(subject: Subject) {
        AlertDialog.Builder(context)
            .setTitle("Удалить предмет")
            .setMessage("Вы уверены, что хотите НАВСЕГДА удалить предмет '${subject.name}'? Это действие нельзя отменить.")
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.delete(subject)
                Toast.makeText(context, "Предмет ${subject.name} удален.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}