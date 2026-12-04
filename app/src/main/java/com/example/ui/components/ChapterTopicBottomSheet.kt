package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterDraftItem
import com.example.data.local.ChapterEntity
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.viewmodel.AiTaskState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTopicAndMissingChaptersSheet(
    subject: SubjectEntity,
    currentChapter: ChapterEntity,
    subjectChapters: List<ChapterEntity>,
    allTopics: List<SyllabusTopicEntity>,
    isAiAvailable: Boolean,
    isOnline: Boolean,
    preferOfflineMode: Boolean,
    chapterSuggestionState: AiTaskState<List<ChapterDraftItem>>,
    onDismiss: () -> Unit,
    onSaveTopicManual: (title: String, subtopics: String) -> Unit,
    onSaveChapterManual: (number: Int, title: String, summary: String) -> Unit,
    onRequestMissingChaptersAi: (hint: String) -> Unit,
    onToggleChapterDraftSelection: (String) -> Unit,
    onApproveSelectedChapters: () -> Unit,
    onClearChapterDrafts: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Default tab 0: "যেসব অধ্যায় দেওয়া নেই" (Missing chapters), Tab 1: "নতুন টপিক যোগ করুন"
    var selectedTab by remember(currentChapter.id) { mutableIntStateOf(0) }

    var topicTitle by remember(currentChapter.id) { mutableStateOf("") }
    var topicSubtopics by remember(currentChapter.id) { mutableStateOf("") }

    val nextSuggestedNum = remember(subjectChapters) {
        (subjectChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1
    }
    var manualChapterNum by remember(subject.id, nextSuggestedNum) {
        mutableStateOf(nextSuggestedNum.toString())
    }
    var manualChapterTitle by remember(subject.id) { mutableStateOf("") }
    var manualChapterSummary by remember(subject.id) { mutableStateOf("") }
    var showInlineManualChapter by remember(subject.id) { mutableStateOf(false) }

    val chaptersWithoutTopics = remember(subjectChapters, allTopics) {
        subjectChapters.filter { ch -> allTopics.none { it.chapterId == ch.id } }
    }

    // Automatically fetch missing chapters from AI only when online, AI-ready, and Idle
    LaunchedEffect(subject.id, isAiAvailable, isOnline) {
        if (isAiAvailable && isOnline && chapterSuggestionState is AiTaskState.Idle) {
            onRequestMissingChaptersAi("যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান")
        }
    }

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
                text = "টপিক ও অনুপস্থিত অধ্যায়",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${subject.nameBn} (${subject.paperLabel}) • অধ্যায় ${toBanglaDigits(currentChapter.chapterNumber)}: ${currentChapter.titleBn}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    leadingIcon = {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("যেসব অধ্যায় দেওয়া নেই") },
                    modifier = Modifier.testTag("sheet_missing_chapters_tab")
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    leadingIcon = {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("টপিক লিখুন") },
                    modifier = Modifier.testTag("sheet_add_topic_tab")
                )
            }

            if (selectedTab == 0) {
                // Offline info: existing chapters vs chapters with no topics yet
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "বর্তমানে এই বিষয়ে ${toBanglaDigits(subjectChapters.size)}টি অধ্যায় যোগ করা আছে:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (subjectChapters.isEmpty()) {
                                "কোনো অধ্যায় যোগ করা নেই।"
                            } else {
                                subjectChapters.joinToString(" • ") {
                                    "অধ্যায় ${toBanglaDigits(it.chapterNumber)}: ${it.titleBn}"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (chaptersWithoutTopics.isNotEmpty()) {
                            Text(
                                text = "টপিকবিহীন অধ্যায়: ${chaptersWithoutTopics.joinToString(", ") { it.titleBn }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // Missing chapters (AI suggestions excluding already-added chapters)
                Text(
                    text = "যেসব অধ্যায় এখনো দেওয়া নেই (AI সাজেশন)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                if (!isAiAvailable) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (preferOfflineMode) {
                                    "অফলাইন মোড চালু থাকায় স্বয়ংক্রিয় AI অধ্যায় তালিকা লোড করা যাচ্ছে না। আপনি নিজে অনুপস্থিত অধ্যায় যোগ করতে বা API সেটিংস পরিবর্তন করতে পারেন।"
                                } else {
                                    "যেসব অধ্যায় এখনো দেওয়া নেই সেগুলো AI দিয়ে স্বয়ংক্রিয়ভাবে দেখতে API কী সেট করুন, অথবা নিচ থেকে নিজে অধ্যায় যোগ করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(
                                onClick = onOpenApiKeySettings,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("API কী সেটিংস খুলুন")
                            }
                        }
                    }
                } else {
                    when (chapterSuggestionState) {
                        is AiTaskState.Idle -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isOnline) {
                                    Text(
                                        text = "বর্তমানে ইন্টারনেট সংযোগ নেই। অনলাইনে এলে অনুপস্থিত অধ্যায় খুঁজুন অথবা নিচ থেকে নিজে অধ্যায় লিখুন।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        onRequestMissingChaptersAi("যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("অনুপস্থিত অধ্যায়গুলো দেখুন")
                                }
                            }
                        }
                        is AiTaskState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("যেসব অধ্যায় দেওয়া নেই তা খোঁজা হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiTaskState.Error -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = chapterSuggestionState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                OutlinedButton(
                                    onClick = {
                                        onRequestMissingChaptersAi("যেসব অধ্যায় এখনো এই বিষয়ে যোগ করা হয়নি সেগুলো দেখান")
                                    }
                                ) {
                                    Text("আবার চেষ্টা করুন")
                                }
                            }
                        }
                        is AiTaskState.Success -> {
                            val drafts = chapterSuggestionState.data
                            Text(
                                text = "এই অধ্যায়গুলো তালিকায় নেই (অযাচাইকৃত) — যেগুলো যোগ করতে চান টিক দিন:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            drafts.forEach { draft ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface,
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
                                            onCheckedChange = { onToggleChapterDraftSelection(draft.id) }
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
                                    onClick = onClearChapterDrafts,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    onClick = onApproveSelectedChapters,
                                    enabled = drafts.any { it.isSelected },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_missing_chapters_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("অধ্যায় যোগ করুন")
                                }
                            }
                        }
                    }
                }

                // Also allow quick manual missing chapter entry offline
                OutlinedButton(
                    onClick = { showInlineManualChapter = !showInlineManualChapter },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showInlineManualChapter) "হাতে লেখার ফর্ম লুকান" else "নিজে নতুন অধ্যায় লিখুন")
                }

                if (showInlineManualChapter) {
                    OutlinedTextField(
                        value = manualChapterNum,
                        onValueChange = { manualChapterNum = it.filter { c -> c.isDigit() } },
                        label = { Text("অধ্যায় নম্বর") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualChapterTitle,
                        onValueChange = { manualChapterTitle = it },
                        label = { Text("অধ্যায়ের শিরোনাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualChapterSummary,
                        onValueChange = { manualChapterSummary = it },
                        label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val num = (manualChapterNum.toIntOrNull() ?: nextSuggestedNum).coerceAtLeast(1)
                            if (manualChapterTitle.isNotBlank()) {
                                onSaveChapterManual(num, manualChapterTitle.trim(), manualChapterSummary.trim())
                            }
                        },
                        enabled = manualChapterTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("নতুন অধ্যায় সংরক্ষণ করুন")
                    }
                }
            } else {
                // Tab 1: Add topic to current chapter
                OutlinedTextField(
                    value = topicTitle,
                    onValueChange = { topicTitle = it },
                    label = { Text("টপিকের নাম") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_topic_title_input")
                )
                OutlinedTextField(
                    value = topicSubtopics,
                    onValueChange = { topicSubtopics = it },
                    label = { Text("উপ-টপিকসমূহ (ঐচ্ছিক)") },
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
                            if (topicTitle.isNotBlank()) {
                                onSaveTopicManual(topicTitle, topicSubtopics)
                            }
                        },
                        enabled = topicTitle.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_manual_topic_button")
                    ) {
                        Text("টপিক সংরক্ষণ")
                    }
                }
            }
        }
    }
}
