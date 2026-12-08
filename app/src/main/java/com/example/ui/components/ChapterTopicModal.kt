package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiTaskState
import com.example.domain.ChapterDraftItem
import com.example.ui.designsystem.StudyGlassBottomSheet
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterTopicModal(
    open: Boolean,
    subject: SubjectEntity,
    currentChapter: ChapterEntity,
    subjectChapters: List<ChapterEntity>,
    allTopics: List<SyllabusTopicEntity>,
    isAiAvailable: Boolean,
    preferOfflineMode: Boolean,
    isSignedIn: Boolean,
    authActionBusy: Boolean,
    authError: String?,
    chapterSuggestionState: AiTaskState<List<ChapterDraftItem>>,
    onDismiss: () -> Unit,
    onSaveTopicManual: (title: String, subtopics: String) -> Unit,
    onSaveChapterManual: (number: Int, title: String, summary: String) -> Unit,
    onRequestMissingChaptersAi: (hint: String, forceRefresh: Boolean) -> Unit,
    onToggleChapterDraftSelection: (draftId: String) -> Unit,
    onApproveSelectedChapters: () -> Unit,
    onClearChapterDrafts: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onClearAuthError: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    if (!open) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var topicTitle by remember { mutableStateOf("") }
    var topicSubtopics by remember { mutableStateOf("") }

    val nextSuggestedNum = remember(subjectChapters) {
        (subjectChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1
    }
    var manualChapterNum by remember { mutableStateOf(nextSuggestedNum.toString()) }
    var manualChapterTitle by remember { mutableStateOf("") }
    var manualChapterSummary by remember { mutableStateOf("") }
    var showInlineManualChapter by remember { mutableStateOf(false) }

    LaunchedEffect(open, currentChapter.id, nextSuggestedNum) {
        if (open) {
            selectedTab = 0
            topicTitle = ""
            topicSubtopics = ""
            manualChapterNum = nextSuggestedNum.toString()
            manualChapterTitle = ""
            manualChapterSummary = ""
            showInlineManualChapter = false
        }
    }

    LaunchedEffect(open, isAiAvailable, chapterSuggestionState) {
        if (open && isAiAvailable && chapterSuggestionState is AiTaskState.Idle) {
            onRequestMissingChaptersAi("যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান", false)
        }
    }

    val chaptersWithoutTopics = remember(subjectChapters, allTopics) {
        val topicChapterIds = allTopics.map { it.chapterId }.toSet()
        subjectChapters.filterNot { it.id in topicChapterIds }
    }

    StudyGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "টপিক ও অনুপস্থিত অধ্যায়",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${subject.nameBn} (${subject.paperLabel}) • অধ্যায় ${GuidanceEngine.toBanglaDigits(currentChapter.chapterNumber)}: ${currentChapter.titleBn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন")
                }
            }

            StudySegmentedPillBar(
                items = listOf(0, 1),
                selectedItem = selectedTab,
                labelProvider = { if (it == 0) "যেসব অধ্যায় দেওয়া নেই" else "টপিক লিখুন" },
                testTagProvider = { if (it == 0) "sheet_missing_chapters_tab" else "sheet_add_topic_tab" },
                onSelect = { selectedTab = it },
            )

            if (selectedTab == 0) {
                StudyGlassCard(
                    cornerRadius = 18.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "বর্তমানে এই বিষয়ে ${GuidanceEngine.toBanglaDigits(subjectChapters.size)}টি অধ্যায় যোগ করা আছে:",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (subjectChapters.isEmpty()) {
                                "কোনো অধ্যায় যোগ করা নেই।"
                            } else {
                                subjectChapters.joinToString(" • ") {
                                    "অধ্যায় ${GuidanceEngine.toBanglaDigits(it.chapterNumber)}: ${it.titleBn}"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (chaptersWithoutTopics.isNotEmpty()) {
                            Text(
                                text = "টপিকবিহীন অধ্যায়: ${chaptersWithoutTopics.joinToString(", ") { it.titleBn }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                Text(
                    text = "যেসব অধ্যায় এখনো দেওয়া নেই (AI সাজেশন)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (!isAiAvailable) {
                    StudyGlassCard(
                        cornerRadius = 18.dp,
                        baseColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Text(
                                text = when {
                                    preferOfflineMode ->
                                        "অফলাইন মোড চালু থাকায় স্বয়ংক্রিয় AI অধ্যায় তালিকা লোড করা যাচ্ছে না। আপনি নিজে অনুপস্থিত অধ্যায় যোগ করতে বা AI মোড পরিবর্তন করতে পারেন।"
                                    else ->
                                        "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            OutlinedButton(
                                onClick = onOpenAiSettings,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("AI ও অফলাইন মোড সেটিংস খুলুন")
                            }
                        }
                    }
                } else {
                    when (chapterSuggestionState) {
                        is AiTaskState.Idle -> {
                            Button(
                                onClick = {
                                    onRequestMissingChaptersAi(
                                        "যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান",
                                        false,
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("অনুপস্থিত অধ্যায়গুলো দেখুন")
                            }
                        }
                        is AiTaskState.Loading -> {
                            AiSuggestionSkeleton(rowCount = 3)
                        }
                        is AiTaskState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = chapterSuggestionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                OutlinedButton(
                                    onClick = {
                                        onRequestMissingChaptersAi(
                                            "যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান",
                                            true,
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("আবার চেষ্টা করুন")
                                }
                            }
                        }
                        is AiTaskState.Success -> {
                            val drafts = chapterSuggestionState.data
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "এই অধ্যায়গুলো তালিকায় নেই (অযাচাইকৃত) — টিক দিন:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        onRequestMissingChaptersAi(
                                            "যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান",
                                            true,
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("নতুন করে আনুন")
                                }
                            }
                            drafts.forEach { draft ->
                                StudyGlassCard(
                                    cornerRadius = 16.dp,
                                    onClick = { onToggleChapterDraftSelection(draft.id) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Checkbox(
                                            checked = draft.isSelected,
                                            onCheckedChange = { onToggleChapterDraftSelection(draft.id) },
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(draft.chapterNumber)}: ${draft.titleBn}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = onClearChapterDrafts,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    enabled = drafts.any { it.isSelected },
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onApproveSelectedChapters,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback(enabled = drafts.any { it.isSelected })
                                        .testTag("approve_missing_chapters_button"),
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("অধ্যায় যোগ করুন")
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showInlineManualChapter = !showInlineManualChapter },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showInlineManualChapter) "হাতে লেখার ফর্ম লুকান" else "নিজে নতুন অধ্যায় লিখুন")
                }

                AnimatedVisibility(
                    visible = showInlineManualChapter,
                    enter = studyExpandTransition(),
                    exit = studyCollapseTransition(),
                ) {
                    StudyGlassCard(
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            OutlinedTextField(
                                value = manualChapterNum,
                                onValueChange = { raw ->
                                    manualChapterNum = GuidanceEngine.normalizeDigitsToAscii(raw).filter { it.isDigit() }
                                },
                                label = { Text("অধ্যায় নম্বর") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = manualChapterTitle,
                                onValueChange = { manualChapterTitle = it },
                                label = { Text("অধ্যায়ের শিরোনাম") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = manualChapterSummary,
                                onValueChange = { manualChapterSummary = it },
                                label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                enabled = manualChapterTitle.trim().isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    val num = maxOf(1, manualChapterNum.toIntOrNull() ?: nextSuggestedNum)
                                    onSaveChapterManual(num, manualChapterTitle.trim(), manualChapterSummary.trim())
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(enabled = manualChapterTitle.trim().isNotEmpty()),
                            ) {
                                Text("নতুন অধ্যায় সংরক্ষণ করুন")
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = topicTitle,
                    onValueChange = { topicTitle = it },
                    label = { Text("টপিকের নাম") },
                    placeholder = { Text("যেমন: হিসাব সমীকরণের প্রভাব") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_topic_title_input"),
                )
                OutlinedTextField(
                    value = topicSubtopics,
                    onValueChange = { topicSubtopics = it },
                    label = { Text("উপ-টপিকসমূহ (ঐচ্ছিক)") },
                    placeholder = { Text("উপ-টপিক বা মূল পয়েন্ট...") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        enabled = topicTitle.trim().isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onSaveTopicManual(topicTitle.trim(), topicSubtopics.trim()) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback(enabled = topicTitle.trim().isNotEmpty())
                            .testTag("save_manual_topic_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("টপিক সংরক্ষণ")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
