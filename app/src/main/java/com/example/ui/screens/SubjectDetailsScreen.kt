package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionItem
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.ChapterPriority
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectDifficultySelectorRow
import com.example.ui.components.VerificationBadge
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge

private enum class ChapterPriorityFilter(val labelBn: String) {
    ALL("সবগুলো"),
    BOARD_FOCUS("বোর্ড ফোকাস"),
    IMPORTANT("গুরুত্বপূর্ণ"),
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val context = LocalContext.current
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
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("অধ্যায় যোগ") },
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("add_chapter_fab"),
                )
            }
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .testTag("subject_details_screen"),
        ) {
            item(key = "subject_details_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        BackNavigationButton(onClick = onBack)
                        if (subject != null) {
                            Column(modifier = Modifier.padding(start = 4.dp)) {
                                Text(
                                    text = subject.nameBn,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    PaperBadge(label = subject.paperLabel)
                                    Text(
                                        text = "কোড: ${subject.codeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    InfoIconButton(onClick = { showInfoDialog = true })
                }
            }

            if (subject == null) {
                item(key = "subject_missing_empty", contentType = "empty_card") {
                    EmptyStateCard(
                        icon = Icons.Filled.MenuBook,
                        title = "বিষয়টি খুঁজে পাওয়া যায়নি",
                        subtitle = "সম্ভবত বিষয়টি মুছে ফেলা হয়েছে।",
                    )
                }
            } else {
                item(key = "subject_overview_card", contentType = "overview_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = studyCardColors(),
                        border = studyCardBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .studyCardGlow(20.dp),
                    ) {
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_subject_syllabus_button"),
                                ) {
                                    Icon(Icons.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("সিলেবাস দেখুন")
                                }
                                Button(
                                    onClick = { onOpenQuiz(subject.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_subject_quiz_button"),
                                ) {
                                    Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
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
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chapters_search_input"),
                    )
                }

                item(key = "subject_chapters_filters_ai", contentType = "filter_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ChapterPriorityFilter.entries.forEach { filter ->
                                SelectableChoiceChip(
                                    label = filter.labelBn,
                                    selected = priorityFilter == filter,
                                    onClick = { priorityFilter = filter },
                                )
                            }
                        }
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
                            icon = Icons.Filled.MenuBook,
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
            isSignedIn = uiState.aiModeStatus.isSignedIn,
            authActionBusy = uiState.authActionBusy,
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
            onSignIn = { viewModel.signInWithGoogle(context) },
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
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("chapter_card_${chapter.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("toggle_chapter_${chapter.id}"),
                ) {
                    Icon(
                        imageVector = if (chapter.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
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
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.EditNote,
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
                            imageVector = if (chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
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
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "অধ্যায় মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChapterBottomSheet(
    subject: SubjectEntity,
    existingChapters: List<ChapterEntity>,
    isAiAvailable: Boolean,
    preferOfflineMode: Boolean,
    isSignedIn: Boolean,
    authActionBusy: Boolean,
    suggestionState: AiTaskState<List<com.example.domain.ChapterDraftItem>>,
    onDismiss: () -> Unit,
    onAddManual: (Int, String, String) -> Unit,
    onRequestSuggestions: (String, Boolean) -> Unit,
    onToggleDraft: (String) -> Unit,
    onApproveDrafts: () -> Unit,
    onClearDrafts: () -> Unit,
    onSignIn: () -> Unit,
    onOpenAiSettings: () -> Unit,
    quickSuggestionState: AiTaskState<AiContextSuggestionBundle> = AiTaskState.Idle,
    onRequestQuickSuggestions: (() -> Unit)? = null,
    onApplyQuickSuggestion: ((AiSuggestionItem) -> Unit)? = null,
    onDismissQuickSuggestions: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val nextNum = remember(existingChapters) { (existingChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1 }
    var chapterNumText by remember { mutableStateOf(nextNum.toString()) }
    var chapterTitle by remember { mutableStateOf("") }
    var chapterSummary by remember { mutableStateOf("") }
    var aiHint by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("অধ্যায় যোগ করুন", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${subject.nameBn} (${subject.paperLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                }
            }

            if (onRequestQuickSuggestions != null && onApplyQuickSuggestion != null && onDismissQuickSuggestions != null) {
                AiSuggestionButton(
                    label = "AI Suggestion (১-ট্যাপে যোগ)",
                    isLoading = quickSuggestionState is AiTaskState.Loading,
                    onClick = onRequestQuickSuggestions,
                    testTag = "sheet_chapter_ai_suggestion_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                AiSuggestionPreviewCard(
                    state = quickSuggestionState,
                    onRefresh = onRequestQuickSuggestions,
                    onDismiss = onDismissQuickSuggestions,
                    onApplyItem = onApplyQuickSuggestion,
                    testTagPrefix = "sheet_chapter",
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SelectableChoiceChip(
                    label = "নিজে লিখুন",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f),
                )
                SelectableChoiceChip(
                    label = "AI সাজেশন",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f),
                )
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = chapterNumText,
                    onValueChange = { raw ->
                        chapterNumText = GuidanceEngine.normalizeDigitsToAscii(raw).filter { it.isDigit() }
                    },
                    label = { Text("অধ্যায় নম্বর") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text("অধ্যায়ের শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_chapter_title_input"),
                )
                OutlinedTextField(
                    value = chapterSummary,
                    onValueChange = { chapterSummary = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = chapterTitle.trim().isNotEmpty(),
                    onClick = {
                        val num = maxOf(1, chapterNumText.toIntOrNull() ?: nextNum)
                        onAddManual(num, chapterTitle.trim(), chapterSummary.trim())
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_manual_chapter_button"),
                ) {
                    Text("অধ্যায় সংরক্ষণ করুন")
                }
            } else {
                OutlinedTextField(
                    value = aiHint,
                    onValueChange = { aiHint = it },
                    label = { Text("নির্দেশনা (ঐচ্ছিক, যেমন: শর্ট সিলেবাস)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isAiAvailable) {
                    Text(
                        text = if (preferOfflineMode) {
                            "অফলাইন মোড চালু আছে। AI সাজেশন পেতে AI মোড সেটিংস খুলুন।"
                        } else {
                            "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onOpenAiSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("AI মোড সেটিংস খুলুন")
                    }
                } else {
                    when (suggestionState) {
                        is AiTaskState.Idle -> {
                            Button(
                                onClick = { onRequestSuggestions(aiHint, false) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("অনুপস্থিত অধ্যায়ের সাজেশন আনুন")
                            }
                        }
                        is AiTaskState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("অধ্যায়গুলো খোঁজা হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiTaskState.Error -> {
                            Text(suggestionState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onRequestSuggestions(aiHint, true) }) {
                                Text("আবার চেষ্টা করুন")
                            }
                        }
                        is AiTaskState.Success -> {
                            suggestionState.data.forEach { draft ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = studyCardContainerColor(),
                                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleDraft(draft.id) },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Checkbox(
                                            checked = draft.isSelected,
                                            onCheckedChange = { onToggleDraft(draft.id) },
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(draft.chapterNumber)}: ${draft.titleBn}",
                                                style = MaterialTheme.typography.labelLarge,
                                            )
                                            if (draft.summaryBn.isNotBlank()) {
                                                Text(
                                                    text = draft.summaryBn,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onClearDrafts, modifier = Modifier.weight(1f)) {
                                    Text("বাতিল")
                                }
                                Button(
                                    enabled = suggestionState.data.any { it.isSelected },
                                    onClick = onApproveDrafts,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("অনুমোদন ও সেভ")
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
