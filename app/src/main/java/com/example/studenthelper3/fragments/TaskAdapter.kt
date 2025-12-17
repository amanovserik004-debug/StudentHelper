package com.example.studenthelper3.fragments

import android.graphics.Paint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthelper3.data.Subject
import com.example.studenthelper3.data.Task
import com.example.studenthelper3.databinding.ItemTaskBinding
import java.text.SimpleDateFormat
import java.util.Locale

class TaskAdapter(
    private val subjectMap: Map<Int, Subject>,
    private val onTaskChecked: (Task, Boolean) -> Unit,
    private val onTaskLongClicked: (Task) -> Boolean,
    private val onTaskClicked: (Task) -> Unit // Функция для открытия деталей
) : ListAdapter<Task, TaskAdapter.TaskViewHolder>(TaskComparator()) {

    private val priorityArray = listOf("Низкий", "Средний", "Высокий")

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        // ИСПРАВЛЕНИЕ 1: Передаем адаптер (this) в конструктор ViewHolder
        return TaskViewHolder(binding, priorityArray, onTaskChecked, onTaskLongClicked, onTaskClicked, this)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val current = getItem(position)
        val subjectName = subjectMap[current.subjectId]?.name ?: "Нет предмета"
        holder.bind(current, subjectName)
    }

    class TaskViewHolder(
        private val binding: ItemTaskBinding,
        private val priorityArray: List<String>,
        private val onTaskChecked: (Task, Boolean) -> Unit,
        private val onTaskLongClicked: (Task) -> Boolean,
        private val onTaskClicked: (Task) -> Unit,
        // ИСПРАВЛЕНИЕ 2: Принимаем ссылку на адаптер
        private val adapter: TaskAdapter
    ) : RecyclerView.ViewHolder(binding.root) {

        init {
            // ОБРАБОТЧИК КЛИКА НА НОВУЮ КНОПКУ "Просмотр деталей"
            binding.buttonViewDetails.setOnClickListener {
                // ИСПРАВЛЕНИЕ 3: Используем adapter.getItem()
                val task = adapter.getItem(adapterPosition)
                onTaskClicked(task)
            }

            // ОБРАБОТЧИК ДОЛГОГО КЛИКА (для меню Редактировать/Удалить)
            binding.root.setOnLongClickListener {
                // ИСПРАВЛЕНИЕ 4: Используем adapter.getItem()
                onTaskLongClicked(adapter.getItem(adapterPosition))
            }
        }

        fun bind(task: Task, subjectName: String) {
            binding.textViewTaskTitle.text = task.title
            val description = task.description?.let { ": $it" } ?: ""
            binding.textViewSubjectAndDescription.text = subjectName + description
            // CheckBox не должен получать setOnClickListener, так как он вызывает onTaskChecked
            // и это произойдет при клике, вызывая лишние действия.
            // Вместо этого используем Listener на CheckBox.
            binding.checkBoxCompleted.isChecked = task.isCompleted

            try {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(task.dueDate)
                binding.textViewDueDate.text = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(date)
            } catch (e: Exception) {
                binding.textViewDueDate.text = task.dueDate
            }

            binding.textViewPriority.text = priorityArray.getOrElse(task.priority) { "Низкий" }
            val priorityColor = when (task.priority) {
                2 -> Color.parseColor("#E53935")
                1 -> Color.parseColor("#FFC107")
                else -> Color.parseColor("#4CAF50")
            }
            binding.textViewPriority.setTextColor(priorityColor)

            // Перечеркивание текста, если задание выполнено
            if (task.isCompleted) {
                binding.textViewTaskTitle.paintFlags = binding.textViewTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                binding.textViewTaskTitle.paintFlags = binding.textViewTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }

            // ОБРАБОТЧИК ЧЕКБОКСА (перенесен из init, чтобы убедиться, что 'task' корректен)
            // ИСПРАВЛЕНИЕ: Используем setOnCheckedChangeListener для более чистого кода, но
            // setOnClickListener также работает, если нужно предотвратить перерисовку.
            // Оставляем setOnClickListener, как в вашем исходном коде:
            binding.checkBoxCompleted.setOnClickListener {
                onTaskChecked(task, binding.checkBoxCompleted.isChecked)
            }
        }
    }

    class TaskComparator : DiffUtil.ItemCallback<Task>() {
        override fun areItemsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Task, newItem: Task): Boolean = oldItem == newItem
    }
}