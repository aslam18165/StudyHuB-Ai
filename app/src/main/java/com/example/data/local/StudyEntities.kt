package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object VerificationStatus {
    const val USER_VERIFIED = "USER_VERIFIED"
    const val STARTER_UNVERIFIED = "STARTER_UNVERIFIED"
    const val AI_APPROVED = "AI_APPROVED"
}

object ChapterPriority {
    const val NORMAL = "NORMAL"
    const val IMPORTANT = "IMPORTANT"
    const val BOARD_FOCUS = "BOARD_FOCUS"
}

object QuestionType {
    const val MCQ = "MCQ"
    const val CQ = "CQ"
}

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameBn: String,
    val paperLabel: String, // "১ম পত্র", "২য় পত্র", "আবশ্যিক"
    val category: String,   // "ব্যবসায় শিক্ষা", "আবশ্যিক"
    val codeLabel: String,  // e.g. "২৫৩" or "নমুনা"
    val displayOrder: Int,
    val isStarterTemplate: Boolean = true
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("subjectId")]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val chapterNumber: Int,
    val titleBn: String,
    val summaryBn: String = "",
    val isCompleted: Boolean = false,
    val isBookmarked: Boolean = false,
    val noteText: String = "",
    val noteUpdatedAt: Long = 0L,
    val verificationStatus: String = VerificationStatus.STARTER_UNVERIFIED,
    val orderIndex: Int = 0,
    val priorityLevel: String = ChapterPriority.NORMAL
)

@Entity(
    tableName = "syllabus_topics",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chapterId")]
)
data class SyllabusTopicEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val titleBn: String,
    val subtopicsText: String = "",
    val isCompleted: Boolean = false,
    val isBookmarked: Boolean = false,
    val verificationStatus: String = VerificationStatus.STARTER_UNVERIFIED,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chapterId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val frontText: String,
    val backText: String,
    val masteryLevel: Int = 0,
    val verificationStatus: String = VerificationStatus.USER_VERIFIED,
    val updatedAt: Long = 0L
)

@Entity(
    tableName = "practice_questions",
    foreignKeys = [
        ForeignKey(
            entity = ChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("chapterId")]
)
data class PracticeQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chapterId: Long,
    val questionType: String = QuestionType.MCQ,
    val promptText: String,
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctAnswer: String = "",
    val explanationText: String = "",
    val verificationStatus: String = VerificationStatus.USER_VERIFIED,
    val createdAt: Long = 0L,
    val isBookmarked: Boolean = false,
    val needsRevision: Boolean = false
)

@Entity(tableName = "study_activity_days")
data class StudyActivityDayEntity(
    @PrimaryKey val dateKey: String,
    val completedCount: Int = 1,
    val updatedAt: Long = 0L
)
