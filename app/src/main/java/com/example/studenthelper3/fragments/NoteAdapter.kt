package com.example.studenthelper3.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.R
import com.example.studenthelper3.data.Note
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.ItemNoteBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.net.URI // Добавлен import

class NoteAdapter(
    private val subjectMap: Map<Int, Subject>,
    private val onNoteClicked: (Note) -> Unit,
    // !!! ИЗМЕНЕНИЕ: Теперь это обработчик долгого нажатия, чтобы вызвать контекстное меню !!!
    private val onNoteLongClicked: (Note) -> Unit
) : ListAdapter<Note, NoteAdapter.NoteViewHolder>(DiffCallback) {

    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    inner class NoteViewHolder(private val binding: ItemNoteBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(note: Note) {
            // 1. Обработчики кликов
            binding.root.setOnClickListener { onNoteClicked(note) }
            // !!! ИЗМЕНЕНИЕ: Обработка долгого нажатия на элемент списка !!!
            binding.root.setOnLongClickListener {
                onNoteLongClicked(note)
                true
            }
            // Удаляем обработчик для imageViewDeleteNote, так как теперь это часть долгого нажатия
            binding.imageViewDeleteNote.setOnClickListener {
                onNoteLongClicked(note) // Теперь эта иконка также вызывает меню
            }


            // 2. Название и предмет
            binding.textViewNoteTitle.text = note.title
            val subjectName = subjectMap[note.subjectId]?.name ?: "Нет предмета"
            binding.textViewNoteSubject.text = subjectName

            // 3. Детали (Категория, Дата/Размер)
            val details = "${note.category} | ${dateFormat.format(Date(note.createdAt))}"

            // 4. Иконка в зависимости от типа
            when (note.noteType) {
                "PDF" -> binding.imageViewNoteIcon.setImageResource(android.R.drawable.ic_menu_slideshow)
                "PHOTO" -> binding.imageViewNoteIcon.setImageResource(android.R.drawable.ic_menu_camera)
                else -> binding.imageViewNoteIcon.setImageResource(android.R.drawable.ic_menu_set_as)
            }

            // 5. Добавление информации о размере файла (если это файл)
            if (note.noteType == "PDF" || note.noteType == "PHOTO") {
                val fileSize = getFileSize(note.fileUri)
                val fileDetails = "${note.category} | ${fileSize}"
                binding.textViewNoteDetails.text = fileDetails
            } else {
                binding.textViewNoteDetails.text = details
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val binding = ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NoteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    private fun getFileSize(uriString: String): String {
        return try {
            val file = File(URI(uriString)) // Используем URI
            val bytes = file.length()
            if (bytes < 1024) return "$bytes B"
            val kbs = bytes / 1024
            if (kbs < 1024) return "$kbs KB"
            val mbs = kbs / 1024
            String.format("%.1f MB", mbs.toFloat())
        } catch (e: Exception) {
            "Размер N/A"
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Note>() {
            override fun areItemsTheSame(oldItem: Note, newItem: Note): Boolean {
                return oldItem.id == newItem.id
            }
            override fun areContentsTheSame(oldItem: Note, newItem: Note): Boolean {
                return oldItem == newItem
            }
        }
    }
}