package com.example.studenthelper3.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.data.Grade
import com.example.studenthelper3.databinding.ItemGradeBinding
import java.text.SimpleDateFormat
import java.util.*

class GradeAdapter(
    private val onItemClicked: (Grade) -> Unit, // Для редактирования (клик по всему элементу)
    private val onDeleteClicked: (Grade) -> Unit // НОВОЕ: Для быстрого удаления (клик по кнопке)
) : ListAdapter<GradeWithSubject, GradeAdapter.GradeViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GradeViewHolder {
        val binding = ItemGradeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GradeViewHolder(binding, onItemClicked, onDeleteClicked) // Передаем оба слушателя
    }

    override fun onBindViewHolder(holder: GradeViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    class GradeViewHolder(
        private val binding: ItemGradeBinding,
        onItemClicked: (Grade) -> Unit,
        onDeleteClicked: (Grade) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        private val displayDateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        private var currentGrade: Grade? = null

        init {
            // Клик по элементу для редактирования
            binding.root.setOnClickListener {
                currentGrade?.let(onItemClicked)
            }

            // Клик по кнопке удаления (НОВОЕ)
            binding.imageButtonDeleteGrade.setOnClickListener {
                currentGrade?.let(onDeleteClicked)
            }
        }

        fun bind(gradeWithSubject: GradeWithSubject) {
            val grade = gradeWithSubject.grade
            currentGrade = grade // Сохраняем оценку для слушателей

            binding.textViewGradeSubject.text = gradeWithSubject.subjectName
            binding.textViewAssignmentName.text = grade.assignmentName

            // Форматируем оценку
            binding.textViewGradeScore.text = String.format("%.2f", grade.score)

            // Форматируем вес
            binding.textViewGradeWeight.text = "(Вес: ${(grade.weight * 100).toInt()}%)"

            // TODO: Отображение типа оценки/недели здесь, если нужно.
            // Для этого вам потребуется доступ к ресурсам (R.array.grade_assignment_types)
            // через binding.root.context.resources.getStringArray(R.array.grade_assignment_types)

            // Форматируем дату
            try {
                val dbDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val date = dbDateFormat.parse(grade.date)
                binding.textViewGradeDate.text = displayDateFormat.format(date ?: Date())
            } catch (e: Exception) {
                binding.textViewGradeDate.text = grade.date
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<GradeWithSubject>() {
            override fun areItemsTheSame(oldItem: GradeWithSubject, newItem: GradeWithSubject): Boolean {
                return oldItem.grade.id == newItem.grade.id
            }

            override fun areContentsTheSame(oldItem: GradeWithSubject, newItem: GradeWithSubject): Boolean {
                return oldItem == newItem
            }
        }
    }
}