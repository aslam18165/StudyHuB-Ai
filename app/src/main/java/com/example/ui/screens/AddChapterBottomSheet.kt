package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionItem
import com.example.domain.AiTaskState
import com.example.domain.ChapterDraftItem
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.designsystem.StudyGlassBottomSheet
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddChapterBottomSheet(
    subject: SubjectEntity,
    existingChapters: List<ChapterEntity>,
    isAiAvailable: Boolean,
    preferOfflineMode: Boolean,
    suggestionState: AiTaskState<List<ChapterDraftItem>>,
    onDismiss: () -> Unit,
    onAddManual: (Int, String, String) -> Unit,
    onRequestSuggestions: (String, Boolean) -> Unit,
    onToggleDraft: (String) -> Unit,
    onApproveDrafts: () -> Unit,
    onClearDrafts: () -> Unit,
    onOpenAiSettings: () -> Unit,
    quickSuggestionState: AiTaskState<AiContextSuggestionBundle> = AiTaskState.Idle,
    onRequestQuickSuggestions: (() -> Unit)? = null,
    onApplyQuickSuggestion: ((AiSuggestionItem) -> Unit)? = null,
    onDismissQuickSuggestions: (() -> Unit)? = null,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val nextNum = remember(existingChapters) {
        (existingChapters.maxOfOrNull { it.chapterNumber } ?: 0) + 1
    }
    var chapterNumText by remember { mutableStateOf(nextNum.toString()) }
    var chapterTitle by remember { mutableStateOf("") }
    var chapterSummary by remember { mutableStateOf("") }
    var aiHint by remember { mutableStateOf("") }

    StudyGlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "অধ্যায় যোগ করুন",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${subject.nameBn} (${subject.paperLabel})",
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

            StudySegmentedPillBar(
                items = listOf(0, 1),
                selectedItem = selectedTab,
                labelProvider = { if (it == 0) "নিজে লিখুন" else "AI সাজেশন" },
                onSelect = { selectedTab = it },
            )

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = chapterNumText,
                    onValueChange = { raw ->
                        chapterNumText = GuidanceEngine.normalizeDigitsToAscii(raw).filter { it.isDigit() }
                    },
                    label = { Text("অধ্যায় নম্বর") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it },
                    label = { Text("অধ্যায়ের শিরোনাম") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_chapter_title_input"),
                )
                OutlinedTextField(
                    value = chapterSummary,
                    onValueChange = { chapterSummary = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    enabled = chapterTitle.trim().isNotEmpty(),
                    onClick = {
                        val num = maxOf(1, chapterNumText.toIntOrNull() ?: nextNum)
                        onAddManual(num, chapterTitle.trim(), chapterSummary.trim())
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(enabled = chapterTitle.trim().isNotEmpty())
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!isAiAvailable) {
                    StudyGlassCard(
                        cornerRadius = 16.dp,
                        baseColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Text(
                                text = if (preferOfflineMode) {
                                    "অফলাইন মোড চালু আছে। AI সাজেশন পেতে AI মোড সেটিংস খুলুন।"
                                } else {
                                    "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onOpenAiSettings,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            ) {
                                Text("AI মোড সেটিংস খুলুন")
                            }
                        }
                    }
                } else {
                    when (suggestionState) {
                        is AiTaskState.Idle -> {
                            Button(
                                onClick = { onRequestSuggestions(aiHint, false) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("অনুপস্থিত অধ্যায়ের সাজেশন আনুন")
                            }
                        }
                        is AiTaskState.Loading -> {
                            AiSuggestionSkeleton(rowCount = 3)
                        }
                        is AiTaskState.Error -> {
                            Text(
                                text = suggestionState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            OutlinedButton(
                                onClick = { onRequestSuggestions(aiHint, true) },
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                        }
                        is AiTaskState.Success -> {
                            suggestionState.data.forEach { draft ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = studyCardContainerColor(),
                                    border = BorderStroke(
                                        width = if (draft.isSelected) 1.35.dp else 0.85.dp,
                                        color = if (draft.isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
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
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = onClearDrafts,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    enabled = suggestionState.data.any { it.isSelected },
                                    onClick = onApproveDrafts,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback(enabled = suggestionState.data.any { it.isSelected }),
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
            Spacer(Modifier.height(8.dp))
        }
    }
}
