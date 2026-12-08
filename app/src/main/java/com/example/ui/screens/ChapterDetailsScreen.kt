package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterTopicAiCard
import com.example.ui.components.ChapterTopicModal
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.NotesSkeleton
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudyInfoDialog
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.theme.LocalStudyTextMerge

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("chapter_details_screen"),
    ) {
        item(key = "chapter_header", contentType = "header") {
            StudyModernTopBar(
                title = details?.let {
                    "অধ্যায় ${GuidanceEngine.toBanglaDigits(it.chapter.chapterNumber)}: ${it.chapter.titleBn}"
                } ?: "অধ্যায়ের বিবরণ",
                subtitle = details?.let { "${it.subject.nameBn} (${it.subject.paperLabel})" },
                leading = { BackNavigationButton(onClick = onBack) },
                trailing = {
                    if (details != null) {
                        IconButton(
                            onClick = {
                                viewModel.toggleChapterBookmarked(chapterId, !details.chapter.isBookmarked)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = if (details.chapter.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "অধ্যায় বুকমার্ক",
                                tint = if (details.chapter.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { showDeleteChapterDialog = true },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "অধ্যায় মুছুন",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    InfoIconButton(onClick = { showInfoDialog = true })
                },
            )
        }

        if (!uiState.isSeeded) {
            item(key = "chapter_loading_skeleton", contentType = "skeleton") {
                NotesSkeleton()
            }
        } else if (details == null) {
            item(key = "chapter_missing", contentType = "empty") {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "অধ্যায়টি পাওয়া যায়নি",
                    subtitle = "সম্ভবত অধ্যায়টি মুছে ফেলা হয়েছে।",
                )
            }
        } else {
            val chapter = details.chapter

            item(key = "chapter_overview_${chapter.id}", contentType = "overview_card") {
                ChapterOverviewBentoCard(
                    details = details,
                    onToggleCompleted = {
                        viewModel.toggleChapterCompleted(chapterId, !chapter.isCompleted)
                    },
                    onToggleVerified = {
                        val isVerified = chapter.verificationStatus == VerificationStatus.USER_VERIFIED
                        viewModel.markChapterVerified(chapterId, !isVerified)
                    },
                    onSelectPriority = { viewModel.setChapterPriority(chapterId, it) },
                )
            }

            item(key = "chapter_practice_banner_${chapter.id}", contentType = "practice_banner") {
                ChapterPracticeLauncherCard(
                    flashcardCount = chapterFlashcards.size,
                    questionCount = chapterQuestions.size,
                    onOpenPractice = { onOpenPractice(chapterId) },
                )
            }

            item(key = "chapter_topics_header", contentType = "section_header") {
                SectionHeaderRow(
                    icon = Icons.Outlined.MenuBook,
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
                        icon = Icons.Outlined.Add,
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
                        icon = Icons.Outlined.EditNote,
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
                ChapterNotesEditorCard(
                    noteDraft = noteDraft,
                    storedNote = chapter.noteText,
                    noteSavedBanner = noteSavedBanner,
                    onDraftChange = {
                        noteDraft = it
                        noteSavedBanner = false
                    },
                    onSaveNote = {
                        lastSyncedNote = noteDraft
                        viewModel.saveChapterNote(chapterId, noteDraft)
                        noteSavedBanner = true
                    },
                )
            }

            item(key = "chapter_ai_draft", contentType = "ai_draft") {
                ChapterAiDraftCard(
                    isAiActive = uiState.aiModeStatus.isAiActive,
                    preferOfflineMode = uiState.aiModeStatus.preferOfflineMode,
                    aiNoteState = aiNoteState,
                    aiEditableDraft = aiEditableDraft,
                    onAiDraftChange = { aiEditableDraft = it },
                    onOpenAiSettings = onOpenAiSettings,
                    onRequestDraft = { force -> viewModel.requestChapterAiNoteDraft(details, force) },
                    onClearDraft = { viewModel.clearChapterAiDraft() },
                    onApproveAndAppend = {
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
                )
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
