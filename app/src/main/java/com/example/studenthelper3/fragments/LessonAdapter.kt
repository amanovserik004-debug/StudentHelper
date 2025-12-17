package com.example.studenthelper3.fragments

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.R
import com.example.studenthelper3.data.Lesson
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.databinding.ItemLessonBinding

class LessonAdapter(
    private val subjectMap: Map<Int, Subject>,
    // ИЗМЕНЕНИЕ: onLessonDeleteClick вместо onLessonLongClicked
    private val onLessonDeleteClick: (Lesson) -> Unit
) : ListAdapter<Lesson, LessonAdapter.LessonViewHolder>(LessonComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LessonViewHolder {
        val binding = ItemLessonBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LessonViewHolder(
            binding,
            parent.context.resources.getStringArray(R.array.days_of_week),
            onLessonDeleteClick // Передаем обработчик клика по кнопке удаления
        )
    }

    override fun onBindViewHolder(holder: LessonViewHolder, position: Int) {
        val current = getItem(position)
        val subject = subjectMap[current.subjectId]?.name ?: "Неизвестный предмет"
        holder.bind(current, subject)
    }

    class LessonViewHolder(
        private val binding: ItemLessonBinding,
        private val daysArray: Array<String>,
        private val onLessonDeleteClick: (Lesson) -> Unit // Принимаем функцию удаления
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(lesson: Lesson, subjectName: String) {
            // Вывод данных
            binding.textViewSubjectName.text = subjectName
            val dayName = if (lesson.dayOfWeek in 1..7) daysArray[lesson.dayOfWeek - 1] else "День?"
            binding.textViewLessonType.text = "${lesson.lessonType} (${dayName})"
            binding.textViewStartTime.text = "${lesson.startTime} - ${lesson.endTime}" // Улучшаем вывод времени
            binding.textViewDuration.text = "(${lesson.durationMinutes} мин)"
            binding.textViewRoom.text = lesson.roomLocation ?: "Онлайн"

            // НОВОЕ: Обработка клика по кнопке удаления
            // КНОПКА ДОЛЖНА БЫТЬ ДОБАВЛЕНА В item_lesson.xml С ID buttonDeleteLesson
            binding.buttonDeleteLesson.setOnClickListener {
                onLessonDeleteClick(lesson)
            }

            // Очищаем обработчик долгого нажатия, если он был
            binding.root.setOnLongClickListener(null)
        }
    }

    class LessonComparator : DiffUtil.ItemCallback<Lesson>() {
        override fun areItemsTheSame(oldItem: Lesson, newItem: Lesson): Boolean {
            return oldItem.id == newItem.id
        }
        override fun areContentsTheSame(oldItem: Lesson, newItem: Lesson): Boolean {
            return oldItem == newItem
        }
    }
}