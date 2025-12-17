package com.example.studenthelper3.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.ItemSubjectBinding

class SubjectAdapter(
    // Клик по всей карточке (например, для просмотра деталей/расписания)
    private val onItemClick: (Subject) -> Unit,
    // Клик по кнопке "Редактировать"
    private val onEditClick: (Subject) -> Unit,
    // Клик по кнопке "Архивировать" / "Восстановить"
    private val onArchiveClick: (Subject) -> Unit,
    // Клик по кнопке "Удалить"
    private val onDeleteClick: (Subject) -> Unit
) : ListAdapter<Subject, SubjectAdapter.SubjectViewHolder>(WordsComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SubjectViewHolder {
        val binding = ItemSubjectBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SubjectViewHolder(binding, onItemClick, onEditClick, onArchiveClick, onDeleteClick)
    }

    override fun onBindViewHolder(holder: SubjectViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    class SubjectViewHolder(
        private val binding: ItemSubjectBinding,
        private val onItemClick: (Subject) -> Unit,
        private val onEditClick: (Subject) -> Unit,
        private val onArchiveClick: (Subject) -> Unit,
        private val onDeleteClick: (Subject) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(subject: Subject) {
            binding.textViewSubjectName.text = subject.name
            binding.textViewTeacher.text = subject.teacherName
            binding.textViewRoom.text = subject.roomLocation

            // 1. Установка текста кнопки архивации в зависимости от статуса
            binding.buttonArchive.text = if (subject.isArchived) "Восстановить" else "Архивировать"

            // 2. Обработчик клика по карточке (короткое нажатие)
            binding.root.setOnClickListener { onItemClick(subject) }

            // 3. Обработчик кнопки "Редактировать"
            binding.buttonEdit.setOnClickListener {
                onEditClick(subject)
            }

            // 4. Обработчик кнопки "Архивировать/Восстановить"
            binding.buttonArchive.setOnClickListener {
                onArchiveClick(subject)
            }

            // 5. Обработчик кнопки "Удалить"
            binding.buttonDelete.setOnClickListener {
                onDeleteClick(subject)
            }
        }
    }

    class WordsComparator : DiffUtil.ItemCallback<Subject>() {
        override fun areItemsTheSame(oldItem: Subject, newItem: Subject): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Subject, newItem: Subject): Boolean {
            return oldItem == newItem
        }
    }
}