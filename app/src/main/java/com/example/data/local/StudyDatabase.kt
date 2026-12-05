package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.domain.ChapterPriority
import com.example.domain.QuestionType
import com.example.domain.VerificationStatus

class StudyTypeConverters {
    @TypeConverter
    fun fromVerificationStatus(status: VerificationStatus): String = status.name

    @TypeConverter
    fun toVerificationStatus(raw: String): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == raw } ?: VerificationStatus.STARTER_UNVERIFIED

    @TypeConverter
    fun fromChapterPriority(priority: ChapterPriority): String = priority.name

    @TypeConverter
    fun toChapterPriority(raw: String): ChapterPriority =
        ChapterPriority.entries.firstOrNull { it.name == raw } ?: ChapterPriority.NORMAL

    @TypeConverter
    fun fromQuestionType(type: QuestionType): String = type.name

    @TypeConverter
    fun toQuestionType(raw: String): QuestionType =
        QuestionType.entries.firstOrNull { it.name == raw } ?: QuestionType.MCQ
}

@Database(
    entities = [
        SubjectEntity::class,
        ChapterEntity::class,
        SyllabusTopicEntity::class,
        FlashcardEntity::class,
        PracticeQuestionEntity::class,
        StudyActivityDayEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(StudyTypeConverters::class)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: StudyDatabase? = null

        fun getInstance(context: Context): StudyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyDatabase::class.java,
                    "studyhub_hsc.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
