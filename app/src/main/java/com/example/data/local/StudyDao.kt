package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {

    @Query("SELECT * FROM subjects ORDER BY displayOrder ASC, id ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    fun observeSubjectById(subjectId: Long): Flow<SubjectEntity?>

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    suspend fun getSubjectById(subjectId: Long): SubjectEntity?

    @Query("SELECT * FROM chapters ORDER BY subjectId ASC, orderIndex ASC, chapterNumber ASC")
    fun observeAllChapters(): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY orderIndex ASC, chapterNumber ASC")
    fun observeChaptersBySubject(subjectId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE id = :chapterId LIMIT 1")
    fun observeChapterById(chapterId: Long): Flow<ChapterEntity?>

    @Query("SELECT * FROM chapters WHERE id = :chapterId LIMIT 1")
    suspend fun getChapterById(chapterId: Long): ChapterEntity?

    @Query("SELECT * FROM syllabus_topics ORDER BY chapterId ASC, orderIndex ASC, id ASC")
    fun observeAllTopics(): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT * FROM syllabus_topics WHERE chapterId = :chapterId ORDER BY orderIndex ASC, id ASC")
    fun observeTopicsByChapter(chapterId: Long): Flow<List<SyllabusTopicEntity>>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun getSubjectCount(): Int

    @Query("DELETE FROM subjects WHERE id = :subjectId")
    suspend fun deleteSubjectById(subjectId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopic(topic: SyllabusTopicEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(topics: List<SyllabusTopicEntity>)

    @Query("UPDATE chapters SET isCompleted = :isCompleted WHERE id = :chapterId")
    suspend fun setChapterCompleted(chapterId: Long, isCompleted: Boolean)

    @Query("UPDATE syllabus_topics SET isCompleted = :isCompleted WHERE chapterId = :chapterId")
    suspend fun setTopicsCompletedByChapter(chapterId: Long, isCompleted: Boolean)

    @Query("SELECT chapterId FROM syllabus_topics WHERE id = :topicId LIMIT 1")
    suspend fun getChapterIdForTopic(topicId: Long): Long?

    @Query("SELECT COUNT(*) FROM syllabus_topics WHERE chapterId = :chapterId")
    suspend fun countTopicsByChapter(chapterId: Long): Int

    @Query("SELECT COUNT(*) FROM syllabus_topics WHERE chapterId = :chapterId AND isCompleted = 0")
    suspend fun countIncompleteTopicsByChapter(chapterId: Long): Int

    @Transaction
    suspend fun setChapterCompletedCascade(chapterId: Long, isCompleted: Boolean) {
        setChapterCompleted(chapterId, isCompleted)
        setTopicsCompletedByChapter(chapterId, isCompleted)
    }

    @Transaction
    suspend fun setTopicCompletedAndSyncChapter(topicId: Long, isCompleted: Boolean) {
        setTopicCompleted(topicId, isCompleted)
        val chapterId = getChapterIdForTopic(topicId) ?: return
        syncChapterCompletionWithTopics(chapterId)
    }

    @Transaction
    suspend fun insertTopicAndSyncChapter(topic: SyllabusTopicEntity): Long {
        val id = insertTopic(topic)
        if (!topic.isCompleted) {
            setChapterCompleted(topic.chapterId, false)
        }
        return id
    }

    @Transaction
    suspend fun deleteTopicAndSyncChapter(topicId: Long) {
        val chapterId = getChapterIdForTopic(topicId)
        deleteTopicById(topicId)
        if (chapterId != null) {
            val total = countTopicsByChapter(chapterId)
            if (total > 0) {
                syncChapterCompletionWithChapter(chapterId)
            }
        }
    }

    private suspend fun syncChapterCompletionWithTopics(chapterId: Long) {
        val total = countTopicsByChapter(chapterId)
        if (total > 0) {
            val incomplete = countIncompleteTopicsByChapter(chapterId)
            setChapterCompleted(chapterId, incomplete == 0)
        }
    }

    private suspend fun syncChapterCompletionWithChapter(chapterId: Long) {
        syncChapterCompletionWithTopics(chapterId)
    }

    @Query("UPDATE chapters SET isBookmarked = :isBookmarked WHERE id = :chapterId")
    suspend fun setChapterBookmarked(chapterId: Long, isBookmarked: Boolean)

    @Query("UPDATE chapters SET noteText = :noteText, noteUpdatedAt = :updatedAt WHERE id = :chapterId")
    suspend fun updateChapterNote(chapterId: Long, noteText: String, updatedAt: Long)

    @Query("UPDATE chapters SET verificationStatus = :status WHERE id = :chapterId")
    suspend fun updateChapterVerification(chapterId: Long, status: String)

    @Query("UPDATE chapters SET titleBn = :titleBn, summaryBn = :summaryBn WHERE id = :chapterId")
    suspend fun updateChapterInfo(chapterId: Long, titleBn: String, summaryBn: String)

    @Query("DELETE FROM chapters WHERE id = :chapterId")
    suspend fun deleteChapterById(chapterId: Long)

    @Query("UPDATE syllabus_topics SET isCompleted = :isCompleted WHERE id = :topicId")
    suspend fun setTopicCompleted(topicId: Long, isCompleted: Boolean)

    @Query("UPDATE syllabus_topics SET isBookmarked = :isBookmarked WHERE id = :topicId")
    suspend fun setTopicBookmarked(topicId: Long, isBookmarked: Boolean)

    @Query("UPDATE syllabus_topics SET verificationStatus = :status WHERE id = :topicId")
    suspend fun updateTopicVerification(topicId: Long, status: String)

    @Query("UPDATE syllabus_topics SET titleBn = :titleBn, subtopicsText = :subtopicsText WHERE id = :topicId")
    suspend fun updateTopicContent(topicId: Long, titleBn: String, subtopicsText: String)

    @Query("DELETE FROM syllabus_topics WHERE id = :topicId")
    suspend fun deleteTopicById(topicId: Long)

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM chapters WHERE subjectId = :subjectId")
    suspend fun getMaxChapterOrder(subjectId: Long): Int

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM syllabus_topics WHERE chapterId = :chapterId")
    suspend fun getMaxTopicOrder(chapterId: Long): Int

    @Transaction
    suspend fun insertTopicsForChapter(chapterId: Long, topics: List<SyllabusTopicEntity>) {
        if (topics.isNotEmpty()) {
            insertTopics(topics)
            if (topics.any { !it.isCompleted }) {
                setChapterCompleted(chapterId, false)
            }
        }
    }

    @Query("UPDATE chapters SET priorityLevel = :priorityLevel WHERE id = :chapterId")
    suspend fun updateChapterPriority(chapterId: Long, priorityLevel: String)

    // Flashcards
    @Query("SELECT * FROM flashcards WHERE chapterId = :chapterId ORDER BY id DESC")
    fun observeFlashcardsByChapter(chapterId: Long): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards ORDER BY chapterId ASC, id DESC")
    fun observeAllFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(card: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcards(cards: List<FlashcardEntity>)

    @Query("UPDATE flashcards SET masteryLevel = :masteryLevel, updatedAt = :updatedAt WHERE id = :flashcardId")
    suspend fun updateFlashcardMastery(flashcardId: Long, masteryLevel: Int, updatedAt: Long)

    @Query("DELETE FROM flashcards WHERE id = :flashcardId")
    suspend fun deleteFlashcardById(flashcardId: Long)

    // Practice Questions (MCQ & CQ)
    @Query("SELECT * FROM practice_questions WHERE chapterId = :chapterId ORDER BY id DESC")
    fun observePracticeQuestionsByChapter(chapterId: Long): Flow<List<PracticeQuestionEntity>>

    @Query("SELECT * FROM practice_questions ORDER BY chapterId ASC, id DESC")
    fun observeAllPracticeQuestions(): Flow<List<PracticeQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeQuestion(question: PracticeQuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeQuestions(questions: List<PracticeQuestionEntity>)

    @Query("UPDATE practice_questions SET isBookmarked = :isBookmarked WHERE id = :questionId")
    suspend fun setPracticeQuestionBookmarked(questionId: Long, isBookmarked: Boolean)

    @Query("UPDATE practice_questions SET needsRevision = :needsRevision WHERE id = :questionId")
    suspend fun setPracticeQuestionNeedsRevision(questionId: Long, needsRevision: Boolean)

    @Query("DELETE FROM practice_questions WHERE id = :questionId")
    suspend fun deletePracticeQuestionById(questionId: Long)

    // Study Activity Days (Weekly Streak without timers)
    @Query("SELECT * FROM study_activity_days ORDER BY dateKey DESC")
    fun observeStudyActivityDays(): Flow<List<StudyActivityDayEntity>>

    @Query("SELECT * FROM study_activity_days WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getStudyActivityDay(dateKey: String): StudyActivityDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyActivityDay(day: StudyActivityDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyActivityDays(days: List<StudyActivityDayEntity>)

    @Transaction
    suspend fun recordStudyActivity(dateKey: String, nowMs: Long) {
        val existing = getStudyActivityDay(dateKey)
        if (existing == null) {
            insertStudyActivityDay(StudyActivityDayEntity(dateKey = dateKey, completedCount = 1, updatedAt = nowMs))
        } else {
            insertStudyActivityDay(existing.copy(completedCount = existing.completedCount + 1, updatedAt = nowMs))
        }
    }

    // Direct snapshot queries & atomic restore for Backup / Export
    @Query("SELECT * FROM subjects ORDER BY displayOrder ASC, id ASC")
    suspend fun getAllSubjectsOnce(): List<SubjectEntity>

    @Query("SELECT * FROM chapters ORDER BY subjectId ASC, orderIndex ASC, chapterNumber ASC")
    suspend fun getAllChaptersOnce(): List<ChapterEntity>

    @Query("SELECT * FROM syllabus_topics ORDER BY chapterId ASC, orderIndex ASC, id ASC")
    suspend fun getAllTopicsOnce(): List<SyllabusTopicEntity>

    @Query("SELECT * FROM flashcards ORDER BY chapterId ASC, id ASC")
    suspend fun getAllFlashcardsOnce(): List<FlashcardEntity>

    @Query("SELECT * FROM practice_questions ORDER BY chapterId ASC, id ASC")
    suspend fun getAllPracticeQuestionsOnce(): List<PracticeQuestionEntity>

    @Query("SELECT * FROM study_activity_days ORDER BY dateKey DESC")
    suspend fun getAllStudyActivityDaysOnce(): List<StudyActivityDayEntity>

    @Query("DELETE FROM subjects")
    suspend fun deleteAllSubjects()

    @Query("DELETE FROM study_activity_days")
    suspend fun deleteAllStudyActivityDays()

    @Transaction
    suspend fun restoreBackup(payload: com.example.data.backup.BackupPayload) {
        deleteAllSubjects()
        deleteAllStudyActivityDays()

        payload.subjects.forEach { subjectNode ->
            val newSubjectId = insertSubject(subjectNode.subject.copy(id = 0L))
            subjectNode.chapters.forEach { chapterNode ->
                val newChapterId = insertChapter(
                    chapterNode.chapter.copy(id = 0L, subjectId = newSubjectId)
                )
                if (chapterNode.topics.isNotEmpty()) {
                    insertTopics(
                        chapterNode.topics.map { it.copy(id = 0L, chapterId = newChapterId) }
                    )
                }
                if (chapterNode.flashcards.isNotEmpty()) {
                    insertFlashcards(
                        chapterNode.flashcards.map { it.copy(id = 0L, chapterId = newChapterId) }
                    )
                }
                if (chapterNode.practiceQuestions.isNotEmpty()) {
                    insertPracticeQuestions(
                        chapterNode.practiceQuestions.map { it.copy(id = 0L, chapterId = newChapterId) }
                    )
                }
            }
        }
        if (payload.activityDays.isNotEmpty()) {
            insertStudyActivityDays(payload.activityDays)
        }
    }
}
