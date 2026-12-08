package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.RevisionConfidence
import com.example.domain.RevisionScopeMode
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.RevisionSkeleton
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudyInfoDialog
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyHeroBentoPanel
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.theme.LocalStudyTextMerge
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class ChapterRevisionFilter(val labelBn: String) {
    ALL("সব অধ্যায়"),
    PENDING("রিভিশন বাকি"),
    NEEDS_WORK("দুর্বল / আবার দেখব"),
    MASTERED("আয়ত্ত"),
}

@Composable
fun RevisionSystemScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenRevisionQuiz: (subjectId: Long?, chapterId: Long?) -> Unit,
    onOpenAiSettings: () -> Unit,
    bottomContentPadding: Dp = 96.dp,
) {
    val textMerge = LocalStudyTextMerge.current
    val motion = LocalStudyMotionConfig.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var scopeMode by rememberSaveable { mutableStateOf(RevisionScopeMode.CHAPTER_WISE) }
    var selectedSubjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedChapterId by rememberSaveable { mutableStateOf<Long?>(null) }
    var chapterFilter by rememberSaveable { mutableStateOf(ChapterRevisionFilter.ALL) }
    var showInfoDialog by rememberSaveable { mutableStateOf(false) }

    val subjectsById = remember(uiState.subjects) {
        uiState.subjects.associateBy { it.id }
    }
    val topicsByChapter = remember(uiState.topics) {
        uiState.topics.groupBy { it.chapterId }
    }
    val flashcardsByChapter = remember(uiState.flashcards) {
        uiState.flashcards.groupBy { it.chapterId }
    }
    val questionsByChapter = remember(uiState.practiceQuestions) {
        uiState.practiceQuestions.groupBy { it.chapterId }
    }

    val orderedChapters = remember(uiState.chapters, subjectsById) {
        uiState.chapters.sortedWith(
            compareBy<ChapterEntity> { subjectsById[it.subjectId]?.displayOrder ?: Int.MAX_VALUE }
                .thenBy { it.orderIndex }
                .thenBy { it.chapterNumber },
        )
    }
    val chaptersBySubject = remember(orderedChapters) {
        orderedChapters.groupBy { it.subjectId }
    }

    val subjectFilteredChapters = remember(orderedChapters, selectedSubjectId) {
        if (selectedSubjectId == null) {
            orderedChapters
        } else {
            orderedChapters.filter { it.subjectId == selectedSubjectId }
        }
    }

    LaunchedEffect(subjectFilteredChapters) {
        if (subjectFilteredChapters.isEmpty()) {
            selectedChapterId = null
        } else if (selectedChapterId == null || subjectFilteredChapters.none { it.id == selectedChapterId }) {
            selectedChapterId = subjectFilteredChapters.first().id
        }
    }

    val displayedChapters = remember(subjectFilteredChapters, chapterFilter, uiState.revisionRecords) {
        when (chapterFilter) {
            ChapterRevisionFilter.ALL -> subjectFilteredChapters
            ChapterRevisionFilter.PENDING -> subjectFilteredChapters.filter {
                (uiState.revisionRecords[it.id]?.revisionCount ?: 0) == 0
            }
            ChapterRevisionFilter.NEEDS_WORK -> subjectFilteredChapters.filter {
                uiState.revisionRecords[it.id]?.confidence == RevisionConfidence.NEEDS_WORK
            }
            ChapterRevisionFilter.MASTERED -> subjectFilteredChapters.filter {
                uiState.revisionRecords[it.id]?.confidence == RevisionConfidence.MASTERED
            }
        }
    }

    val totalChapters = uiState.chapters.size
    val revisedChaptersCount = remember(uiState.chapters, uiState.revisionRecords) {
        uiState.chapters.count { (uiState.revisionRecords[it.id]?.revisionCount ?: 0) > 0 }
    }
    val needsWorkCount = remember(uiState.chapters, uiState.revisionRecords) {
        uiState.chapters.count {
            uiState.revisionRecords[it.id]?.confidence == RevisionConfidence.NEEDS_WORK
        }
    }
    val pendingRevisionCount = (totalChapters - revisedChaptersCount).coerceAtLeast(0)
    val weakQuestionsAndCards = remember(uiState.practiceQuestions, uiState.flashcards) {
        uiState.practiceQuestions.count { it.needsRevision } + uiState.flashcards.count { it.masteryLevel < 2 }
    }

    val activeChapterForAi = remember(subjectFilteredChapters, selectedChapterId) {
        subjectFilteredChapters.firstOrNull { it.id == selectedChapterId }
            ?: subjectFilteredChapters.firstOrNull()
    }
    val activeSubjectForAi = remember(uiState.subjects, selectedSubjectId, activeChapterForAi) {
        selectedSubjectId?.let { subjectsById[it] }
            ?: activeChapterForAi?.let { subjectsById[it.subjectId] }
    }
    val displayedSubjects = remember(uiState.subjects, selectedSubjectId) {
        if (selectedSubjectId != null) {
            uiState.subjects.filter { it.id == selectedSubjectId }
        } else {
            uiState.subjects
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .testTag("revision_system_screen"),
    ) {
        item(key = "revision_header", contentType = "header") {
            StudyModernTopBar(
                title = "রিভিশন সিস্টেম",
                subtitle = "অধ্যায় ও বই-ভিত্তিক রিভিশন এবং AI গাইড",
                trailing = {
                    OutlinedButton(
                        onClick = {
                            onOpenRevisionQuiz(
                                selectedSubjectId,
                                if (scopeMode == RevisionScopeMode.CHAPTER_WISE) selectedChapterId else null,
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback()
                            .testTag("revision_open_quiz_button"),
                    ) {
                        Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("কুইজ", style = MaterialTheme.typography.labelMedium)
                    }
                    InfoIconButton(
                        onClick = { showInfoDialog = true },
                        label = "রিভিশন সিস্টেম তথ্য",
                    )
                },
            )
        }

        if (!uiState.isSeeded && uiState.chapters.isEmpty()) {
            item(key = "revision_skeleton", contentType = "skeleton") {
                RevisionSkeleton()
            }
        } else {
            item(key = "revision_summary_stats", contentType = "summary_stats") {
                val revisedFraction = if (totalChapters > 0) {
                    revisedChaptersCount.toFloat() / totalChapters.toFloat()
                } else {
                    0f
                }
                val revisedPercent = (revisedFraction * 100f).roundToInt().coerceIn(0, 100)

                StudyHeroBentoPanel(
                    cornerRadius = 26.dp,
                    modifier = Modifier.testTag("revision_overview_card"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(textMerge.cardPadding),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "মোট রিভিশন কাভারেজ",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${GuidanceEngine.toBanglaDigits(revisedPercent)}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        val animatedRevisedFraction by animateFloatAsState(
                            targetValue = revisedFraction.coerceIn(0f, 1f),
                            animationSpec = motion.springSpec(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            label = "revision_coverage_progress",
                        )

                        LinearProgressIndicator(
                            progress = { animatedRevisedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            strokeCap = StrokeCap.Round,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RevisionMiniMetric(
                                value = "${GuidanceEngine.toBanglaDigits(revisedChaptersCount)}/${GuidanceEngine.toBanglaDigits(totalChapters)}",
                                label = "রিভিশনকৃত",
                                modifier = Modifier.weight(1f),
                            )
                            RevisionMiniMetric(
                                value = "${GuidanceEngine.toBanglaDigits(pendingRevisionCount)}টি",
                                label = "রিভিশন বাকি",
                                modifier = Modifier.weight(1f),
                            )
                            RevisionMiniMetric(
                                value = "${GuidanceEngine.toBanglaDigits(needsWorkCount)}টি",
                                label = "দুর্বল অধ্যায়",
                                highlightError = needsWorkCount > 0,
                                modifier = Modifier.weight(1f),
                            )
                            RevisionMiniMetric(
                                value = "${GuidanceEngine.toBanglaDigits(weakQuestionsAndCards)}টি",
                                label = "কার্ড/প্রশ্ন",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "revision_scope_toggle", contentType = "scope_toggle") {
                StudySegmentedPillBar(
                    items = RevisionScopeMode.entries,
                    selectedItem = scopeMode,
                    labelProvider = { it.labelBn },
                    onSelect = { mode ->
                        if (scopeMode != mode) {
                            scopeMode = mode
                            viewModel.clearRevisionAiGuide()
                        }
                    },
                    testTagProvider = { "revision_mode_${it.name}" },
                    modifier = Modifier.testTag("revision_scope_mode_toggle"),
                )
            }

            if (uiState.subjects.isNotEmpty()) {
                item(key = "revision_book_filter", contentType = "filter_bar") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("revision_book_filter_row"),
                    ) {
                        item(key = "book_all", contentType = "book_filter_chip") {
                            SelectableChoiceChip(
                                label = "সব বই",
                                selected = selectedSubjectId == null,
                                onClick = { selectedSubjectId = null },
                                modifier = Modifier.testTag("revision_book_all"),
                            )
                        }
                        items(
                            items = uiState.subjects,
                            key = { "book_chip_${it.id}" },
                            contentType = { "book_filter_chip" },
                        ) { subject ->
                            SelectableChoiceChip(
                                label = "${subject.nameBn} (${subject.paperLabel})",
                                selected = selectedSubjectId == subject.id,
                                onClick = { selectedSubjectId = subject.id },
                                modifier = Modifier.testTag("revision_book_${subject.id}"),
                            )
                        }
                    }
                }
            }

            item(key = "revision_contextual_ai_suggestion", contentType = "ai_suggestion") {
                val revScopeId = selectedSubjectId ?: -1L
                val revSugState = uiState.suggestionStateFor(AiSuggestionSurface.REVISION, scopeId = revScopeId)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyGlassCard(cornerRadius = 20.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "দুর্বল অধ্যায় ও প্রশ্ন অনুযায়ী তাৎক্ষণিক পরামর্শ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            AiSuggestionButton(
                                label = "AI Suggestion",
                                isLoading = revSugState is AiTaskState.Loading,
                                onClick = {
                                    viewModel.requestContextualAiSuggestions(
                                        surface = AiSuggestionSurface.REVISION,
                                        scopeId = revScopeId,
                                    )
                                },
                                testTag = "revision_ai_suggestion_button",
                            )
                        }
                    }
                    AiSuggestionPreviewCard(
                        state = revSugState,
                        onRefresh = {
                            viewModel.requestContextualAiSuggestions(
                                surface = AiSuggestionSurface.REVISION,
                                scopeId = revScopeId,
                                forceRefresh = true,
                            )
                        },
                        onDismiss = { viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.REVISION) },
                        onApplyItem = { item ->
                            viewModel.applyContextualAiSuggestion(
                                surface = AiSuggestionSurface.REVISION,
                                item = item,
                                onNavigateToChapter = onOpenChapter,
                                onNavigateToRevisionQuiz = onOpenRevisionQuiz,
                            )
                        },
                        testTagPrefix = "revision",
                    )
                }
            }

            item(key = "revision_ai_assistant_card", contentType = "ai_assistant") {
                val targetScopeLabel = when (scopeMode) {
                    RevisionScopeMode.CHAPTER_WISE -> {
                        activeChapterForAi?.let { ch ->
                            val sub = subjectsById[ch.subjectId]
                            "${sub?.nameBn ?: "বিষয়"} • অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}"
                        } ?: "কোনো অধ্যায় নির্বাচিত নয়"
                    }
                    RevisionScopeMode.BOOK_WISE -> {
                        activeSubjectForAi?.let { sub ->
                            "${sub.nameBn} (${sub.paperLabel})"
                        } ?: "সব HSC বই (${GuidanceEngine.toBanglaDigits(uiState.subjects.size)}টি)"
                    }
                }

                RevisionAiAssistantCard(
                    scopeMode = scopeMode,
                    targetScopeLabel = targetScopeLabel,
                    availableChapters = subjectFilteredChapters,
                    selectedChapterId = activeChapterForAi?.id,
                    onSelectChapterForAi = { chId -> selectedChapterId = chId },
                    aiModeStatus = uiState.aiModeStatus,
                    guideState = uiState.revisionAiGuideState,
                    onSelectEngineMode = viewModel::setAiEngineMode,
                    onSetOfflineMode = viewModel::setOfflineMode,
                    onSelectModel = viewModel::setAiModelSelection,
                    onGenerateGuide = { hint, forceRefresh ->
                        viewModel.requestRevisionAiGuide(
                            scopeMode = scopeMode,
                            subjectId = selectedSubjectId ?: activeChapterForAi?.subjectId,
                            chapterId = activeChapterForAi?.id,
                            studentHint = hint,
                            forceRefresh = forceRefresh,
                        )
                    },
                    onClearGuide = viewModel::clearRevisionAiGuide,
                    onOpenAiSettings = onOpenAiSettings,
                )
            }

            if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                item(key = "chapter_revision_filter_header", contentType = "section_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeaderRow(
                            icon = Icons.Outlined.History,
                            title = "অধ্যায়ভিত্তিক রিভিশন তালিকা",
                            badgeText = "${GuidanceEngine.toBanglaDigits(displayedChapters.size)}টি",
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(
                                items = ChapterRevisionFilter.entries,
                                key = { it.name },
                                contentType = { "chapter_filter_chip" },
                            ) { filter ->
                                SelectableChoiceChip(
                                    label = filter.labelBn,
                                    selected = chapterFilter == filter,
                                    onClick = { chapterFilter = filter },
                                    modifier = Modifier.testTag("revision_chapter_filter_${filter.name}"),
                                )
                            }
                        }
                    }
                }

                if (displayedChapters.isEmpty()) {
                    item(key = "empty_revision_chapters", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Layers,
                            title = "এই ফিল্টারে কোনো অধ্যায় নেই",
                            subtitle = "অন্য ফিল্টার নির্বাচন করুন অথবা সব অধ্যায় দেখুন।",
                        )
                    }
                } else {
                    items(
                        items = displayedChapters,
                        key = { "rev_ch_${it.id}" },
                        contentType = { "revision_chapter_card" },
                    ) { chapter ->
                        val subject = subjectsById[chapter.subjectId]
                        val record = uiState.revisionRecords[chapter.id]
                        val chTopics = topicsByChapter[chapter.id].orEmpty()
                        val chCards = flashcardsByChapter[chapter.id].orEmpty()
                        val chQuestions = questionsByChapter[chapter.id].orEmpty()
                        val completedTopicsCount = remember(chTopics) { chTopics.count { it.isCompleted } }
                        val needsRevisionQuestionsCount = remember(chQuestions) { chQuestions.count { it.needsRevision } }
                        val isSelectedForAi = activeChapterForAi?.id == chapter.id

                        ChapterRevisionCard(
                            chapter = chapter,
                            subject = subject,
                            record = record,
                            completedTopicCount = completedTopicsCount,
                            totalTopicCount = chTopics.size,
                            flashcardCount = chCards.size,
                            needsRevisionQuestionCount = needsRevisionQuestionsCount,
                            isSelectedForAi = isSelectedForAi,
                            onLogRevision = { conf -> viewModel.recordChapterRevision(chapter.id, conf) },
                            onResetRevision = { viewModel.clearChapterRevision(chapter.id) },
                            onRunAiGuide = {
                                selectedChapterId = chapter.id
                                viewModel.requestRevisionAiGuide(
                                    scopeMode = RevisionScopeMode.CHAPTER_WISE,
                                    subjectId = chapter.subjectId,
                                    chapterId = chapter.id,
                                )
                                coroutineScope.launch {
                                    listState.animateScrollToItem(4)
                                }
                            },
                            onOpenQuiz = { onOpenRevisionQuiz(chapter.subjectId, chapter.id) },
                            onOpenChapter = { onOpenChapter(chapter.id) },
                        )
                    }
                }
            } else {
                item(key = "book_revision_header", contentType = "section_header") {
                    SectionHeaderRow(
                        icon = Icons.Outlined.MenuBook,
                        title = "বই ভিত্তিক রিভিশন অগ্রগতি",
                        badgeText = "${GuidanceEngine.toBanglaDigits(uiState.subjects.size)}টি বই",
                    )
                }

                if (displayedSubjects.isEmpty()) {
                    item(key = "empty_revision_books", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            title = "কোনো বই পাওয়া যায়নি",
                            subtitle = "বিষয়সমূহ মেনু থেকে নতুন বই বা বিষয় যোগ করুন।",
                        )
                    }
                } else {
                    items(
                        items = displayedSubjects,
                        key = { "rev_book_${it.id}" },
                        contentType = { "revision_book_card" },
                    ) { subject ->
                        val bookChapters = chaptersBySubject[subject.id].orEmpty()
                        val revisedCount = remember(bookChapters, uiState.revisionRecords) {
                            bookChapters.count { (uiState.revisionRecords[it.id]?.revisionCount ?: 0) > 0 }
                        }
                        val weakCount = remember(bookChapters, uiState.revisionRecords) {
                            bookChapters.count {
                                uiState.revisionRecords[it.id]?.confidence == RevisionConfidence.NEEDS_WORK
                            }
                        }
                        val masteredCount = remember(bookChapters, uiState.revisionRecords) {
                            bookChapters.count {
                                uiState.revisionRecords[it.id]?.confidence == RevisionConfidence.MASTERED
                            }
                        }
                        val weakQuestionsCount = remember(bookChapters, questionsByChapter) {
                            bookChapters.sumOf { ch ->
                                questionsByChapter[ch.id].orEmpty().count { it.needsRevision }
                            }
                        }
                        val notesCount = remember(bookChapters) {
                            bookChapters.count { it.noteText.isNotBlank() }
                        }

                        BookRevisionCard(
                            subject = subject,
                            totalChapters = bookChapters.size,
                            revisedChapters = revisedCount,
                            masteredChapters = masteredCount,
                            weakChapters = weakCount,
                            notesCount = notesCount,
                            weakQuestionsCount = weakQuestionsCount,
                            onViewBookChapters = {
                                selectedSubjectId = subject.id
                                scopeMode = RevisionScopeMode.CHAPTER_WISE
                            },
                            onLogWholeBookRevision = { conf ->
                                viewModel.recordBookRevision(subject.id, conf)
                            },
                            onRunBookAiGuide = {
                                selectedSubjectId = subject.id
                                viewModel.requestRevisionAiGuide(
                                    scopeMode = RevisionScopeMode.BOOK_WISE,
                                    subjectId = subject.id,
                                    chapterId = null,
                                )
                                coroutineScope.launch {
                                    listState.animateScrollToItem(4)
                                }
                            },
                            onOpenBookQuiz = { onOpenRevisionQuiz(subject.id, null) },
                        )
                    }
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        onDismiss = { showInfoDialog = false },
        title = "রিভিশন সিস্টেম নির্দেশিকা",
        items = listOf(
            "অধ্যায়ভিত্তিক রিভিশন" to "প্রতিটি অধ্যায় কতবার রিভিশন দেওয়া হয়েছে তা সংরক্ষণ করুন এবং দুর্বল / মোটামুটি / আয়ত্ত অবস্থা চিহ্নিত করুন।",
            "বই ভিত্তিক রিভিশন" to "পুরো বইয়ের রিভিশন কাভারেজ, দুর্বল অধ্যায় ও বাকি থাকা প্রশ্নের সংখ্যা একনজরে দেখুন।",
            "AI রিভিশন সহকারী" to "নির্দিষ্ট অধ্যায় বা পুরো বইয়ের র‍্যাপিড রিভিশন শিট ও অ্যাক্টিভ-রিকল প্রশ্নোত্তর তৈরি করুন।",
        ),
    )
}

@Composable
private fun RevisionMiniMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlightError: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = studyCardContainerColor(
            if (highlightError) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.58f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
            },
        ),
        border = BorderStroke(
            0.85.dp,
            if (highlightError) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (highlightError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
