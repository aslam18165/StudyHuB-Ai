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
    val orderIndex: Int = 0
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
