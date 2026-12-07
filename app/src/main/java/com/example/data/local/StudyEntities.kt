package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.ChapterPriority
import com.example.domain.QuestionType
import com.example.domain.VerificationStatus

@Immutable
@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameBn: String,
    val paperLabel: String,
    val category: String,
    val codeLabel: String,
    val displayOrder: Int,
    val isStarterTemplate: Boolean,
)

@Immutable
@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("subjectId")],
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val chapterNumber: Int,
    val titleBn: String,
    val summaryBn: String,
    val isCompleted: Boolean = false,
    val isBookmarked: Boolean = false,
    val noteText: String = "",
    val noteUpdatedAt: Long = 0L,
    val verificationStatus: VerificationStatus = VerificationStatus.STARTER_UNVERIFIED,
    val orderIndex: Int,
    val priorityLevel: ChapterPriority = ChapterPriority.NORMAL,
)

@Immutable
@Entity(
    tableName = "syllabus_topics",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("chapterId")],
)
data class SyllabusTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val titleBn: String,
    val subtopicsText: String,
    val isCompleted: Boolean = false,
    val isBookmarked: Boolean = false,
    val verificationStatus: VerificationStatus = VerificationStatus.STARTER_UNVERIFIED,
    val orderIndex: Int,
)

@Immutable
@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("chapterId")],
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val frontText: String,
    val backText: String,
    val masteryLevel: Int = 0, // 0 = নতুন/কঠিন, 1 = চর্চিত, 2 = আয়ত্ত
    val verificationStatus: VerificationStatus = VerificationStatus.USER_VERIFIED,
    val updatedAt: Long = 0L,
)

@Immutable
@Entity(
    tableName = "practice_questions",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("chapterId")],
)
data class PracticeQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val questionType: QuestionType,
    val promptText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val explanationText: String,
    val verificationStatus: VerificationStatus = VerificationStatus.USER_VERIFIED,
    val createdAt: Long = 0L,
    val isBookmarked: Boolean = false,
    val needsRevision: Boolean = false,
)

@Immutable
@Entity(tableName = "study_activity_days")
data class StudyActivityDayEntity(
    @PrimaryKey val dateKey: String,
    val completedCount: Int,
    val updatedAt: Long,
)
