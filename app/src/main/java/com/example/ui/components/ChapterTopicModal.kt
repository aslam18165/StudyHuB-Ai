package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "টপিক ও অনুপস্থিত অধ্যায়",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${subject.nameBn} (${subject.paperLabel}) • অধ্যায় ${GuidanceEngine.toBanglaDigits(currentChapter.chapterNumber)}: ${currentChapter.titleBn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectableChoiceChip(
                    label = "যেসব অধ্যায় দেওয়া নেই",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_missing_chapters_tab"),
                )
                SelectableChoiceChip(
                    label = "টপিক লিখুন",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_add_topic_tab"),
                )
            }

            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                if (!isAiAvailable) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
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
                                        "যেসব অধ্যায় এখনো দেওয়া নেই সেগুলো AI দিয়ে স্বয়ংক্রিয়ভাবে দেখতে Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন, অথবা নিচ থেকে নিজে অধ্যায় যোগ করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (!authError.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = authError,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = onClearAuthError) {
                                            Text("বন্ধ")
                                        }
                                    }
                                }
                            }
                            if (!preferOfflineMode && !isSignedIn) {
                                Button(
                                    enabled = !authActionBusy,
                                    onClick = onSignInWithGoogle,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    if (authActionBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (authActionBusy) "সাইন-ইন হচ্ছে..." else "Google অ্যাকাউন্ট দিয়ে সাইন-ইন করুন")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onOpenAiSettings,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("AI ও অফলাইন মোড সেটিংস খুলুন")
                                }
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
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("অনুপস্থিত অধ্যায়গুলো দেখুন")
                            }
                        }
                        is AiTaskState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text(
                                    text = "যেসব অধ্যায় দেওয়া নেই তা খোঁজা হচ্ছে...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                                ) {
                                    Text("নতুন করে আনুন")
                                }
                            }
                            drafts.forEach { draft ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleChapterDraftSelection(draft.id) },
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
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    enabled = drafts.any { it.isSelected },
                                    onClick = onApproveSelectedChapters,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("approve_missing_chapters_button"),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("অধ্যায় যোগ করুন")
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showInlineManualChapter = !showInlineManualChapter },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showInlineManualChapter) "হাতে লেখার ফর্ম লুকান" else "নিজে নতুন অধ্যায় লিখুন")
                }

                if (showInlineManualChapter) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = manualChapterTitle,
                                onValueChange = { manualChapterTitle = it },
                                label = { Text("অধ্যায়ের শিরোনাম") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = manualChapterSummary,
                                onValueChange = { manualChapterSummary = it },
                                label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                enabled = manualChapterTitle.trim().isNotEmpty(),
                                onClick = {
                                    val num = maxOf(1, manualChapterNum.toIntOrNull() ?: nextSuggestedNum)
                                    onSaveChapterManual(num, manualChapterTitle.trim(), manualChapterSummary.trim())
                                },
                                modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        enabled = topicTitle.trim().isNotEmpty(),
                        onClick = { onSaveTopicManual(topicTitle.trim(), topicSubtopics.trim()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_manual_topic_button"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("টপিক সংরক্ষণ")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
