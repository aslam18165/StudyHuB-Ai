package com.example.ui.navigation

enum class TopTabKey {
    HOME,
    SUBJECTS,
    REVISION,
    STUDY_MATERIALS,
    SETTINGS,
    MORE_MENU,
}

object StudyRoutes {
    const val HOME = "home"
    const val REVISION_HUB = "revision_hub"
    const val SUBJECTS = "subjects"
    const val STUDY_MATERIALS = "study_materials"
    const val SETTINGS = "settings"
    const val SUBJECT_DETAILS = "subject_details/{subjectId}"
    const val CHAPTER_DETAILS = "chapter_details/{chapterId}"
    const val CHAPTER_PRACTICE = "chapter_practice/{chapterId}"
    const val SYLLABUS = "syllabus?subjectId={subjectId}"
    const val MY_SUBJECTS = "my_subjects"
    const val AI_SETTINGS = "ai_settings"
    const val UI_CUSTOMIZATION = "ui_customization"
    const val GLOBAL_SEARCH = "global_search"
    const val REVISION_QUIZ = "revision_quiz?subjectId={subjectId}&chapterId={chapterId}"

    fun subjectDetails(subjectId: Long) = "subject_details/$subjectId"
    fun chapterDetails(chapterId: Long) = "chapter_details/$chapterId"
    fun chapterPractice(chapterId: Long) = "chapter_practice/$chapterId"
    fun syllabus(subjectId: Long? = null) =
        if (subjectId != null && subjectId > 0L) "syllabus?subjectId=$subjectId" else "syllabus?subjectId=-1"
    fun revisionQuiz(subjectId: Long? = null, chapterId: Long? = null) =
        "revision_quiz?subjectId=${subjectId ?: -1L}&chapterId=${chapterId ?: -1L}"
}
