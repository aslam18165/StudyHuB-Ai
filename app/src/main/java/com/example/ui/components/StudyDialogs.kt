package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.DailyIntensity
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyGlassDialogFrame
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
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
    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = title,
        icon = Icons.Outlined.Info,
        actions = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("বুঝেছি")
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            items.forEach { (label, value) ->
                StudyGlassCard(
                    cornerRadius = 16.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (!footerNote.isNullOrBlank()) {
                Surface(
                    color = studyCardContainerColor(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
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
    }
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

    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = "পড়ার লক্ষ্য ও গতি নির্ধারণ",
        subtitle = "সিলেবাস শেষ করার সময়সীমা বা দৈনিক গতি বেছে নিন",
        icon = Icons.Outlined.Flag,
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("বাতিল")
            }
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
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback(enabled = mode != 0 || parsedDays != null)
                    .testTag("save_target_days_button"),
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            StudySegmentedPillBar(
                items = listOf(0, 1),
                selectedItem = mode,
                labelProvider = { if (it == 0) "দিন অনুযায়ী লক্ষ্য" else "দৈনিক গতি" },
                onSelect = { mode = it },
            )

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
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_days_input"),
                )
                if (parsedDays != null && remainingChaptersCount > 0) {
                    val perDay = max(1, ceil(remainingChaptersCount.toDouble() / parsedDays).toInt())
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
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
                    val shape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = shape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            studyCardContainerColor(MaterialTheme.colorScheme.surface)
                        },
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 0.85.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .studyInteractiveSurface(
                                shape = shape,
                                onClick = { selectedIntensity = level },
                            ),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "${level.labelBn} (${level.descriptionBn})",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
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
    }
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
    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = title,
        icon = Icons.Outlined.WarningAmber,
        iconTint = MaterialTheme.colorScheme.error,
        actions = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("বাতিল")
            }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback(),
            ) {
                Text(confirmLabel)
            }
        },
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
