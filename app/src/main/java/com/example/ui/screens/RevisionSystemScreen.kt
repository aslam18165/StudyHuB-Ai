package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.local.SubjectEntity
import com.example.domain.AiEngineMode
import com.example.domain.AiModeStatus
import com.example.domain.AiModelSelection
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.ChapterRevisionRecord
import com.example.domain.RevisionAiGuideResult
import com.example.domain.RevisionConfidence
import com.example.domain.RevisionScopeMode
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.PaperBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private enum class ChapterRevisionFilter(val labelBn: String) {
    ALL("সব অধ্যায়"),
    PENDING("রিভিশন বাকি"),
    NEEDS_WORK("দুর্বল / আবার দেখব"),
    MASTERED("আয়ত্ত"),
}

@OptIn(ExperimentalLayoutApi::class)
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
    val semantic = LocalStudySemanticColors.current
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
                .thenBy { it.chapterNumber }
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

    // Keep selectedChapterId valid when book filter or chapter list changes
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
            top = 12.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("revision_system_screen"),
    ) {
        // Header
        item(key = "revision_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "রিভিশন সিস্টেম",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "অধ্যায়ভিত্তিক ও বই-ভিত্তিক রিভিশন এবং AI গাইড",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            .testTag("revision_open_quiz_button"),
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("কুইজ", style = MaterialTheme.typography.labelMedium)
                    }
                    InfoIconButton(
                        onClick = { showInfoDialog = true },
                        label = "রিভিশন সিস্টেম তথ্য",
                    )
                }
            }
        }

        // Overview Stats Card
        item(key = "revision_summary_stats", contentType = "summary_stats") {
            val revisedFraction = if (totalChapters > 0) {
                revisedChaptersCount.toFloat() / totalChapters.toFloat()
            } else {
                0f
            }
            val revisedPercent = (revisedFraction * 100f).roundToInt().coerceIn(0, 100)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(20.dp)
                    .testTag("revision_overview_card"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        animationSpec = spring(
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

        // Scope Mode Toggle (অধ্যায়ভিত্তিক vs বই ভিত্তিক)
        item(key = "revision_scope_toggle", contentType = "scope_toggle") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("revision_scope_mode_toggle"),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp),
                ) {
                    RevisionScopeMode.entries.forEach { mode ->
                        val selected = scopeMode == mode
                        val icon = if (mode == RevisionScopeMode.CHAPTER_WISE) {
                            Icons.Filled.Layers
                        } else {
                            Icons.AutoMirrored.Filled.MenuBook
                        }
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                            },
                            animationSpec = tween(180),
                            label = "rev_mode_bg_${mode.name}",
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(180),
                            label = "rev_mode_fg_${mode.name}",
                        )
                        Surface(
                            onClick = {
                                if (scopeMode != mode) {
                                    scopeMode = mode
                                    viewModel.clearRevisionAiGuide()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = pillBg,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("revision_mode_${mode.name}"),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = pillFg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = mode.labelBn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = pillFg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Book Filter Strip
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

        // Contextual AI Suggestion Bar for Revision
        item(key = "revision_contextual_ai_suggestion", contentType = "ai_suggestion") {
            val revScopeId = selectedSubjectId ?: -1L
            val revSugState = uiState.suggestionStateFor(AiSuggestionSurface.REVISION, scopeId = revScopeId)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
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

        // AI Revision Assistant Card (adapts to Chapter-wise or Book-wise mode)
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
                onSelectChapterForAi = { chId ->
                    selectedChapterId = chId
                },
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

        // Content List: Chapter-wise vs Book-wise
        if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
            item(key = "chapter_revision_filter_header", contentType = "section_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderRow(
                        icon = Icons.Filled.History,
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
                        icon = Icons.Filled.Layers,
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
                    icon = Icons.Filled.MenuBook,
                    title = "বই ভিত্তিক রিভিশন অগ্রগতি",
                    badgeText = "${GuidanceEngine.toBanglaDigits(uiState.subjects.size)}টি বই",
                )
            }

            if (displayedSubjects.isEmpty()) {
                item(key = "empty_revision_books", contentType = "empty_card") {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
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
        shape = RoundedCornerShape(12.dp),
        color = if (highlightError) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        border = BorderStroke(
            1.dp,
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevisionAiAssistantCard(
    scopeMode: RevisionScopeMode,
    targetScopeLabel: String,
    availableChapters: List<ChapterEntity>,
    selectedChapterId: Long?,
    onSelectChapterForAi: (Long) -> Unit,
    aiModeStatus: AiModeStatus,
    guideState: AiTaskState<RevisionAiGuideResult>,
    onSelectEngineMode: (AiEngineMode) -> Unit,
    onSetOfflineMode: (Boolean) -> Unit,
    onSelectModel: (AiModelSelection) -> Unit,
    onGenerateGuide: (hint: String, forceRefresh: Boolean) -> Unit,
    onClearGuide: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    var showModeControls by rememberSaveable { mutableStateOf(false) }
    var showChapterPicker by rememberSaveable { mutableStateOf(false) }
    var focusHint by rememberSaveable(scopeMode) { mutableStateOf("") }
    val revealedAnswers = remember { mutableStateMapOf<Int, Boolean>() }

    val modePillLabel = when {
        aiModeStatus.preferOfflineMode -> "অফলাইন"
        aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY ->
            "API Key • ${aiModeStatus.modelSelection.shortLabelBn()}"
        else ->
            "Firebase AI • ${aiModeStatus.modelSelection.shortLabelBn()}"
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("revision_ai_assistant_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                "অধ্যায়ভিত্তিক AI রিভিশন"
                            } else {
                                "বই ভিত্তিক AI রিভিশন"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = targetScopeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    onClick = { showModeControls = !showModeControls },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("revision_ai_mode_toggle_chip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = modePillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = if (showModeControls) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showModeControls) "AI মোড লুকান" else "AI মোড দেখুন",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (scopeMode == RevisionScopeMode.CHAPTER_WISE && availableChapters.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "লক্ষ্য অধ্যায় পরিবর্তন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { showChapterPicker = !showChapterPicker },
                        modifier = Modifier.testTag("revision_ai_pick_chapter_toggle"),
                    ) {
                        Text(
                            text = if (showChapterPicker) "তালিকা বন্ধ" else "অধ্যায় বাছুন",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                AnimatedVisibility(visible = showChapterPicker) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(
                            items = availableChapters,
                            key = { "ai_pick_${it.id}" },
                            contentType = { "ai_pick_chapter_chip" },
                        ) { ch ->
                            SelectableChoiceChip(
                                label = "${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}. ${ch.titleBn}",
                                selected = ch.id == selectedChapterId,
                                onClick = {
                                    onSelectChapterForAi(ch.id)
                                    showChapterPicker = false
                                },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showModeControls) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revision_ai_inline_mode_panel"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "AI ইঞ্জিন ও মোড",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(
                                onClick = onOpenAiSettings,
                                modifier = Modifier.testTag("revision_ai_open_settings"),
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সব সেটিংস", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SelectableChoiceChip(
                                label = "Firebase AI",
                                selected = !aiModeStatus.preferOfflineMode &&
                                    aiModeStatus.engineMode == AiEngineMode.FIREBASE_AI_LOGIC,
                                onClick = { onSelectEngineMode(AiEngineMode.FIREBASE_AI_LOGIC) },
                            )
                            SelectableChoiceChip(
                                label = "নিজস্ব API Key",
                                selected = !aiModeStatus.preferOfflineMode &&
                                    aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY,
                                onClick = { onSelectEngineMode(AiEngineMode.CUSTOM_API_KEY) },
                            )
                            SelectableChoiceChip(
                                label = "অফলাইন",
                                selected = aiModeStatus.preferOfflineMode,
                                onClick = { onSetOfflineMode(true) },
                            )
                        }

                        Text(
                            text = "মডেল নির্বাচন",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AiModelSelection.entries.forEach { selection ->
                                SelectableChoiceChip(
                                    label = selection.shortLabelBn(),
                                    selected = aiModeStatus.modelSelection == selection,
                                    onClick = { onSelectModel(selection) },
                                )
                            }
                        }
                    }
                }
            }

            if (!aiModeStatus.isAiActive) {
                Text(
                    text = if (aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। AI রিভিশন শিট ও রিকল প্রশ্নোত্তর পেতে অনলাইন মোড চালু করুন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত, তবে Key দেওয়া নেই। 'সব সেটিংস' থেকে Key দিন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (aiModeStatus.preferOfflineMode) {
                        Button(
                            onClick = { onSetOfflineMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("revision_ai_enable_online"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI চালু করুন")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("AI সেটিংস")
                    }
                }
            } else {
                when (guideState) {
                    is AiTaskState.Idle -> {
                        OutlinedTextField(
                            value = focusHint,
                            onValueChange = { focusHint = it },
                            label = { Text("রিভিশন ফোকাস বা নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = {
                                Text(
                                    if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                        "যেমন: মূল সূত্র ও সৃজনশীল অংশ দ্রুত ঝালাই করো"
                                    } else {
                                        "যেমন: পরীক্ষার আগে ২ দিনের বই রিভিশন ক্রম সাজাও"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revision_ai_hint_input"),
                        )
                        Button(
                            onClick = {
                                revealedAnswers.clear()
                                onGenerateGuide(focusHint, false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("revision_ai_generate_button"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                    "AI অধ্যায় রিভিশন শিট তৈরি করুন"
                                } else {
                                    "AI বই ভিত্তিক রিভিশন গাইড তৈরি করুন"
                                }
                            )
                        }
                    }

                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = "AI আপনার নোট, দুর্বল প্রশ্ন ও টপিক বিশ্লেষণ করে রিভিশন শিট তৈরি করছে...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = guideState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onGenerateGuide(focusHint, true) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("আবার চেষ্টা")
                                    }
                                    OutlinedButton(
                                        onClick = { showModeControls = true },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("ইঞ্জিন / মডেল বদলান")
                                    }
                                }
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        val guide = guideState.data
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("revision_ai_result_box"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Text(
                                        text = guide.headlineBn,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = guide.priorityFocusBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = textMerge.bodyTextAlign,
                                    )
                                }
                            }

                            if (guide.keyTakeaways.isNotEmpty()) {
                                Text(
                                    text = "মূল রিভিশন পয়েন্টসমূহ",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    guide.keyTakeaways.forEachIndexed { index, point ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(10.dp),
                                            ) {
                                                Text(
                                                    text = "${GuidanceEngine.toBanglaDigits(index + 1)}.",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = point,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    textAlign = textMerge.bodyTextAlign,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (guide.selfCheckPrompts.isNotEmpty()) {
                                Text(
                                    text = "অ্যাক্টিভ রিকল যাচাই (ট্যাপ করে উত্তর দেখুন)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                guide.selfCheckPrompts.forEachIndexed { idx, item ->
                                    val isRevealed = revealedAnswers[idx] == true
                                    Surface(
                                        onClick = { revealedAnswers[idx] = !isRevealed },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("revision_recall_item_$idx"),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "প্রশ্ন ${GuidanceEngine.toBanglaDigits(idx + 1)}: ${item.questionBn}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = if (isRevealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                    contentDescription = if (isRevealed) "উত্তর লুকান" else "উত্তর দেখুন",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            AnimatedVisibility(visible = isRevealed) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(
                                                        text = "উত্তর: ${item.answerBn}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (guide.examTrapTipBn.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "পরীক্ষার সতর্কতা: ${guide.examTrapTipBn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        revealedAnswers.clear()
                                        onGenerateGuide(focusHint, true)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("নতুন করে সাজান")
                                }
                                TextButton(
                                    onClick = onClearGuide,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("বন্ধ করুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterRevisionCard(
    chapter: ChapterEntity,
    subject: SubjectEntity?,
    record: ChapterRevisionRecord?,
    completedTopicCount: Int,
    totalTopicCount: Int,
    flashcardCount: Int,
    needsRevisionQuestionCount: Int,
    isSelectedForAi: Boolean,
    onLogRevision: (RevisionConfidence) -> Unit,
    onResetRevision: () -> Unit,
    onRunAiGuide: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenChapter: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val revCount = record?.revisionCount ?: 0

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = if (isSelectedForAi) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            studyCardBorder()
        },
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("revision_chapter_card_${chapter.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (subject != null) {
                        Text(
                            text = subject.nameBn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        PaperBadge(label = subject.paperLabel)
                    }
                    ChapterPriorityBadge(priorityLevel = chapter.priorityLevel)
                }

                if (revCount > 0 && record != null) {
                    val badgeBg = when (record.confidence) {
                        RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.errorContainer
                        RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
                        RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val badgeFg = when (record.confidence) {
                        RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.onErrorContainer
                        RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
                        RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                    ) {
                        Text(
                            text = "${record.confidence.shortBn} • ${GuidanceEngine.toBanglaDigits(revCount)}বার",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "রিভিশন বাকি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (totalTopicCount > 0) {
                    Text(
                        text = "টপিক: ${GuidanceEngine.toBanglaDigits(completedTopicCount)}/${GuidanceEngine.toBanglaDigits(totalTopicCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chapter.noteText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            Icons.Filled.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "নোট সংরক্ষিত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (flashcardCount > 0) {
                    Text(
                        text = "ফ্ল্যাশকার্ড: ${GuidanceEngine.toBanglaDigits(flashcardCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (needsRevisionQuestionCount > 0) {
                    Text(
                        text = "ভুল/রিভিশন প্রশ্ন: ${GuidanceEngine.toBanglaDigits(needsRevisionQuestionCount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (record != null && record.lastRevisedAtMs > 0L) {
                    Text(
                        text = "সর্বশেষ: ${formatRevisionTimeBn(record.lastRevisedAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Confidence / Log Buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                RevisionConfidence.entries.forEach { conf ->
                    val isCurrent = revCount > 0 && record?.confidence == conf
                    val chipBg = when {
                        isCurrent && conf == RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.errorContainer
                        isCurrent && conf == RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
                        isCurrent && conf == RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    }
                    val chipFg = when {
                        isCurrent && conf == RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.onErrorContainer
                        isCurrent && conf == RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
                        isCurrent && conf == RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        onClick = { onLogRevision(conf) },
                        shape = RoundedCornerShape(10.dp),
                        color = chipBg,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) chipFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("rev_log_${chapter.id}_${conf.name}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = conf.shortBn,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = chipFg,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (revCount > 0) {
                    IconButton(
                        onClick = onResetRevision,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "রিভিশন রিসেট করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Action Links
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onRunAiGuide,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rev_ch_ai_${chapter.id}"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI শিট", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenQuiz,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rev_ch_quiz_${chapter.id}"),
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কুইজ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                TextButton(
                    onClick = onOpenChapter,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rev_ch_open_${chapter.id}"),
                ) {
                    Text("অধ্যায় খুলুন", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookRevisionCard(
    subject: SubjectEntity,
    totalChapters: Int,
    revisedChapters: Int,
    masteredChapters: Int,
    weakChapters: Int,
    notesCount: Int,
    weakQuestionsCount: Int,
    onViewBookChapters: () -> Unit,
    onLogWholeBookRevision: (RevisionConfidence) -> Unit,
    onRunBookAiGuide: () -> Unit,
    onOpenBookQuiz: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val fraction = if (totalChapters > 0) revisedChapters.toFloat() / totalChapters.toFloat() else 0f
    val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("revision_book_card_${subject.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = subject.nameBn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PaperBadge(label = subject.paperLabel)
                    }
                    Text(
                        text = "${subject.category} • বিষয় কোড: ${subject.codeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${GuidanceEngine.toBanglaDigits(percent)}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                strokeCap = StrokeCap.Round,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "রিভিশন: ${GuidanceEngine.toBanglaDigits(revisedChapters)}/${GuidanceEngine.toBanglaDigits(totalChapters)} অধ্যায়",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "আয়ত্ত: ${GuidanceEngine.toBanglaDigits(masteredChapters)}টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (weakChapters > 0) {
                    Text(
                        text = "দুর্বল: ${GuidanceEngine.toBanglaDigits(weakChapters)}টি",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = "নোট: ${GuidanceEngine.toBanglaDigits(notesCount)}টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (weakQuestionsCount > 0) {
                    Text(
                        text = "বাকি প্রশ্ন: ${GuidanceEngine.toBanglaDigits(weakQuestionsCount)}টি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onViewBookChapters,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rev_book_chapters_${subject.id}"),
                ) {
                    Text("অধ্যায়সমূহ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRunBookAiGuide,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rev_book_ai_${subject.id}"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI বই গাইড", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { onLogWholeBookRevision(RevisionConfidence.MASTERED) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("rev_book_mark_done_${subject.id}"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুরো বই রিভিশন ✓", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenBookQuiz,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rev_book_quiz_${subject.id}"),
                ) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("বই কুইজ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

private fun formatRevisionTimeBn(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "এখনো হয়নি"
    val diffDays = TimeUnit.MILLISECONDS.toDays((nowMs - timestampMs).coerceAtLeast(0L)).toInt()
    return when {
        diffDays <= 0 -> "আজ"
        diffDays == 1 -> "গতকাল"
        diffDays < 7 -> "${GuidanceEngine.toBanglaDigits(diffDays)} দিন আগে"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestampMs))
    }
}

private fun AiModelSelection.shortLabelBn(): String = when (this) {
    AiModelSelection.AUTO -> "অটো"
    AiModelSelection.GEMINI_4_HYDROGEN -> "4 Hydrogen"
    AiModelSelection.GEMINI_3_8_FLASH -> "3.8 Flash"
    AiModelSelection.GEMINI_3_5_FLASH_LITE -> "3.5 Lite"
    AiModelSelection.GEMINI_4_ARGON -> "4 Argon"
}
