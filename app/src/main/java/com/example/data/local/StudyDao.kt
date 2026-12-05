package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    @Query("SELECT * FROM subjects ORDER BY displayOrder ASC, id ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC, chapterNumber ASC, id ASC")
    fun observeChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM syllabus_topics ORDER BY orderIndex ASC, id ASC")
    fun observeTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM flashcards ORDER BY updatedAt DESC, id DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM practice_questions ORDER BY createdAt DESC, id DESC")
    fun observePracticeQuestions(): Flow<List<PracticeQuestionEntity>>

    @Query("SELECT * FROM study_activity_days ORDER BY dateKey DESC")
    fun observeActivityDays(): Flow<List<StudyActivityDayEntity>>

    @Query("SELECT * FROM subjects ORDER BY displayOrder ASC, id ASC")
    suspend fun getAllSubjectsOnce(): List<SubjectEntity>

    @Query("SELECT * FROM chapters ORDER BY orderIndex ASC, chapterNumber ASC, id ASC")
    suspend fun getAllChaptersOnce(): List<ChapterEntity>

    @Query("SELECT * FROM syllabus_topics ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllTopicsOnce(): List<SyllabusTopicEntity>

    @Query("SELECT * FROM flashcards ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllFlashcardsOnce(): List<FlashcardEntity>

    @Query("SELECT * FROM practice_questions ORDER BY createdAt DESC, id DESC")
    suspend fun getAllPracticeQuestionsOnce(): List<PracticeQuestionEntity>

    @Query("SELECT * FROM study_activity_days ORDER BY dateKey DESC")
    suspend fun getAllActivityDaysOnce(): List<StudyActivityDayEntity>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun getSubjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: SyllabusTopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<SyllabusTopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(flashcards: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeQuestion(question: PracticeQuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeQuestions(questions: List<PracticeQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityDay(day: StudyActivityDayEntity)

    @Query("SELECT * FROM study_activity_days WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getActivityDay(dateKey: String): StudyActivityDayEntity?

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getSubjectById(id: Long): SubjectEntity?

    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1")
    suspend fun getChapterById(id: Long): ChapterEntity?

    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY orderIndex ASC, chapterNumber ASC, id ASC")
    suspend fun getChaptersForSubject(subjectId: Long): List<ChapterEntity>

    @Query("SELECT * FROM syllabus_topics WHERE chapterId = :chapterId ORDER BY orderIndex ASC, id ASC")
    suspend fun getTopicsForChapter(chapterId: Long): List<SyllabusTopicEntity>

    @Query("SELECT * FROM syllabus_topics WHERE id = :id LIMIT 1")
    suspend fun getTopicById(id: Long): SyllabusTopicEntity?

    @Query("SELECT * FROM flashcards WHERE id = :id LIMIT 1")
    suspend fun getFlashcardById(id: Long): FlashcardEntity?

    @Query("SELECT * FROM practice_questions WHERE id = :id LIMIT 1")
    suspend fun getPracticeQuestionById(id: Long): PracticeQuestionEntity?

    @Update
    suspend fun updateChapter(chapter: ChapterEntity)

    @Update
    suspend fun updateTopic(topic: SyllabusTopicEntity)

    @Update
    suspend fun updateFlashcard(flashcard: FlashcardEntity)

    @Update
    suspend fun updatePracticeQuestion(question: PracticeQuestionEntity)

    @Query("UPDATE syllabus_topics SET isCompleted = :isCompleted WHERE chapterId = :chapterId")
    suspend fun setTopicsCompletedForChapter(chapterId: Long, isCompleted: Boolean)

    @Query("DELETE FROM subjects WHERE id = :subjectId")
    suspend fun deleteSubjectById(subjectId: Long)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapterById(chapterId: Long)

    @Query("DELETE FROM syllabus_topics WHERE id = :topicId")
    suspend fun deleteTopicById(topicId: Long)

    @Query("DELETE FROM flashcards WHERE id = :flashcardId")
    suspend fun deleteFlashcardById(flashcardId: Long)

    @Query("DELETE FROM practice_questions WHERE id = :questionId")
    suspend fun deletePracticeQuestionById(questionId: Long)

    @Query("DELETE FROM study_activity_days")
    suspend fun deleteAllActivityDays()

    @Query("DELETE FROM practice_questions")
    suspend fun deleteAllPracticeQuestions()

    @Query("DELETE FROM flashcards")
    suspend fun deleteAllFlashcards()

    @Query("DELETE FROM syllabus_topics")
    suspend fun deleteAllTopics()

    @Query("DELETE FROM chapters")
    suspend fun deleteAllChapters()

    @Query("DELETE FROM subjects")
    suspend fun deleteAllSubjects()

    @Transaction
    suspend fun clearAllData() {
        deleteAllPracticeQuestions()
        deleteAllFlashcards()
        deleteAllTopics()
        deleteAllChapters()
        deleteAllSubjects()
        deleteAllActivityDays()
    }

    @Transaction
    suspend fun seedStarterCurriculum() {
        if (getSubjectCount() == 0) {
            StarterCurriculum.seedIntoDatabase(this)
        }
    }

    @Transaction
    suspend fun resetToStarterTemplate() {
        clearAllData()
        StarterCurriculum.seedIntoDatabase(this)
    }

    @Transaction
    suspend fun restoreFromBackup(payload: BackupPayload) {
        clearAllData()
        payload.subjects.forEachIndexed { sIdx, subNode ->
            val newSubId = insertSubject(
                subNode.subject.copy(
                    id = 0,
                    displayOrder = if (subNode.subject.displayOrder > 0) subNode.subject.displayOrder else sIdx + 1,
                )
            )
            subNode.chapters.forEachIndexed { cIdx, chNode ->
                val newChId = insertChapter(
                    chNode.chapter.copy(
                        id = 0,
                        subjectId = newSubId,
                        orderIndex = if (chNode.chapter.orderIndex > 0) chNode.chapter.orderIndex else cIdx + 1,
                    )
                )
                chNode.topics.forEachIndexed { tIdx, topic ->
                    insertTopic(
                        topic.copy(
                            id = 0,
                            chapterId = newChId,
                            orderIndex = if (topic.orderIndex > 0) topic.orderIndex else tIdx + 1,
                        )
                    )
                }
                if (chNode.flashcards.isNotEmpty()) {
                    insertFlashcards(chNode.flashcards.map { it.copy(id = 0, chapterId = newChId) })
                }
                if (chNode.practiceQuestions.isNotEmpty()) {
                    insertPracticeQuestions(
                        chNode.practiceQuestions.map { it.copy(id = 0, chapterId = newChId) }
                    )
                }
            }
        }
        payload.activityDays.forEach { day ->
            upsertActivityDay(day)
        }
    }
}
