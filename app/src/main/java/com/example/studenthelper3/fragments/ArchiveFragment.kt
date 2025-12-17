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
import com.example.studenthelper3.StudentApplication
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.FragmentArchiveBinding

class ArchiveFragment : Fragment() {

    private var _binding: FragmentArchiveBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ArchiveViewModel by viewModels {
        val application = activity?.application as StudentApplication
        // Использование SubjectDao напрямую, так как Repository не нужен для простых операций
        ArchiveViewModelFactory(application.database.subjectDao())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentArchiveBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Настройка адаптера с НОВЫМИ обработчиками
        // В Архиве:
        // - Клик по карточке и Редактирование: заглушаем
        // - Архивация (onArchiveClick): используется для ВОССТАНОВЛЕНИЯ
        // - Удаление (onDeleteClick): используется для ПОЛНОГО УДАЛЕНИЯ
        val adapter = SubjectAdapter(
            onItemClick = ::onSubjectClicked,      // Клик по карточке (информативно)
            onEditClick = { subject ->
                Toast.makeText(context, "Редактирование недоступно в Архиве: ${subject.name}", Toast.LENGTH_SHORT).show()
            },
            onArchiveClick = ::confirmRestoreSubject,  // Кнопка "Восстановить"
            onDeleteClick = ::confirmDeleteSubject     // Кнопка "Удалить"
        )

        binding.recyclerViewArchiveSubjects.adapter = adapter
        binding.recyclerViewArchiveSubjects.layoutManager = LinearLayoutManager(context)

        // 2. Наблюдаем только за архивными предметами
        viewModel.archivedSubjects.observe(viewLifecycleOwner) { subjects ->
            subjects?.let { adapter.submitList(it) }
            binding.textViewEmptyArchive.visibility = if (subjects.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // Обработчик короткого клика (для информации)
    private fun onSubjectClicked(subject: Subject) {
        Toast.makeText(context, "Предмет: ${subject.name} находится в архиве.", Toast.LENGTH_SHORT).show()
    }

    // ----------------------------------------------------------------------
    // --- ОБРАБОТЧИКИ КНОПОК ---
    // ----------------------------------------------------------------------

    /**
     * Диалог подтверждения восстановления предмета из Архива.
     */
    private fun confirmRestoreSubject(subject: Subject) {
        AlertDialog.Builder(requireContext())
            .setTitle("Восстановить предмет")
            .setMessage("Вы действительно хотите восстановить предмет '${subject.name}' в основной список?")
            .setPositiveButton("Восстановить") { _, _ ->
                // Восстановление предмета (isArchived = false)
                viewModel.restoreSubject(subject)
                Toast.makeText(context, "${subject.name} восстановлен в Учебный план.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    /**
     * Диалог подтверждения полного удаления предмета.
     */
    private fun confirmDeleteSubject(subject: Subject) {
        AlertDialog.Builder(requireContext())
            .setTitle("Удаление навсегда")
            .setMessage("Вы уверены, что хотите НАВСЕГДА удалить предмет '${subject.name}' и ВСЕ связанные с ним данные (уроки, задания, оценки)? Это действие нельзя отменить.")
            .setPositiveButton("Удалить") { _, _ ->
                // Полное удаление предмета
                viewModel.deleteSubject(subject)
                Toast.makeText(context, "Предмет ${subject.name} удален навсегда.", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}