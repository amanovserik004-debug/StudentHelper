package com.example.studenthelper3.fragments

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.data.ExamTopic
import com.example.studenthelper3.data.Note
import com.example.studenthelper3.databinding.ItemExamTopicBinding

class ExamTopicAdapter(
    private val onTopicStatusClicked: (ExamTopic) -> Unit,
    private val onNoteClicked: (Note) -> Unit, // Для открытия конспекта
    private val onTopicDelete: (ExamTopic) -> Unit,
    private val getNoteTitle: (Int?) -> String? // Функция для получения названия конспекта
) : ListAdapter<ExamTopic, ExamTopicAdapter.ExamTopicViewHolder>(ExamTopicDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExamTopicViewHolder {
        val binding = ItemExamTopicBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ExamTopicViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExamTopicViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ExamTopicViewHolder(private val binding: ItemExamTopicBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(topic: ExamTopic) {
            binding.apply {
                textViewTopicTitle.text = topic.title
                chipStatus.text = topic.status

                // 1. Статус и цвет
                when (topic.status) {
                    "Готово" -> chipStatus.setChipBackgroundColorResource(android.R.color.holo_green_light)
                    "В процессе" -> chipStatus.setChipBackgroundColorResource(android.R.color.holo_blue_light)
                    else -> chipStatus.setChipBackgroundColorResource(android.R.color.darker_gray)
                }
                chipStatus.setTextColor(Color.WHITE)

                // 2. Привязка конспекта
                val noteTitle = getNoteTitle(topic.relatedNoteId)
                if (noteTitle.isNullOrEmpty()) {
                    textViewRelatedNote.text = "Конспект не привязан"
                    buttonOpenNote.visibility = View.GONE
                } else {
                    textViewRelatedNote.text = "Конспект: $noteTitle"
                    buttonOpenNote.visibility = View.VISIBLE
                }

                // 3. Обработчики кликов
                chipStatus.setOnClickListener { onTopicStatusClicked(topic) }
                buttonDeleteTopic.setOnClickListener { onTopicDelete(topic) }

                buttonOpenNote.setOnClickListener {
                    if (topic.relatedNoteId != null) {
                        // Предполагаем, что NotesFragment имеет функцию для открытия,
                        // но здесь мы должны просто передать ID.
                        // Нам нужно будет создать функцию в ExamTopicsFragment, которая получит Note по ID
                        // и запустит логику открытия файла (аналогично NotesFragment).

                        // Временно вызываем заглушку, которая будет обрабатываться во фрагменте:
                        onNoteClicked(Note(id = topic.relatedNoteId, title = noteTitle ?: "", subjectId = -1, category = "", fileUri = "TEMP_URI", noteType = "TEMP"))
                    }
                }
            }
        }
    }
}

class ExamTopicDiffCallback : DiffUtil.ItemCallback<ExamTopic>() {
    override fun areItemsTheSame(oldItem: ExamTopic, newItem: ExamTopic): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: ExamTopic, newItem: ExamTopic): Boolean {
        return oldItem == newItem
    }
}