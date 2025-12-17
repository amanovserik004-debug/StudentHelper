package com.example.studenthelper3.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase


@Database(
    entities = [
        Subject::class,
        Lesson::class,
        Task::class,
        Grade::class, // Изменена структура
        Note::class,
        ExamTopic::class,
        Credentials::class
    ],
    // 1. Увеличение версии (16 -> 17)
    version = 17,
    exportSchema = false
)
abstract class StudentDatabase : RoomDatabase() {

    abstract fun subjectDao(): SubjectDao

    abstract fun lessonDao(): LessonDao

    abstract fun taskDao(): TaskDao

    abstract fun gradeDao(): GradeDao

    abstract fun noteDao(): NoteDao

    abstract fun examTopicDao(): ExamTopicDao

    abstract fun credentialsDao(): CredentialsDao

    companion object {
        @Volatile
        private var INSTANCE: StudentDatabase? = null

        fun getDatabase(context: Context): StudentDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StudentDatabase::class.java,
                    "student_helper_database"
                )
                    // 2. Разрешение Room удалять старую БД и пересоздавать ее.
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}