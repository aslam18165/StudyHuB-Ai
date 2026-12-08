package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.ChapterPriority
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterListSkeleton
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectDifficultySelectorRow
import com.example.ui.components.VerificationBadge
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyHeroBentoPanel
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.theme.LocalStudyTextMerge

private enum class ChapterPriorityFilter(val labelBn: String) {
    ALL("সবগুলো"),
    BOARD_FOCUS("বোর্ড ফোকাস"),
    IMPORTANT("গুরুত্বপূর্ণ"),
}

@Composable
fun SubjectDetailsScreen(
    subjectId: Long,
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenSyllabus: (Long) -> Unit,
    onOpenQuiz: (Long) -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val subject = remember(uiState.subjects, subjectId) {
        uiState.subjects.firstOrNull { it.id == subjectId }
    }
    val stat = remember(uiState.subjectsWithStats, subjectId) {
        uiState.subjectsWithStats.firstOrNull { it.subject.id == subjectId }
    }
    val chapters = remember(uiState.chapters, subjectId) {
        uiState.chapters
            .filter { it.subjectId == subjectId }
            .sortedWith(compareBy<ChapterEntity> { it.orderIndex }.thenBy { it.chapterNumber })
    }
    val topicsByChapter = remember(uiState.topics) {
        uiState.topics.groupBy { it.chapterId }
    }

    var searchQuery by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf(ChapterPriorityFilter.ALL) }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    val chaptersCtxSugState = uiState.suggestionStateFor(AiSuggestionSurface.CHAPTERS, scopeId = subjectId)

    val filteredChapters = remember(chapters, searchQuery, priorityFilter) {
        val query = searchQuery.trim().lowercase()
        chapters.filter { ch ->
            val matchesPriority = when (priorityFilter) {
                ChapterPriorityFilter.ALL -> true
                ChapterPriorityFilter.BOARD_FOCUS -> ch.priorityLevel == ChapterPriority.BOARD_FOCUS
                ChapterPriorityFilter.IMPORTANT -> ch.priorityLevel == ChapterPriority.IMPORTANT
            }
            val matchesQuery = query.isEmpty() ||
                ch.titleBn.lowercase().contains(query) ||
                ch.summaryBn.lowercase().contains(query) ||
                ch.chapterNumber.toString().contains(query)
            matchesPriority && matchesQuery
        }
    }

    val textMerge = LocalStudyTextMerge.current

    Scaffold(
        floatingActionButton = {
            if (subject != null) {
                ExtendedFloatingActionButton(
                    onClick = { showAddChapterSheet = true },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("অধ্যায় যোগ") },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .pressScaleFeedback()
                        .testTag("add_chapter_fab"),
                )
            }
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("subject_details_screen"),
        ) {
            item(key = "subject_details_header", contentType = "header") {
                StudyModernTopBar(
                    title = subject?.nameBn ?: "বিষয়ের বিবরণ",
                    subtitle = subject?.let { "${it.paperLabel} • কোড: ${it.codeLabel}" },
                    leading = { BackNavigationButton(onClick = onBack) },
                    trailing = {
                        if (subject != null) {
                            PaperBadge(label = subject.paperLabel)
                        }
                        InfoIconButton(onClick = { showInfoDialog = true })
                    },
                )
            }

            if (!uiState.isSeeded) {
                item(key = "subject_chapters_skeleton", contentType = "skeleton") {
                    ChapterListSkeleton()
                }
            } else if (subject == null) {
                item(key = "subject_missing_empty", contentType = "empty_card") {
                    EmptyStateCard(
                        icon = Icons.Outlined.MenuBook,
                        title = "বিষয়টি খুঁজে পাওয়া যায়নি",
                        subtitle = "সম্ভবত বিষয়টি মুছে ফেলা হয়েছে।",
                    )
                }
            } else {
                item(key = "subject_overview_card", contentType = "overview_card") {
                    StudyHeroBentoPanel(cornerRadius = 26.dp) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            val progress = stat?.progressFraction ?: 0f
                            val percent = stat?.progressPercent ?: 0
                            LabeledProgressBar(
                                progress = progress,
                                percent = percent,
                                label = "অধ্যায় সম্পন্ন ${GuidanceEngine.toBanglaDigits(stat?.completedChapters ?: 0)}/${GuidanceEngine.toBanglaDigits(stat?.totalChapters ?: chapters.size)}",
                            )

                            SubjectDifficultySelectorRow(
                                manualDifficulty = stat?.manualDifficulty ?: GuidanceEngine.defaultDifficultyForSubject(subject),
                                effectiveDifficulty = stat?.effectiveDifficulty ?: GuidanceEngine.defaultDifficultyForSubject(subject),
                                autoReasonBn = stat?.difficultyAutoNoteBn.orEmpty(),
                                onSelectDifficulty = { diff ->
                                    viewModel.setSubjectDifficulty(subject.id, diff)
                                },
                                subjectId = subject.id,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenSyllabus(subject.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback()
                                        .testTag("open_subject_syllabus_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("সিলেবাস দেখুন")
                                }
                                Button(
                                    onClick = { onOpenQuiz(subject.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback()
                                        .testTag("open_subject_quiz_button"),
                                ) {
                                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("বিষয়ভিত্তিক কুইজ")
                                }
                            }
                        }
                    }
                }

                item(key = "subject_chapters_search", contentType = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("অধ্যায় খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chapters_search_input"),
                    )
                }

                item(key = "subject_chapters_filters_ai", contentType = "filter_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudySegmentedPillBar(
                            items = ChapterPriorityFilter.entries,
                            selectedItem = priorityFilter,
                            labelProvider = { it.labelBn },
                            onSelect = { priorityFilter = it },
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "অধ্যায় ঘাটতি ও অগ্রাধিকার বিশ্লেষণ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            AiSuggestionButton(
                                label = "AI Suggestion",
                                isLoading = chaptersCtxSugState is AiTaskState.Loading,
                                onClick = {
                                    viewModel.requestContextualAiSuggestions(
                                        surface = AiSuggestionSurface.CHAPTERS,
                                        scopeId = subject.id,
                                    )
                                },
                                testTag = "subject_chapters_ai_suggestion_button",
                            )
                        }

                        AiSuggestionPreviewCard(
                            state = chaptersCtxSugState,
                            onRefresh = {
                                viewModel.requestContextualAiSuggestions(
                                    surface = AiSuggestionSurface.CHAPTERS,
                                    scopeId = subject.id,
                                    forceRefresh = true,
                                )
                            },
                            onDismiss = {
                                viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.CHAPTERS)
                            },
                            onApplyItem = { item ->
                                viewModel.applyContextualAiSuggestion(AiSuggestionSurface.CHAPTERS, item)
                            },
                            testTagPrefix = "subject_chapters",
                        )
                    }
                }

                if (filteredChapters.isEmpty()) {
                    item(key = "subject_chapters_empty", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = "কোনো অধ্যায় পাওয়া যায়নি",
                            subtitle = "'অধ্যায় যোগ' বাটনে ট্যাপ করে নতুন অধ্যায় বা AI সাজেশন যুক্ত করুন।",
                        )
                    }
                } else {
                    items(
                        items = filteredChapters,
                        key = { it.id },
                        contentType = { "chapter_card" },
                    ) { chapter ->
                        val chTopics = topicsByChapter[chapter.id].orEmpty()
                        val doneTopics = remember(chTopics) { chTopics.count { it.isCompleted } }
                        ChapterRowCard(
                            chapter = chapter,
                            totalTopics = chTopics.size,
                            completedTopics = doneTopics,
                            onClick = { onOpenChapter(chapter.id) },
                            onToggleComplete = {
                                viewModel.toggleChapterCompleted(chapter.id, !chapter.isCompleted)
                            },
                            onToggleBookmark = {
                                viewModel.toggleChapterBookmarked(chapter.id, !chapter.isBookmarked)
                            },
                            onDelete = { chapterToDelete = chapter },
                        )
                    }
                }
            }
        }
    }

    if (subject != null && showAddChapterSheet) {
        val scopedSug = uiState.chapterSuggestionState
        val activeState = if (scopedSug.targetId == subject.id) scopedSug.state else AiTaskState.Idle
        AddChapterBottomSheet(
            subject = subject,
            existingChapters = chapters,
            isAiAvailable = uiState.aiModeStatus.isAiActive,
            preferOfflineMode = uiState.aiModeStatus.preferOfflineMode,
            suggestionState = activeState,
            onDismiss = { showAddChapterSheet = false },
            onAddManual = { num, title, summary ->
                viewModel.addChapter(subject.id, num, title, summary)
                showAddChapterSheet = false
            },
            onRequestSuggestions = { hint, force ->
                viewModel.requestChapterSuggestions(subject, chapters, hint, force)
            },
            onToggleDraft = { draftId ->
                viewModel.toggleChapterDraftSelection(subject.id, draftId)
            },
            onApproveDrafts = {
                viewModel.approveAndSaveChapterDrafts(subject.id)
                showAddChapterSheet = false
            },
            onClearDrafts = { viewModel.clearChapterSuggestions() },
            onOpenAiSettings = {
                showAddChapterSheet = false
                onOpenAiSettings()
            },
            quickSuggestionState = chaptersCtxSugState,
            onRequestQuickSuggestions = {
                viewModel.requestContextualAiSuggestions(
                    surface = AiSuggestionSurface.CHAPTERS,
                    scopeId = subject.id,
                )
            },
            onApplyQuickSuggestion = { item ->
                viewModel.applyContextualAiSuggestion(AiSuggestionSurface.CHAPTERS, item)
            },
            onDismissQuickSuggestions = {
                viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.CHAPTERS)
            },
        )
    }

    ConfirmDestructiveDialog(
        open = chapterToDelete != null,
        title = "অধ্যায় মুছে ফেলবেন?",
        message = chapterToDelete?.let {
            "অধ্যায় ${GuidanceEngine.toBanglaDigits(it.chapterNumber)}: '${it.titleBn}' এবং এর সকল টপিক, নোট ও প্রশ্ন মুছে যাবে।"
        }.orEmpty(),
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { chapterToDelete = null },
        onConfirm = {
            chapterToDelete?.let { viewModel.deleteChapter(it.id) }
            chapterToDelete = null
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "অধ্যায় ব্যবস্থাপনা",
        items = listOf(
            "অধ্যায় সম্পূর্ণ করা" to "বাম পাশের বৃত্তে ট্যাপ করলে অধ্যায় ও এর সব টপিক সম্পন্ন হিসেবে সংরক্ষিত হয়।",
            "গুরুত্ব ও যাচাই" to "অধ্যায়ের ভেতরে গিয়ে 'বোর্ড ফোকাস' ট্যাগ এবং 'যাচাইকৃত' অবস্থা নির্ধারণ করতে পারবেন।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterRowCard(
    chapter: ChapterEntity,
    totalTopics: Int,
    completedTopics: Int,
    onClick: () -> Unit,
    onToggleComplete: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_card_${chapter.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_chapter_${chapter.id}"),
            ) {
                Icon(
                    imageVector = if (chapter.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (chapter.isCompleted) "অসম্পন্ন করুন" else "সম্পন্ন করুন",
                    tint = if (chapter.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (chapter.summaryBn.isNotBlank()) {
                    Text(
                        text = chapter.summaryBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = textMerge.bodyTextAlign,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    VerificationBadge(status = chapter.verificationStatus)
                    ChapterPriorityBadge(priorityLevel = chapter.priorityLevel)
                    if (totalTopics > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "টপিক ${GuidanceEngine.toBanglaDigits(completedTopics)}/${GuidanceEngine.toBanglaDigits(totalTopics)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (chapter.noteText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "নোট আছে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }

            Column {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("bookmark_chapter_${chapter.id}"),
                ) {
                    Icon(
                        imageVector = if (chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "বুকমার্ক",
                        tint = if (chapter.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_chapter_${chapter.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "অধ্যায় মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
