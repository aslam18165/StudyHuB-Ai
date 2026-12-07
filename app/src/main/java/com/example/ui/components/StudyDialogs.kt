package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.local.GuidanceEngine
import com.example.domain.AiContextSuggestionBundle
import com.example.domain.AiSuggestionItem
import com.example.domain.AiTaskState
import com.example.domain.DailyIntensity
import com.example.domain.SubjectDifficulty
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun StudyInfoDialog(
    open: Boolean,
    title: String,
    items: List<Pair<String, String>>,
    footerNote: String? = null,
    onDismiss: () -> Unit,
) {
    if (!open) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                items.forEach { (label, value) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!footerNote.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = footerNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("বুঝেছি")
            }
        },
    )
}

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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("নতুন বিষয় যোগ করুন", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                if (onRequestAiSuggestions != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onRequestAiSuggestions,
                            enabled = aiSuggestionState !is AiTaskState.Loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_subject_ai_suggestion_button"),
                        ) {
                            if (aiSuggestionState is AiTaskState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.size(6.dp))
                            Text(
                                if (aiSuggestionState is AiTaskState.Loading) {
                                    "বিষয় বিশ্লেষণ হচ্ছে..."
                                } else {
                                    "AI Suggestion (প্রয়োজনীয় বিষয় খুঁজুন)"
                                }
                            )
                        }

                        if (aiSuggestionState is AiTaskState.Success) {
                            val items = aiSuggestionState.data.items
                            if (items.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Text(
                                            text = aiSuggestionState.data.summaryBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        items.take(3).forEach { item ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = !item.isApplied) {
                                                        name = item.subjectName.ifBlank { item.titleBn }
                                                        if (item.subjectPaper.isNotBlank()) paper = item.subjectPaper
                                                        if (item.subjectCategory.isNotBlank()) category = item.subjectCategory
                                                        if (item.subjectCode.isNotBlank()) code = item.subjectCode
                                                        difficulty = item.suggestedDifficulty
                                                    },
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                                    ) {
                                                        Icon(
                                                            imageVector = if (item.isApplied) Icons.Filled.Check else Icons.Filled.Add,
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
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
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
                modifier = Modifier.testTag("confirm_add_subject_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyGoalDialog(
    open: Boolean,
    currentTargetDays: Int?,
    currentIntensity: DailyIntensity,
    remainingChaptersCount: Int,
    onDismiss: () -> Unit,
    onSaveTargetDays: (Int?) -> Unit,
    onSelectIntensity: (DailyIntensity) -> Unit,
) {
    if (!open) return

    var mode by remember { mutableIntStateOf(if (currentTargetDays != null) 0 else 1) }
    var daysText by remember { mutableStateOf(currentTargetDays?.toString() ?: "30") }
    var selectedIntensity by remember { mutableStateOf(currentIntensity) }

    LaunchedEffect(open, currentTargetDays, currentIntensity) {
        if (open) {
            mode = if (currentTargetDays != null) 0 else 1
            daysText = currentTargetDays?.toString() ?: "30"
            selectedIntensity = currentIntensity
        }
    }

    val parsedDays = daysText.toIntOrNull()?.takeIf { it in 1..730 }
    val presets = listOf(15, 30, 45, 60, 90)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("পড়ার লক্ষ্য ও গতি নির্ধারণ", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectableChoiceChip(
                        label = "দিন অনুযায়ী লক্ষ্য",
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        modifier = Modifier.weight(1f),
                    )
                    SelectableChoiceChip(
                        label = "দৈনিক গতি",
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (mode == 0) {
                    Text(
                        text = "বাকি ${GuidanceEngine.toBanglaDigits(remainingChaptersCount)}টি অধ্যায় কত দিনের মধ্যে শেষ করতে চান?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { preset ->
                            SelectableChoiceChip(
                                label = "${GuidanceEngine.toBanglaDigits(preset)} দিন",
                                selected = parsedDays == preset,
                                onClick = { daysText = preset.toString() },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { raw ->
                            val ascii = GuidanceEngine.normalizeDigitsToAscii(raw)
                                .filter { it.isDigit() }
                                .take(3)
                            daysText = ascii
                        },
                        label = { Text("দিন সংখ্যা লিখুন (১ - ৭৩০)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_days_input"),
                    )
                    if (parsedDays != null && remainingChaptersCount > 0) {
                        val perDay = max(1, ceil(remainingChaptersCount.toDouble() / parsedDays).toInt())
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = "${GuidanceEngine.toBanglaDigits(parsedDays)} দিনে শেষ করতে প্রতিদিন গড়ে ${GuidanceEngine.toBanglaDigits(perDay)}টি অধ্যায় পড়া প্রয়োজন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = "নির্দিষ্ট দিন ছাড়াই প্রতিদিনের অধ্যায় ও টপিকের পরিমাণ বাছাই করুন:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DailyIntensity.entries.forEach { level ->
                        val selected = selectedIntensity == level
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 0.85.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIntensity = level },
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = "${level.labelBn} (${level.descriptionBn})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                enabled = mode != 0 || parsedDays != null,
                onClick = {
                    if (mode == 0) {
                        if (parsedDays != null) {
                            onSaveTargetDays(parsedDays)
                            onDismiss()
                        }
                    } else {
                        onSelectIntensity(selectedIntensity)
                        onSaveTargetDays(null)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_target_days_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    )
}

@Composable
fun ConfirmDestructiveDialog(
    open: Boolean,
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (!open) return
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
fun SelectableChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.85.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
