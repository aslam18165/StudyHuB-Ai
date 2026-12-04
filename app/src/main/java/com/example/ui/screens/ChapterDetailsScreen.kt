package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SyllabusTopicEntity
import com.example.data.local.VerificationStatus
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.AddTopicAndMissingChaptersSheet
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterPrioritySelectorRow
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailsScreen(
    chapterId: Long,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenPractice: (Long) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val details by viewModel.observeChapterDetails(chapterId).collectAsStateWithLifecycle(initialValue = null)
    val flashcards by viewModel.observeFlashcardsForChapter(chapterId).collectAsStateWithLifecycle(initialValue = emptyList())
    val practiceQuestions by viewModel.observePracticeQuestionsForChapter(chapterId).collectAsStateWithLifecycle(initialValue = emptyList())
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val chapterAiDraftScoped by viewModel.chapterAiDraftState.collectAsStateWithLifecycle()
    val chapterAiDraftState = chapterAiDraftScoped.stateFor(chapterId)
    val allChapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val chapterSuggestionScoped by viewModel.chapterSuggestionState.collectAsStateWithLifecycle()

    var noteDraft by remember(chapterId) { mutableStateOf("") }
    var noteInitialized by remember(chapterId) { mutableStateOf(false) }
    var noteSavedFeedback by remember(chapterId) { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var showDeleteChapterConfirm by remember { mutableStateOf(false) }
    var isDeleting by remember(chapterId) { mutableStateOf(false) }
    var aiDraftEditable by remember(chapterId) { mutableStateOf("") }

    LaunchedEffect(chapterId, details?.chapter?.noteText) {
        val current = details?.chapter?.noteText
        if (current != null && !noteInitialized) {
            noteDraft = current
            noteInitialized = true
        }
    }

    LaunchedEffect(chapterAiDraftState) {
        if (chapterAiDraftState is AiTaskState.Success) {
            aiDraftEditable = chapterAiDraftState.data
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = details?.let {
                                "অধ্যায় ${toBanglaDigits(it.chapter.chapterNumber)}: ${it.chapter.titleBn}"
                            } ?: "অধ্যায়ের বিবরণ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        details?.let {
                            Text(
                                text = "${it.subject.nameBn} (${it.subject.paperLabel})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    details?.let { d ->
                        IconButton(
                            onClick = {
                                viewModel.toggleChapterBookmarked(chapterId, !d.chapter.isBookmarked)
                            },
                            modifier = Modifier.testTag("chapter_detail_bookmark_toggle")
                        ) {
                            Icon(
                                imageVector = if (d.chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (d.chapter.isBookmarked) "বুকমার্ক সরান" else "বুকমার্ক করুন",
                                tint = if (d.chapter.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showDeleteChapterConfirm = true },
                            modifier = Modifier.testTag("chapter_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "অধ্যায় মুছে ফেলুন",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val d = details
        if (d == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (!isDeleting) {
                    CircularProgressIndicator()
                }
            }
            return@Scaffold
        }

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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Status, Completion, Priority & Verification Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (d.chapter.summaryBn.isNotBlank()) {
                                Text(
                                    text = d.chapter.summaryBn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VerificationBadge(status = d.chapter.verificationStatus)
                                if (d.chapter.verificationStatus != VerificationStatus.USER_VERIFIED) {
                                    TextButton(
                                        onClick = { viewModel.markChapterVerified(chapterId, true) }
                                    ) {
                                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("যাচাইকৃত চিহ্নিত করুন")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilterChip(
                                    selected = d.chapter.isCompleted,
                                    onClick = { viewModel.toggleChapterCompleted(chapterId, !d.chapter.isCompleted) },
                                    leadingIcon = {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    label = {
                                        Text(if (d.chapter.isCompleted) "অধ্যায় সম্পন্ন" else "সম্পন্ন হিসেবে চিহ্নিত করুন")
                                    },
                                    modifier = Modifier.testTag("chapter_detail_complete_toggle")
                                )
                                FilterChip(
                                    selected = d.chapter.isBookmarked,
                                    onClick = { viewModel.toggleChapterBookmarked(chapterId, !d.chapter.isBookmarked) },
                                    leadingIcon = {
                                        Icon(
                                            if (d.chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(if (d.chapter.isBookmarked) "বুকমার্ক করা" else "বুকমার্ক") }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            ChapterPrioritySelectorRow(
                                selectedPriority = d.chapter.priorityLevel,
                                onSelect = { viewModel.setChapterPriority(chapterId, it) }
                            )
                        }
                    }
                }

                // Flashcards & CQ/MCQ Practice Card
                item {
                    SectionHeaderRow(
                        icon = Icons.Filled.Quiz,
                        title = "রিভিশন ও প্র্যাকটিস"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Style,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "ফ্ল্যাশকার্ড • CQ ও MCQ",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "ফ্ল্যাশকার্ড: ${toBanglaDigits(flashcards.size)}টি • প্রশ্ন ব্যাংক: ${toBanglaDigits(practiceQuestions.size)}টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onOpenPractice(chapterId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_chapter_practice_button")
                            ) {
                                Icon(Icons.Filled.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ফ্ল্যাশকার্ড ও প্রশ্ন প্র্যাকটিস খুলুন")
                            }
                        }
                    }
                }

                // Topics & Subtopics Header
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    SectionHeaderRow(
                        icon = Icons.AutoMirrored.Filled.ListAlt,
                        title = "টপিক ও উপ-টপিক",
                        badgeText = "${toBanglaDigits(d.completedTopicCount)}/${toBanglaDigits(d.totalTopicCount)}",
                        actionLabel = "+ টপিক যোগ",
                        onActionClick = { showAddTopicDialog = true },
                        actionTestTag = "add_topic_button"
                    )
                }

                if (d.topics.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Add,
                            title = "কোনো টপিক নেই",
                            subtitle = "উপরের 'টপিক যোগ করুন' বোতাম থেকে যাচাইকৃত টপিক যোগ করুন।"
                        )
                    }
                } else {
                    items(d.topics, key = { it.id }) { topic ->
                        TopicItemCard(
                            topic = topic,
                            onToggleComplete = { checked -> viewModel.toggleTopicCompleted(topic.id, checked) },
                            onToggleBookmark = { viewModel.toggleTopicBookmarked(topic.id, !topic.isBookmarked) },
                            onVerify = { viewModel.markTopicVerified(topic.id, true) },
                            onDelete = { viewModel.deleteTopic(topic.id) }
                        )
                    }
                }

                // Offline Notes Editor (SQLite)
                item {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeaderRow(
                        icon = Icons.Filled.Description,
                        title = "অফলাইন নোট"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "অফলাইন অধ্যায় নোট (SQLite)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (d.chapter.noteUpdatedAt > 0L) {
                                    val timeStr = remember(d.chapter.noteUpdatedAt) {
                                        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                            .format(Date(d.chapter.noteUpdatedAt))
                                    }
                                    Text(
                                        text = "সংরক্ষিত: $timeStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = {
                                    noteDraft = it
                                    noteSavedFeedback = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chapter_note_input"),
                                minLines = 5,
                                label = { Text("এই অধ্যায়ের গুরুত্বপূর্ণ সূত্র, সংজ্ঞা বা পয়েন্ট লিখুন") },
                                placeholder = { Text("উদাহরণ: হিসাব সমীকরণ A = L + OE...") }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (noteSavedFeedback) {
                                    Text(
                                        text = "নোট অফলাইনে সংরক্ষিত হয়েছে!",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                Button(
                                    onClick = {
                                        viewModel.saveChapterNote(chapterId, noteDraft)
                                        noteSavedFeedback = true
                                    },
                                    modifier = Modifier.testTag("save_note_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("নোট সংরক্ষণ করুন")
                                }
                            }
                        }
                    }
                }

                // AI-Assisted Explanation / Note Draft Review (Saved only after approval!)
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "AI ব্যাখ্যা ও নোট খসড়া (রিভিউ-সহ)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "অনলাইনে থাকলে AI দিয়ে এই অধ্যায়ের একটি বাংলা ব্যাখ্যার খসড়া তৈরি করে দেখে নিতে পারেন। আপনার অনুমোদন ছাড়া কিছুই SQLite নোটে সংরক্ষিত হবে না।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!apiKeyStatus.isSaved || apiKeyStatus.preferOfflineMode) {
                                OutlinedButton(
                                    onClick = onOpenApiKeySettings,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (apiKeyStatus.preferOfflineMode) {
                                            "অফলাইন মোড চালু আছে — সেটিংস দেখুন"
                                        } else {
                                            "AI খসড়ার জন্য API কী সেট করুন"
                                        }
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.requestChapterAiNoteDraft(d) },
                                    enabled = chapterAiDraftState !is AiTaskState.Loading,
                                    modifier = Modifier.testTag("generate_ai_note_draft_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI খসড়া তৈরি করুন")
                                }
                            }

                            when (val state = chapterAiDraftState) {
                                is AiTaskState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("AI নোট খসড়া তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is AiTaskState.Success -> {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "AI-তৈরি খসড়া (অযাচাইকৃত) — সংরক্ষণের আগে সম্পাদনা ও যাচাই করুন:",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            OutlinedTextField(
                                                value = aiDraftEditable,
                                                onValueChange = { aiDraftEditable = it },
                                                modifier = Modifier.fillMaxWidth(),
                                                minLines = 5
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { viewModel.clearChapterAiDraft() },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text("বাতিল করুন")
                                                }
                                                Button(
                                                    onClick = {
                                                        val merged = if (noteDraft.isBlank()) {
                                                            aiDraftEditable.trim()
                                                        } else {
                                                            "${noteDraft.trim()}\n\n--- রিভিউকৃত খসড়া ---\n${aiDraftEditable.trim()}"
                                                        }
                                                        noteDraft = merged
                                                        viewModel.saveChapterNote(chapterId, merged)
                                                        noteSavedFeedback = true
                                                        viewModel.clearChapterAiDraft()
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("approve_ai_note_button")
                                                ) {
                                                    Text("অনুমোদন ও সংরক্ষণ")
                                                }
                                            }
                                        }
                                    }
                                }
                                is AiTaskState.Error -> {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                AiTaskState.Idle -> Unit
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    val currentDetails = details
    if (showAddTopicDialog && currentDetails != null) {
        val subjectChapters = remember(allChapters, currentDetails.subject.id) {
            allChapters.filter { it.subjectId == currentDetails.subject.id }
        }
        AddTopicAndMissingChaptersSheet(
            subject = currentDetails.subject,
            currentChapter = currentDetails.chapter,
            subjectChapters = subjectChapters,
            allTopics = allTopics,
            isAiAvailable = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
            isOnline = viewModel.isOnline(),
            preferOfflineMode = apiKeyStatus.preferOfflineMode,
            chapterSuggestionState = chapterSuggestionScoped.stateFor(currentDetails.subject.id),
            onDismiss = {
                viewModel.clearChapterSuggestions()
                showAddTopicDialog = false
            },
            onSaveTopicManual = { title, subtopics ->
                viewModel.addVerifiedTopic(chapterId, title, subtopics)
                viewModel.clearChapterSuggestions()
                showAddTopicDialog = false
            },
            onSaveChapterManual = { number, title, summary ->
                viewModel.addChapter(currentDetails.subject.id, number, title, summary)
                viewModel.clearChapterSuggestions()
                showAddTopicDialog = false
            },
            onRequestMissingChaptersAi = { hint ->
                viewModel.requestChapterSuggestions(currentDetails.subject, subjectChapters, hint)
            },
            onToggleChapterDraftSelection = { draftId ->
                viewModel.toggleChapterDraftSelection(currentDetails.subject.id, draftId)
            },
            onApproveSelectedChapters = {
                viewModel.approveAndSaveChapterDrafts(currentDetails.subject.id)
                showAddTopicDialog = false
            },
            onClearChapterDrafts = { viewModel.clearChapterSuggestions() },
            onOpenApiKeySettings = {
                showAddTopicDialog = false
                onOpenApiKeySettings()
            }
        )
    }

    if (showDeleteChapterConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteChapterConfirm = false },
            title = { Text("অধ্যায় মুছে ফেলবেন?") },
            text = {
                Text("এই অধ্যায় এবং এর সব টপিক ও অফলাইন নোট স্থায়ীভাবে মুছে যাবে।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeleting = true
                        showDeleteChapterConfirm = false
                        viewModel.deleteChapter(chapterId)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChapterConfirm = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun TopicItemCard(
    topic: SyllabusTopicEntity,
    onToggleComplete: (Boolean) -> Unit,
    onToggleBookmark: () -> Unit,
    onVerify: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = topic.isCompleted,
                onCheckedChange = onToggleComplete
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = topic.titleBn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (topic.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (topic.subtopicsText.isNotBlank()) {
                    Text(
                        text = topic.subtopicsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerificationBadge(status = topic.verificationStatus)
                    if (topic.verificationStatus != VerificationStatus.USER_VERIFIED) {
                        TextButton(
                            onClick = onVerify,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("যাচাইকৃত করুন", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        imageVector = if (topic.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "টপিক বুকমার্ক",
                        tint = if (topic.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "টপিক মুছুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
