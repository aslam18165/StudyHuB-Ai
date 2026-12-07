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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.ChapterWithDetails
import com.example.domain.VerificationStatus
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterPrioritySelectorRow
import com.example.ui.components.ChapterTopicAiCard
import com.example.ui.components.ChapterTopicModal
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.VerificationBadge
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChapterDetailsScreen(
    chapterId: Long,
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenPractice: (Long) -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val details: ChapterWithDetails? = remember(uiState.chapters, uiState.subjects, uiState.topics, chapterId) {
        viewModel.getChapterDetails(chapterId)
    }

    val chapterFlashcards = remember(uiState.flashcards, chapterId) {
        uiState.flashcards.filter { it.chapterId == chapterId }
    }
    val chapterQuestions = remember(uiState.practiceQuestions, chapterId) {
        uiState.practiceQuestions.filter { it.chapterId == chapterId }
    }

    var noteDraft by remember(chapterId) { mutableStateOf(details?.chapter?.noteText.orEmpty()) }
    var lastSyncedNote by remember(chapterId) { mutableStateOf(details?.chapter?.noteText.orEmpty()) }
    var noteSavedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(details?.chapter?.noteText) {
        val currentStored = details?.chapter?.noteText.orEmpty()
        if (currentStored != lastSyncedNote) {
            if (noteDraft == lastSyncedNote || noteDraft.isEmpty()) {
                noteDraft = currentStored
            }
            lastSyncedNote = currentStored
        }
    }

    var showTopicModal by remember { mutableStateOf(false) }
    var showDeleteChapterDialog by remember { mutableStateOf(false) }
    var topicToDelete by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val aiNoteState = remember(uiState.chapterAiDraftState, chapterId) {
        if (uiState.chapterAiDraftState.targetId == chapterId) {
            uiState.chapterAiDraftState.state
        } else {
            AiTaskState.Idle
        }
    }
    val topicAuditState = remember(uiState.topicAuditState, chapterId) {
        if (uiState.topicAuditState.targetId == chapterId) {
            uiState.topicAuditState.state
        } else {
            AiTaskState.Idle
        }
    }
    var aiEditableDraft by remember(chapterId) { mutableStateOf("") }
    LaunchedEffect(aiNoteState) {
        if (aiNoteState is AiTaskState.Success) {
            aiEditableDraft = aiNoteState.data
        }
    }

    val textMerge = LocalStudyTextMerge.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("chapter_details_screen"),
    ) {
        item(key = "chapter_header", contentType = "header") {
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
                    if (details != null) {
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(
                                text = "${details.subject.nameBn} (${details.subject.paperLabel})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(details.chapter.chapterNumber)}: ${details.chapter.titleBn}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (details != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                viewModel.toggleChapterBookmarked(chapterId, !details.chapter.isBookmarked)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = if (details.chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "অধ্যায় বুকমার্ক",
                                tint = if (details.chapter.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { showDeleteChapterDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "অধ্যায় মুছুন",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                        InfoIconButton(onClick = { showInfoDialog = true })
                    }
                }
            }
        }

        if (details == null) {
            item(key = "chapter_missing", contentType = "empty") {
                EmptyStateCard(
                    icon = Icons.Filled.MenuBook,
                    title = "অধ্যায়টি পাওয়া যায়নি",
                    subtitle = "সম্ভবত অধ্যায়টি মুছে ফেলা হয়েছে।",
                )
            }
        } else {
            val chapter = details.chapter
            item(key = "chapter_overview_${chapter.id}", contentType = "overview_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = studyCardColors(),
                    border = studyCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(20.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                        modifier = Modifier.padding(textMerge.cardPadding),
                    ) {
                        if (chapter.summaryBn.isNotBlank()) {
                            Text(
                                text = chapter.summaryBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VerificationBadge(status = chapter.verificationStatus)
                            SelectableChoiceChip(
                                label = if (chapter.isCompleted) "অধ্যায় সম্পন্ন" else "অধ্যায় সম্পন্ন করুন",
                                selected = chapter.isCompleted,
                                onClick = { viewModel.toggleChapterCompleted(chapterId, !chapter.isCompleted) },
                                modifier = Modifier.testTag("chapter_complete_chip"),
                            )
                            val isVerified = chapter.verificationStatus == VerificationStatus.USER_VERIFIED
                            SelectableChoiceChip(
                                label = if (isVerified) "যাচাই বাতিল" else "যাচাইকৃত চিহ্নিত করুন",
                                selected = isVerified,
                                onClick = { viewModel.markChapterVerified(chapterId, !isVerified) },
                                modifier = Modifier.testTag("chapter_verify_chip"),
                            )
                        }

                        if (details.totalTopicCount > 0) {
                            val fraction = details.completedTopicCount.toFloat() / details.totalTopicCount.toFloat()
                            val pct = (fraction * 100).toInt()
                            LabeledProgressBar(
                                progress = fraction,
                                percent = pct,
                                label = "টপিক অগ্রগতি (${GuidanceEngine.toBanglaDigits(details.completedTopicCount)}/${GuidanceEngine.toBanglaDigits(details.totalTopicCount)})",
                            )
                        }

                        ChapterPrioritySelectorRow(
                            selectedPriority = chapter.priorityLevel,
                            onSelect = { viewModel.setChapterPriority(chapterId, it) },
                        )
                    }
                }
            }

            item(key = "chapter_practice_banner_${chapter.id}", contentType = "practice_banner") {
                Card(
                    onClick = { onOpenPractice(chapterId) },
                    shape = RoundedCornerShape(20.dp),
                    colors = studyCardColors(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(20.dp)
                        .testTag("open_chapter_practice_button"),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(9.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "ফ্ল্যাশকার্ড, MCQ ও সৃজনশীল অনুশীলন",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "ফ্ল্যাশকার্ড ${GuidanceEngine.toBanglaDigits(chapterFlashcards.size)}টি • প্রশ্ন ${GuidanceEngine.toBanglaDigits(chapterQuestions.size)}টি",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "অনুশীলন খুলুন",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            }

            item(key = "chapter_topics_header", contentType = "section_header") {
                SectionHeaderRow(
                    icon = Icons.Filled.MenuBook,
                    title = "অধ্যায়ের সিলেবাস ও টপিকসমূহ",
                    badgeText = "${GuidanceEngine.toBanglaDigits(details.topics.size)}টি",
                    actionLabel = "+ টপিক যোগ",
                    onActionClick = { showTopicModal = true },
                    actionTestTag = "open_topic_modal_button",
                )
            }

            item(key = "chapter_topic_ai_card", contentType = "ai_audit_card") {
                ChapterTopicAiCard(
                    chapterId = chapterId,
                    existingTopicCount = details.topics.size,
                    aiModeStatus = uiState.aiModeStatus,
                    auditState = topicAuditState,
                    onSelectEngineMode = { viewModel.setAiEngineMode(it) },
                    onSetOfflineMode = { viewModel.setOfflineMode(it) },
                    onSelectModel = { viewModel.setAiModelSelection(it) },
                    onRunTopicAudit = { hint, force ->
                        viewModel.requestChapterTopicAudit(details, hint, force)
                    },
                    onToggleExistingReview = { topicId ->
                        viewModel.toggleTopicAuditExistingSelection(chapterId, topicId)
                    },
                    onToggleMissingTopic = { draftId ->
                        viewModel.toggleTopicAuditMissingSelection(chapterId, draftId)
                    },
                    onApproveAndSave = {
                        viewModel.approveAndApplyTopicAudit(chapterId)
                    },
                    onClearAudit = { viewModel.clearTopicAudit() },
                    onOpenAiSettings = onOpenAiSettings,
                )
            }

            if (details.topics.isEmpty()) {
                item(key = "chapter_topics_empty", contentType = "empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.Add,
                        title = "কোনো টপিক এখনো যোগ করা নেই",
                        subtitle = "'+ টপিক যোগ' বাটনে ট্যাপ করে এই অধ্যায়ের গুরুত্বপূর্ণ টপিক সংরক্ষণ করুন।",
                    )
                }
            } else {
                items(
                    items = details.topics,
                    key = { it.id },
                    contentType = { "topic_card" },
                ) { topic ->
                    TopicRowCard(
                        topic = topic,
                        onToggleComplete = { viewModel.toggleTopicCompleted(topic.id, !topic.isCompleted) },
                        onToggleVerify = {
                            viewModel.markTopicVerified(
                                topic.id,
                                topic.verificationStatus != VerificationStatus.USER_VERIFIED,
                            )
                        },
                        onToggleBookmark = { viewModel.toggleTopicBookmarked(topic.id, !topic.isBookmarked) },
                        onDelete = { topicToDelete = topic },
                    )
                }
            }

            item(key = "chapter_notes_header", contentType = "notes_header") {
                val noteSugState = uiState.suggestionStateFor(AiSuggestionSurface.CHAPTER_NOTES, scopeId = chapterId)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeaderRow(
                        icon = Icons.Filled.EditNote,
                        title = "আমার অফলাইন নোট ও সারসংক্ষেপ",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "অধ্যায়ের টপিক বিশ্লেষণ করে মূল পয়েন্ট যোগ করুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        AiSuggestionButton(
                            label = "AI Suggestion",
                            isLoading = noteSugState is AiTaskState.Loading,
                            onClick = {
                                viewModel.requestContextualAiSuggestions(
                                    surface = AiSuggestionSurface.CHAPTER_NOTES,
                                    scopeId = chapterId,
                                )
                            },
                            testTag = "chapter_notes_ai_suggestion_button",
                        )
                    }
                    AiSuggestionPreviewCard(
                        state = noteSugState,
                        onRefresh = {
                            viewModel.requestContextualAiSuggestions(
                                surface = AiSuggestionSurface.CHAPTER_NOTES,
                                scopeId = chapterId,
                                forceRefresh = true,
                            )
                        },
                        onDismiss = {
                            viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.CHAPTER_NOTES)
                        },
                        onApplyItem = { item ->
                            viewModel.applyContextualAiSuggestion(AiSuggestionSurface.CHAPTER_NOTES, item)
                        },
                        testTagPrefix = "chapter_notes",
                    )
                }
            }

            item(key = "chapter_notes_editor", contentType = "notes_editor") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = studyCardColors(),
                    border = studyCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(18.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                        modifier = Modifier.padding(textMerge.cardPadding),
                    ) {
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = {
                                noteDraft = it
                                noteSavedBanner = false
                            },
                            label = { Text("অধ্যায়ের মূল সূত্র, সংজ্ঞা বা পয়েন্ট লিখুন") },
                            minLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chapter_note_input"),
                        )
                        val isDirty = noteDraft != chapter.noteText
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = when {
                                    noteSavedBanner && !isDirty -> "লোকাল স্টোরেজে সংরক্ষিত হয়েছে"
                                    isDirty -> "অসংরক্ষিত পরিবর্তন রয়েছে"
                                    else -> "ডিভাইসে অফলাইন সংরক্ষিত"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDirty) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            )
                            Button(
                                enabled = isDirty,
                                onClick = {
                                    lastSyncedNote = noteDraft
                                    viewModel.saveChapterNote(chapterId, noteDraft)
                                    noteSavedBanner = true
                                },
                                modifier = Modifier.testTag("save_chapter_note_button"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("নোট সংরক্ষণ")
                            }
                        }
                    }
                }
            }

            item(key = "chapter_ai_draft", contentType = "ai_draft") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = studyCardColors(),
                    border = studyCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(18.dp)
                        .testTag("chapter_ai_draft_card"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
                        modifier = Modifier.padding(textMerge.cardPadding),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "AI নোট ও অধ্যয়ন খসড়া সহকারী",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        if (!uiState.aiModeStatus.isAiActive) {
                            Text(
                                text = if (uiState.aiModeStatus.preferOfflineMode) {
                                    "অফলাইন মোড চালু আছে। AI নোট খসড়া পেতে AI মোড সেটিংস থেকে অনলাইন মোড চালু করুন।"
                                } else {
                                    "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                            OutlinedButton(onClick = onOpenAiSettings, modifier = Modifier.fillMaxWidth()) {
                                Text("AI ও অফলাইন মোড সেটিংস")
                            }
                        } else {
                            when (aiNoteState) {
                                is AiTaskState.Idle -> {
                                    Text(
                                        text = "এই অধ্যায়ের সংজ্ঞা, মূল পয়েন্ট এবং পরীক্ষার টিপস দিয়ে খসড়া নোট তৈরি করুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Button(
                                        onClick = { viewModel.requestChapterAiNoteDraft(details, false) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("generate_chapter_ai_note_button"),
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("AI নোট খসড়া তৈরি করুন")
                                    }
                                }
                                is AiTaskState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("অধ্যায়ের খসড়া নোট তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is AiTaskState.Error -> {
                                    Text(aiNoteState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { viewModel.requestChapterAiNoteDraft(details, true) }) {
                                            Text("আবার চেষ্টা করুন")
                                        }
                                        TextButton(onClick = { viewModel.clearChapterAiDraft() }) {
                                            Text("বাতিল")
                                        }
                                    }
                                }
                                is AiTaskState.Success -> {
                                    OutlinedTextField(
                                        value = aiEditableDraft,
                                        onValueChange = { aiEditableDraft = it },
                                        label = { Text("খসড়া পর্যালোচনা ও সম্পাদনা করুন") },
                                        minLines = 5,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearChapterAiDraft() },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text("বাতিল")
                                        }
                                        Button(
                                            onClick = {
                                                val merged = if (noteDraft.isBlank()) {
                                                    aiEditableDraft.trim()
                                                } else {
                                                    "${noteDraft.trim()}\n\n${aiEditableDraft.trim()}"
                                                }
                                                noteDraft = merged
                                                viewModel.saveChapterNote(chapterId, merged)
                                                viewModel.clearChapterAiDraft()
                                                noteSavedBanner = true
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_ai_note_button"),
                                        ) {
                                            Text("নোটে সংরক্ষণ")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (details != null) {
        val scopedSug = uiState.chapterSuggestionState
        val sugState = if (scopedSug.targetId == details.subject.id) scopedSug.state else AiTaskState.Idle
        val subjectChapters = remember(uiState.chapters, details.subject.id) {
            viewModel.getChaptersForSubject(details.subject.id)
        }
        ChapterTopicModal(
            open = showTopicModal,
            subject = details.subject,
            currentChapter = details.chapter,
            subjectChapters = subjectChapters,
            allTopics = uiState.topics,
            isAiAvailable = uiState.aiModeStatus.isAiActive,
            preferOfflineMode = uiState.aiModeStatus.preferOfflineMode,
            isSignedIn = uiState.aiModeStatus.isSignedIn,
            authActionBusy = uiState.authActionBusy,
            authError = uiState.authError,
            chapterSuggestionState = sugState,
            onDismiss = { showTopicModal = false },
            onSaveTopicManual = { title, subtopics ->
                viewModel.addVerifiedTopic(chapterId, title, subtopics)
                showTopicModal = false
            },
            onSaveChapterManual = { num, title, summary ->
                viewModel.addChapter(details.subject.id, num, title, summary)
                showTopicModal = false
            },
            onRequestMissingChaptersAi = { hint, force ->
                viewModel.requestChapterSuggestions(details.subject, subjectChapters, hint, force)
            },
            onToggleChapterDraftSelection = { draftId ->
                viewModel.toggleChapterDraftSelection(details.subject.id, draftId)
            },
            onApproveSelectedChapters = {
                viewModel.approveAndSaveChapterDrafts(details.subject.id)
                showTopicModal = false
            },
            onClearChapterDrafts = { viewModel.clearChapterSuggestions() },
            onSignInWithGoogle = { viewModel.signInWithGoogle(context) },
            onClearAuthError = { viewModel.clearAuthError() },
            onOpenAiSettings = {
                showTopicModal = false
                onOpenAiSettings()
            },
        )
    }

    ConfirmDestructiveDialog(
        open = showDeleteChapterDialog,
        title = "অধ্যায় মুছে ফেলবেন?",
        message = "এই অধ্যায় ও এর অধীনস্থ সকল টপিক, নোট ও প্রশ্ন স্থায়ীভাবে মুছে যাবে।",
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { showDeleteChapterDialog = false },
        onConfirm = {
            viewModel.deleteChapter(chapterId)
            showDeleteChapterDialog = false
            onBack()
        },
    )

    ConfirmDestructiveDialog(
        open = topicToDelete != null,
        title = "টপিক মুছে ফেলবেন?",
        message = topicToDelete?.let { "'${it.titleBn}' টপিকটি মুছে যাবে।" }.orEmpty(),
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { topicToDelete = null },
        onConfirm = {
            topicToDelete?.let { viewModel.deleteTopic(it.id) }
            topicToDelete = null
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "অধ্যায় ও নোট গাইড",
        items = listOf(
            "অফলাইন নোট" to "আপনার লেখা নোট সরাসরি ডিভাইসের ডেটাবেসে সেভ থাকে এবং সেটিংস থেকে এক্সপোর্ট করা যায়।",
            "AI নোট খসড়া" to "AI থেকে পাওয়া খসড়া যাচাই ও সম্পাদনা করে 'নোটে সংরক্ষণ' করলে তা মূল নোটে যুক্ত হবে।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicRowCard(
    topic: SyllabusTopicEntity,
    onToggleComplete: () -> Unit,
    onToggleVerify: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(16.dp)
            .testTag("topic_card_${topic.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (topic.isCompleted) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (topic.isCompleted) "অসম্পন্ন করুন" else "সম্পন্ন করুন",
                    tint = if (topic.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = topic.titleBn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (topic.subtopicsText.isNotBlank()) {
                    Text(
                        text = topic.subtopicsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    VerificationBadge(status = topic.verificationStatus)
                    TextButton(onClick = onToggleVerify) {
                        Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (topic.verificationStatus == VerificationStatus.USER_VERIFIED) "যাচাই বাতিল" else "যাচাই করুন",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Column {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (topic.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "টপিক বুকমার্ক",
                        tint = if (topic.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "টপিক মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
