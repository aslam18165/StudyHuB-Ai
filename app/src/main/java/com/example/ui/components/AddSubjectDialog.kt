package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionItem
import com.example.domain.AiTaskState
import com.example.domain.SubjectDifficulty
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyGlassDialogFrame
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddSubjectDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, paper: String, category: String, code: String) -> Unit,
    onConfirmWithDifficulty: ((name: String, paper: String, category: String, code: String, difficulty: SubjectDifficulty) -> Unit)? = null,
    aiSuggestionState: AiTaskState<AiContextSuggestionBundle> = AiTaskState.Idle,
    onRequestAiSuggestions: (() -> Unit)? = null,
    onApplyAiSuggestion: ((AiSuggestionItem) -> Unit)? = null,
) {
    if (!open) return

    var name by remember { mutableStateOf("") }
    var paper by remember { mutableStateOf("১ম পত্র") }
    var category by remember { mutableStateOf("ব্যবসায় শিক্ষা") }
    var code by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(SubjectDifficulty.MEDIUM) }

    LaunchedEffect(open) {
        if (open) {
            name = ""
            paper = "১ম পত্র"
            category = "ব্যবসায় শিক্ষা"
            code = ""
            difficulty = SubjectDifficulty.MEDIUM
        }
    }

    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = "নতুন বিষয় যোগ করুন",
        subtitle = "পছন্দের বিষয়, পত্র ও কঠিনতার স্তর নির্ধারণ করুন",
        icon = Icons.Outlined.MenuBook,
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("বাতিল")
            }
            Button(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        val cleanCode = code.trim().ifEmpty { "কাস্টম" }
                        if (onConfirmWithDifficulty != null) {
                            onConfirmWithDifficulty(clean, paper, category, cleanCode, difficulty)
                        } else {
                            onConfirm(clean, paper, category, cleanCode)
                        }
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback(enabled = name.trim().isNotEmpty())
                    .testTag("confirm_add_subject_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            if (onRequestAiSuggestions != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onRequestAiSuggestions,
                        enabled = aiSuggestionState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback(enabled = aiSuggestionState !is AiTaskState.Loading)
                            .testTag("dialog_subject_ai_suggestion_button"),
                    ) {
                        if (aiSuggestionState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (aiSuggestionState is AiTaskState.Loading) {
                                "বিষয় বিশ্লেষণ হচ্ছে..."
                            } else {
                                "AI Suggestion (প্রয়োজনীয় বিষয় খুঁজুন)"
                            },
                        )
                    }

                    if (aiSuggestionState is AiTaskState.Loading) {
                        AiSuggestionSkeleton(rowCount = 2)
                    } else if (aiSuggestionState is AiTaskState.Success) {
                        val items = aiSuggestionState.data.items
                        if (items.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = studyCardContainerColor(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = aiSuggestionState.data.summaryBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    items.take(3).forEach { item ->
                                        StudyGlassCard(
                                            cornerRadius = 14.dp,
                                            enabled = !item.isApplied,
                                            onClick = {
                                                name = item.subjectName.ifBlank { item.titleBn }
                                                if (item.subjectPaper.isNotBlank()) paper = item.subjectPaper
                                                if (item.subjectCategory.isNotBlank()) category = item.subjectCategory
                                                if (item.subjectCode.isNotBlank()) code = item.subjectCode
                                                difficulty = item.suggestedDifficulty
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.titleBn,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        text = "${item.suggestedDifficulty.labelBn} • ${item.reasonBn}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                TextButton(
                                                    enabled = !item.isApplied,
                                                    onClick = {
                                                        if (onApplyAiSuggestion != null) {
                                                            onApplyAiSuggestion(item)
                                                        } else {
                                                            onConfirmWithDifficulty?.invoke(
                                                                item.subjectName.ifBlank { item.titleBn },
                                                                item.subjectPaper,
                                                                item.subjectCategory,
                                                                item.subjectCode.ifBlank { "কাস্টম" },
                                                                item.suggestedDifficulty,
                                                            ) ?: onConfirm(
                                                                item.subjectName.ifBlank { item.titleBn },
                                                                item.subjectPaper,
                                                                item.subjectCategory,
                                                                item.subjectCode.ifBlank { "কাস্টম" },
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.isApplied) Icons.Outlined.Check else Icons.Outlined.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(if (item.isApplied) " যুক্ত" else " ১-ট্যাপ যোগ")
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

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("বিষয়ের নাম (যেমন: অর্থনীতি)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_subject_name_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "পত্র",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("১ম পত্র", "২য় পত্র", "আবশ্যিক").forEach { option ->
                        SelectableChoiceChip(
                            label = option,
                            selected = paper == option,
                            onClick = { paper = option },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "বিভাগ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("ব্যবসায় শিক্ষা", "আবশ্যিক").forEach { cat ->
                        SelectableChoiceChip(
                            label = cat,
                            selected = category == cat,
                            onClick = { category = cat },
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "কঠিনতা (সহজ / মাঝারি / কঠিন)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SubjectDifficulty.entries.forEach { diff ->
                        SelectableChoiceChip(
                            label = diff.labelBn,
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("বিষয় কোড (ঐচ্ছিক, যেমন: ১০৯)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
