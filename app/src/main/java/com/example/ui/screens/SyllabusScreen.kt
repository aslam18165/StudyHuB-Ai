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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiTaskState
import com.example.domain.VerificationStatus
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterListSkeleton
import com.example.ui.components.ChapterTopicModal
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.VerificationBadge
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge

private enum class SyllabusVerifyFilter(val labelBn: String) {
    ALL("সবগুলো"),
    VERIFIED("যাচাইকৃত"),
    UNVERIFIED("অযাচাইকৃত"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SyllabusScreen(
    initialSubjectId: Long?,
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val textMerge = LocalStudyTextMerge.current
    var selectedSubjectId by remember(initialSubjectId, uiState.subjects) {
        mutableStateOf(
            initialSubjectId?.takeIf { id -> uiState.subjects.any { it.id == id } }
                ?: uiState.subjects.firstOrNull()?.id,
        )
    }

    val subjectChapters = remember(uiState.chapters, selectedSubjectId) {
        val sid = selectedSubjectId ?: return@remember emptyList()
        uiState.chapters
            .filter { it.subjectId == sid }
            .sortedWith(compareBy<ChapterEntity> { it.orderIndex }.thenBy { it.chapterNumber })
    }

    var selectedChapterId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(selectedSubjectId, subjectChapters) {
        if (selectedChapterId == null || subjectChapters.none { it.id == selectedChapterId }) {
            selectedChapterId = subjectChapters.firstOrNull()?.id
        }
    }

    var verifyFilter by remember { mutableStateOf(SyllabusVerifyFilter.ALL) }
    var aiChapterHint by remember { mutableStateOf("") }
    var showTopicModal by remember { mutableStateOf(false) }
    var topicToDelete by remember { mutableStateOf<SyllabusTopicEntity?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val selectedSubject = remember(uiState.subjects, selectedSubjectId) {
        uiState.subjects.firstOrNull { it.id == selectedSubjectId }
    }
    val selectedChapter = remember(subjectChapters, selectedChapterId) {
        subjectChapters.firstOrNull { it.id == selectedChapterId }
    }

    val chapterTopics = remember(uiState.topics, selectedChapterId, verifyFilter) {
        val cid = selectedChapterId ?: return@remember emptyList()
        uiState.topics
            .filter { it.chapterId == cid }
            .filter { top ->
                when (verifyFilter) {
                    SyllabusVerifyFilter.ALL -> true
                    SyllabusVerifyFilter.VERIFIED -> top.verificationStatus == VerificationStatus.USER_VERIFIED
                    SyllabusVerifyFilter.UNVERIFIED -> top.verificationStatus != VerificationStatus.USER_VERIFIED
                }
            }
            .sortedWith(compareBy<SyllabusTopicEntity> { it.orderIndex }.thenBy { it.id })
    }

    val syllabusDraftState = remember(uiState.syllabusAiDraftState, selectedSubjectId) {
        if (selectedSubjectId != null && uiState.syllabusAiDraftState.targetId == selectedSubjectId) {
            uiState.syllabusAiDraftState.state
        } else {
            AiTaskState.Idle
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("syllabus_screen"),
    ) {
        item(key = "syllabus_header", contentType = "header") {
            StudyModernTopBar(
                title = "সিলেবাস ও টপিক যাচাই",
                subtitle = selectedSubject?.let { "${it.nameBn} (${it.paperLabel})" },
                leading = { BackNavigationButton(onClick = onBack) },
                trailing = { InfoIconButton(onClick = { showInfoDialog = true }) },
            )
        }

        if (!uiState.isSeeded && uiState.subjects.isEmpty()) {
            item(key = "syllabus_skeleton", contentType = "skeleton") {
                ChapterListSkeleton()
            }
        } else {
            item(key = "syllabus_subject_chips", contentType = "subject_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        items = uiState.subjects,
                        key = { it.id },
                        contentType = { "subject_chip" },
                    ) { sub ->
                        SelectableChoiceChip(
                            label = "${sub.nameBn} (${sub.paperLabel})",
                            selected = sub.id == selectedSubjectId,
                            onClick = { selectedSubjectId = sub.id },
                        )
                    }
                }
            }

            if (subjectChapters.isNotEmpty()) {
                item(key = "syllabus_chapter_chips", contentType = "chapter_chips") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            items = subjectChapters,
                            key = { it.id },
                            contentType = { "chapter_chip" },
                        ) { ch ->
                            SelectableChoiceChip(
                                label = "অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                                selected = ch.id == selectedChapterId,
                                onClick = { selectedChapterId = ch.id },
                            )
                        }
                    }
                }
            }

            if (selectedSubject != null && selectedChapter != null) {
                item(key = "syllabus_topic_modal_btn", contentType = "actions") {
                    OutlinedButton(
                        onClick = { showTopicModal = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback()
                            .testTag("syllabus_open_topic_modal_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("টপিক / অনুপস্থিত অধ্যায়")
                    }
                }

                item(key = "syllabus_ai_draft_card", contentType = "ai_draft_card") {
                    StudyGlassCard(
                        cornerRadius = 22.dp,
                        elevatedDepth = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(textMerge.cardPadding),
                        ) {
                            Text(
                                text = "AI সিলেবাস টপিক খসড়া",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            OutlinedTextField(
                                value = aiChapterHint,
                                onValueChange = { aiChapterHint = it },
                                label = { Text("অধ্যায় বা শর্ট সিলেবাস নির্দেশনা (ঐচ্ছিক)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (!uiState.aiModeStatus.isAiActive) {
                                OutlinedButton(
                                    onClick = onOpenAiSettings,
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                                ) {
                                    Text("AI চালু করতে সেটিংস / সাইন-ইন দেখুন")
                                }
                            } else {
                                when (syllabusDraftState) {
                                    is AiTaskState.Idle -> {
                                        Button(
                                            onClick = {
                                                val hint = aiChapterHint.ifBlank { selectedChapter.titleBn }
                                                viewModel.requestSyllabusAiDraft(selectedSubject, hint, false)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .pressScaleFeedback(),
                                        ) {
                                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("AI দিয়ে টপিক খসড়া তৈরি করুন")
                                        }
                                    }
                                    is AiTaskState.Loading -> {
                                        AiSuggestionSkeleton(rowCount = 3)
                                    }
                                    is AiTaskState.Error -> {
                                        Text(
                                            text = syllabusDraftState.message,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.requestSyllabusAiDraft(
                                                    selectedSubject,
                                                    aiChapterHint.ifBlank { selectedChapter.titleBn },
                                                    true,
                                                )
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Text("আবার চেষ্টা করুন")
                                        }
                                    }
                                    is AiTaskState.Success -> {
                                        syllabusDraftState.data.forEach { d ->
                                            val rowShape = RoundedCornerShape(14.dp)
                                            Surface(
                                                shape = rowShape,
                                                color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .studyInteractiveSurface(
                                                        shape = rowShape,
                                                        onClick = { viewModel.toggleDraftItemSelection(selectedSubject.id, d.id) },
                                                    ),
                                            ) {
                                                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(10.dp)) {
                                                    Checkbox(
                                                        checked = d.isSelected,
                                                        onCheckedChange = { viewModel.toggleDraftItemSelection(selectedSubject.id, d.id) },
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(d.titleBn, style = MaterialTheme.typography.labelLarge)
                                                        if (d.subtopicsText.isNotBlank()) {
                                                            Text(
                                                                text = d.subtopicsText,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { viewModel.clearSyllabusAiDraft() },
                                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                            ) {
                                                Text("বাতিল")
                                            }
                                            Button(
                                                enabled = syllabusDraftState.data.any { it.isSelected },
                                                onClick = { viewModel.approveAndSaveSyllabusDrafts(selectedSubject.id, selectedChapter.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .pressScaleFeedback(),
                                            ) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("অনুমোদন ও সেভ")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "syllabus_verify_filter", contentType = "filter_row") {
                    StudySegmentedPillBar(
                        items = SyllabusVerifyFilter.entries,
                        selectedItem = verifyFilter,
                        labelProvider = { it.labelBn },
                        onSelect = { verifyFilter = it },
                    )
                }

                if (chapterTopics.isEmpty()) {
                    item(key = "syllabus_topics_empty", contentType = "empty") {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Outlined.ListAlt,
                            title = "এই অধ্যায়ে টপিক পাওয়া যায়নি",
                            subtitle = "ফিল্টার পরিবর্তন করুন অথবা নতুন টপিক যুক্ত করুন।",
                        )
                    }
                } else {
                    items(
                        items = chapterTopics,
                        key = { it.id },
                        contentType = { "syllabus_topic" },
                    ) { topic ->
                        StudyGlassCard(
                            cornerRadius = 20.dp,
                            elevatedDepth = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                IconButton(
                                    onClick = { viewModel.toggleTopicCompleted(topic.id, !topic.isCompleted) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = if (topic.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = "সম্পন্ন অবস্থা",
                                        tint = if (topic.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                    Text(topic.titleBn, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    if (topic.subtopicsText.isNotBlank()) {
                                        Text(
                                            text = topic.subtopicsText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VerificationBadge(status = topic.verificationStatus)
                                        TextButton(
                                            onClick = {
                                                viewModel.markTopicVerified(
                                                    topic.id,
                                                    topic.verificationStatus != VerificationStatus.USER_VERIFIED,
                                                )
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (topic.verificationStatus == VerificationStatus.USER_VERIFIED) "যাচাই বাতিল" else "যাচাই করুন",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { topicToDelete = topic },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "টপিক মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedSubject != null && selectedChapter != null) {
        val scopedSug = uiState.chapterSuggestionState
        val sugState = if (scopedSug.targetId == selectedSubject.id) scopedSug.state else AiTaskState.Idle
        ChapterTopicModal(
            open = showTopicModal,
            subject = selectedSubject,
            currentChapter = selectedChapter,
            subjectChapters = subjectChapters,
            allTopics = uiState.topics,
            isAiAvailable = uiState.aiModeStatus.isAiActive,
            preferOfflineMode = uiState.aiModeStatus.preferOfflineMode,
            isSignedIn = uiState.aiModeStatus.isSignedIn,
            authActionBusy = uiState.authActionBusy,
            authError = uiState.authError,
            chapterSuggestionState = sugState,
            onDismiss = { showTopicModal = false },
            onSaveTopicManual = { title, sub ->
                viewModel.addVerifiedTopic(selectedChapter.id, title, sub)
                showTopicModal = false
            },
            onSaveChapterManual = { num, title, summary ->
                viewModel.addChapter(selectedSubject.id, num, title, summary)
                showTopicModal = false
            },
            onRequestMissingChaptersAi = { hint, force ->
                viewModel.requestChapterSuggestions(selectedSubject, subjectChapters, hint, force)
            },
            onToggleChapterDraftSelection = { draftId ->
                viewModel.toggleChapterDraftSelection(selectedSubject.id, draftId)
            },
            onApproveSelectedChapters = {
                viewModel.approveAndSaveChapterDrafts(selectedSubject.id)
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
        open = topicToDelete != null,
        title = "টপিক মুছে ফেলবেন?",
        message = topicToDelete?.let { "'${it.titleBn}' টপিকটি স্থায়ীভাবে মুছে যাবে।" }.orEmpty(),
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { topicToDelete = null },
        onConfirm = {
            topicToDelete?.let { viewModel.deleteTopic(it.id) }
            topicToDelete = null
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "সিলেবাস যাচাই গাইড",
        items = listOf(
            "যাচাই অবস্থা" to "অ্যাপে থাকা প্রাথমিক নমুনা টপিকগুলো আপনার বোর্ড বইয়ের সাথে মিলিয়ে 'যাচাইকৃত' হিসেবে চিহ্নিত করুন।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}
