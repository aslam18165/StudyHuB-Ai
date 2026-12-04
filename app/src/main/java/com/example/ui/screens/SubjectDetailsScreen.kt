package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChapterDraftItem
import com.example.data.local.ChapterEntity
import com.example.data.local.ChapterPriority
import com.example.data.local.SubjectEntity
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailsScreen(
    subjectId: Long,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenSyllabus: (Long) -> Unit,
    onOpenMaterials: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val subject by viewModel.observeSubject(subjectId).collectAsStateWithLifecycle(initialValue = null)
    val chapters by viewModel.observeChaptersForSubject(subjectId).collectAsStateWithLifecycle(initialValue = emptyList())
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val chapterSuggestionScoped by viewModel.chapterSuggestionState.collectAsStateWithLifecycle()
    val chapterSuggestionState = chapterSuggestionScoped.stateFor(subjectId)

    var searchQuery by remember { mutableStateOf("") }
    var priorityFilter by remember { mutableStateOf("ALL") }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var chapterToDelete by remember { mutableStateOf<ChapterEntity?>(null) }

    val filteredChapters = remember(chapters, searchQuery, priorityFilter) {
        val byQuery = if (searchQuery.isBlank()) chapters
        else chapters.filter {
            it.titleBn.contains(searchQuery.trim(), ignoreCase = true) ||
                it.summaryBn.contains(searchQuery.trim(), ignoreCase = true)
        }
        when (priorityFilter) {
            ChapterPriority.BOARD_FOCUS -> byQuery.filter { it.priorityLevel == ChapterPriority.BOARD_FOCUS }
            ChapterPriority.IMPORTANT -> byQuery.filter {
                it.priorityLevel == ChapterPriority.IMPORTANT || it.priorityLevel == ChapterPriority.BOARD_FOCUS
            }
            else -> byQuery
        }
    }

    val topicsByChapter = remember(allTopics) { allTopics.groupBy { it.chapterId } }
    val subjectTopics = remember(chapters, topicsByChapter) {
        chapters.flatMap { topicsByChapter[it.id].orEmpty() }
    }
    val completedCount = chapters.count { it.isCompleted }
    val completedTopicCount = subjectTopics.count { it.isCompleted }
    val bookmarkedCount = chapters.count { it.isBookmarked }
    val notesCount = chapters.count { it.noteText.isNotBlank() }
    val progressFraction = when {
        subjectTopics.isNotEmpty() -> completedTopicCount.toFloat() / subjectTopics.size.toFloat()
        chapters.isNotEmpty() -> completedCount.toFloat() / chapters.size.toFloat()
        else -> 0f
    }
    val progressPercent = (progressFraction * 100f).toInt().coerceIn(0, 100)

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = subject?.nameBn ?: "বিষয়ের বিবরণ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        subject?.let {
                            Text(
                                text = "${it.paperLabel} • ${it.category}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddChapterSheet = true },
                modifier = Modifier.testTag("add_chapter_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "নতুন অধ্যায় যোগ করুন")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Subject Stats & Progress Header
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                subject?.let { PaperBadge(label = it.paperLabel) }
                                Text(
                                    text = "সম্পন্ন ${toBanglaDigits(completedCount)}/${toBanglaDigits(chapters.size)} অধ্যায়",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            LabeledProgressBar(
                                progress = progressFraction,
                                percent = progressPercent,
                                label = "বিষয়ভিত্তিক অগ্রগতি"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "বুকমার্ক: ${toBanglaDigits(bookmarkedCount)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "সংরক্ষিত নোট: ${toBanglaDigits(notesCount)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenSyllabus(subjectId) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("subject_to_syllabus_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("বিস্তারিত সিলেবাস")
                                }
                                OutlinedButton(
                                    onClick = onOpenMaterials,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("subject_to_materials_button")
                                ) {
                                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("নোট ও বুকমার্ক")
                                }
                            }
                        }
                    }
                }

                // Chapter Section Header + Search & Priority Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "অধ্যায় তালিকা",
                            badgeText = "${toBanglaDigits(filteredChapters.size)}টি"
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chapter_search_input"),
                            placeholder = { Text("অধ্যায় খুঁজুন...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "অধ্যায় খুঁজুন") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "মুছুন")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to "সবগুলো",
                                ChapterPriority.BOARD_FOCUS to "বোর্ড ফোকাস",
                                ChapterPriority.IMPORTANT to "গুরুত্বপূর্ণ"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = priorityFilter == key,
                                    onClick = { priorityFilter = key },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("subject_priority_filter_$key")
                                )
                            }
                        }
                    }
                }

                if (filteredChapters.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "কোনো অধ্যায় পাওয়া যায়নি",
                            subtitle = "'+' বোতাম থেকে নিজে বা AI সাজেশনের মাধ্যমে অধ্যায় যোগ করুন।"
                        )
                    }
                } else {
                    items(filteredChapters, key = { it.id }) { chapter ->
                        val chapterTopics = topicsByChapter[chapter.id].orEmpty()
                        val topicCount = chapterTopics.size
                        val doneTopics = chapterTopics.count { it.isCompleted }
                        ChapterRowCard(
                            chapter = chapter,
                            topicCount = topicCount,
                            completedTopicCount = doneTopics,
                            onClick = { onOpenChapter(chapter.id) },
                            onToggleComplete = { checked ->
                                viewModel.toggleChapterCompleted(chapter.id, checked)
                            },
                            onToggleBookmark = {
                                viewModel.toggleChapterBookmarked(chapter.id, !chapter.isBookmarked)
                            },
                            onDeleteClick = {
                                chapterToDelete = chapter
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddChapterSheet) {
        AddChapterBottomSheet(
            subject = subject,
            existingChapters = chapters,
            suggestedNumber = (chapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1,
            isAiAvailable = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
            preferOfflineMode = apiKeyStatus.preferOfflineMode,
            suggestionState = chapterSuggestionState,
            onDismiss = {
                viewModel.clearChapterSuggestions()
                showAddChapterSheet = false
            },
            onSaveManual = { number, title, summary ->
                viewModel.addChapter(subjectId, number, title, summary)
                viewModel.clearChapterSuggestions()
                showAddChapterSheet = false
            },
            onRequestAiSuggestions = { hint ->
                subject?.let { sub ->
                    viewModel.requestChapterSuggestions(sub, chapters, hint)
                }
            },
            onToggleDraftSelection = { draftId ->
                viewModel.toggleChapterDraftSelection(subjectId, draftId)
            },
            onApproveSelectedDrafts = {
                viewModel.approveAndSaveChapterDrafts(subjectId)
                showAddChapterSheet = false
            },
            onClearDrafts = { viewModel.clearChapterSuggestions() },
            onOpenApiKeySettings = {
                showAddChapterSheet = false
                onOpenApiKeySettings()
            }
        )
    }

    chapterToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { chapterToDelete = null },
            title = { Text("অধ্যায় মুছে ফেলবেন?") },
            text = {
                Text(
                    "\"অধ্যায় ${toBanglaDigits(target.chapterNumber)}: ${target.titleBn}\" এবং এর ভেতরের সব টপিক ও নোট স্থায়ীভাবে মুছে যাবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteChapter(target.id)
                        chapterToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_chapter_button")
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { chapterToDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun ChapterRowCard(
    chapter: ChapterEntity,
    topicCount: Int,
    completedTopicCount: Int,
    onClick: () -> Unit,
    onToggleComplete: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("chapter_card_${chapter.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = chapter.isCompleted,
                onCheckedChange = onToggleComplete,
                modifier = Modifier.testTag("chapter_complete_checkbox_${chapter.id}")
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "অধ্যায় ${toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (chapter.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (chapter.summaryBn.isNotBlank()) {
                    Text(
                        text = chapter.summaryBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChapterPriorityBadge(priorityLevel = chapter.priorityLevel)
                    VerificationBadge(status = chapter.verificationStatus)
                    if (topicCount > 0) {
                        Text(
                            text = "টপিক ${toBanglaDigits(completedTopicCount)}/${toBanglaDigits(topicCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (chapter.noteText.isNotBlank()) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = "নোট সংরক্ষিত আছে",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("chapter_bookmark_button_${chapter.id}")
                ) {
                    Icon(
                        imageVector = if (chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (chapter.isBookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                        tint = if (chapter.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("chapter_delete_button_${chapter.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "অধ্যায় মুছে ফেলুন",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChapterBottomSheet(
    subject: SubjectEntity?,
    existingChapters: List<ChapterEntity>,
    suggestedNumber: Int,
    isAiAvailable: Boolean,
    preferOfflineMode: Boolean,
    suggestionState: AiTaskState<List<ChapterDraftItem>>,
    onDismiss: () -> Unit,
    onSaveManual: (number: Int, title: String, summary: String) -> Unit,
    onRequestAiSuggestions: (hint: String) -> Unit,
    onToggleDraftSelection: (String) -> Unit,
    onApproveSelectedDrafts: () -> Unit,
    onClearDrafts: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Manual, 1 = AI Suggest
    var numberText by remember(subject?.id, suggestedNumber) { mutableStateOf(suggestedNumber.toString()) }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var aiHint by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "নতুন অধ্যায় যোগ করুন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            subject?.let {
                Text(
                    text = "${it.nameBn} (${it.paperLabel})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    leadingIcon = {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("নিজে লিখুন") },
                    modifier = Modifier.testTag("add_chapter_manual_tab")
                )
                FilterChip(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    leadingIcon = {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("AI দিয়ে সাজেশন") },
                    modifier = Modifier.testTag("add_chapter_ai_tab")
                )
            }

            if (selectedMode == 0) {
                OutlinedTextField(
                    value = numberText,
                    onValueChange = { numberText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("অধ্যায় নম্বর") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("অধ্যায়ের শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_chapter_title_input")
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val num = numberText.toIntOrNull() ?: suggestedNumber
                            if (title.isNotBlank()) onSaveManual(num, title, summary)
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_manual_chapter_button")
                    ) {
                        Text("সংরক্ষণ করুন")
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = "AI বিদ্যমান ${toBanglaDigits(existingChapters.size)}টি অধ্যায় বাদ দিয়ে নতুন অধ্যায়ের সাজেশন দেবে। সংরক্ষণের আগে আপনার NCTB বইয়ের সাথে মিলিয়ে নির্বাচন করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                OutlinedTextField(
                    value = aiHint,
                    onValueChange = { aiHint = it },
                    label = { Text("কোন অংশের অধ্যায় খুঁজছেন? (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: পরবর্তী অধ্যায়সমূহ বা সম্পূর্ণ বইয়ের বাকি অংশ") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_chapter_hint_input")
                )

                if (!isAiAvailable) {
                    OutlinedButton(
                        onClick = onOpenApiKeySettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (preferOfflineMode) {
                                "অফলাইন মোড চালু আছে — API সেটিংস দেখুন"
                            } else {
                                "AI সাজেশনের জন্য API কী সেট করুন"
                            }
                        )
                    }
                } else {
                    Button(
                        onClick = { onRequestAiSuggestions(aiHint) },
                        enabled = suggestionState !is AiTaskState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_ai_chapters_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI দিয়ে অধ্যায় সাজেশন নিন")
                    }
                }

                when (suggestionState) {
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("অধ্যায় সাজেশন তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = suggestionState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is AiTaskState.Success -> {
                        val drafts = suggestionState.data
                        Text(
                            text = "পর্যালোচনা তালিকা (অযাচাইকৃত) — সংরক্ষণ করতে টিক দিন:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        drafts.forEach { draft ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Checkbox(
                                        checked = draft.isSelected,
                                        onCheckedChange = { onToggleDraftSelection(draft.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "অধ্যায় ${toBanglaDigits(draft.chapterNumber)}: ${draft.titleBn}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (draft.summaryBn.isNotBlank()) {
                                            Text(
                                                text = draft.summaryBn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearDrafts,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("বাতিল করুন")
                            }
                            Button(
                                onClick = onApproveSelectedDrafts,
                                enabled = drafts.any { it.isSelected },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("approve_ai_chapters_button")
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("অনুমোদন ও সংরক্ষণ")
                            }
                        }
                    }
                    AiTaskState.Idle -> Unit
                }
            }
        }
    }
}
