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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FlashcardEntity
import com.example.data.local.PracticeQuestionEntity
import com.example.domain.QuestionType
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.VerificationBadge
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudySemanticColors

@Composable
fun FlippableFlashcardCard(
    card: FlashcardEntity,
    onMastery: (Int) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var flipped by remember(card.id) { mutableStateOf(false) }
    val semantic = LocalStudySemanticColors.current
    val (masteryLabel, masteryBg, masteryFg) = when (card.masteryLevel) {
        2 -> Triple("আয়ত্ত", semantic.verifiedBg, semantic.verifiedFg)
        1 -> Triple("চর্চিত", semantic.aiBg, semantic.aiFg)
        else -> Triple("নতুন / কঠিন", semantic.unverifiedBg, semantic.unverifiedFg)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("flashcard_card_${card.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { flipped = !flipped }
                .padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(color = masteryBg, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = masteryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = masteryFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    VerificationBadge(status = card.verificationStatus)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "কার্ড মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (flipped) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (flipped) "উত্তর / ব্যাখ্যা (উল্টাতে ট্যাপ করুন)" else "ধারণা / প্রশ্ন (উত্তর দেখতে ট্যাপ করুন)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = if (flipped) card.backText else card.frontText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { onMastery(0) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুনরায় দেখব")
                }
                Button(
                    onClick = { onMastery(2) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মনে আছে")
                }
            }
        }
    }
}

@Composable
fun PracticeMcqCard(
    question: PracticeQuestionEntity,
    selectedOption: String?,
    onSelectOption: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleRevision: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalStudySemanticColors.current
    val options = remember(question) {
        listOf(
            "A" to question.optionA,
            "B" to question.optionB,
            "C" to question.optionC,
            "D" to question.optionD,
        ).filter { it.second.isNotBlank() }
    }
    val hasAnswered = selectedOption != null
    val normalizedCorrect = question.correctAnswer.trim().uppercase()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("mcq_card_${question.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "MCQ",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                    if (question.needsRevision) {
                        Surface(color = semantic.unverifiedBg, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "রিভিশন",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.unverifiedFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "প্রশ্ন বুকমার্ক",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            options.forEach { (letter, optText) ->
                val isSelected = selectedOption == letter
                val isCorrect = normalizedCorrect == letter || normalizedCorrect == optText.trim().uppercase()
                val bg = when {
                    !hasAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    isCorrect -> semantic.verifiedBg
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val fg = when {
                    !hasAnswered -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> semantic.verifiedFg
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val border = when {
                    !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> semantic.verifiedFg.copy(alpha = 0.5f)
                    isSelected -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(0.85.dp, border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectOption(letter) }
                        .testTag("mcq_option_${question.id}_$letter"),
                ) {
                    Text(
                        text = "$letter. $optText",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected || (hasAnswered && isCorrect)) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = fg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            if (hasAnswered) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "সঠিক উত্তর: ${question.correctAnswer}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (question.explanationText.isNotBlank()) {
                            Text(
                                text = question.explanationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(onClick = onToggleRevision) {
                    Text(
                        if (question.needsRevision) "রিভিশন তালিকা থেকে সরান" else "রিভিশনে রাখুন",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
fun PracticeCqCard(
    question: PracticeQuestionEntity,
    onToggleBookmark: () -> Unit,
    onToggleRevision: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(question.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(18.dp)
            .testTag("cq_card_${question.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "CQ / সৃজনশীল",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    VerificationBadge(status = question.verificationStatus)
                }
                Row {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = if (question.isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "প্রশ্ন বুকমার্ক",
                            tint = if (question.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "প্রশ্ন মুছুন",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Text(
                text = question.promptText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(if (expanded) "উত্তর নির্দেশিকা লুকান" else "উত্তর ও মূল পয়েন্ট দেখুন")
            }

            if (expanded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        if (question.correctAnswer.isNotBlank()) {
                            Text(
                                text = question.correctAnswer,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (question.explanationText.isNotBlank()) {
                            Text(
                                text = question.explanationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onToggleRevision) {
                    Text(
                        if (question.needsRevision) "রিভিশন শেষ" else "রিভিশনে রাখুন",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
fun AddFlashcardDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (front: String, back: String) -> Unit,
) {
    if (!open) return
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    LaunchedEffect(open) {
        if (open) {
            front = ""
            back = ""
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("নতুন ফ্ল্যাশকার্ড যোগ করুন", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("সামনের অংশ (প্রশ্ন / ধারণা)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("পিছনের অংশ (উত্তর / সংজ্ঞা)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                enabled = front.trim().isNotEmpty() && back.trim().isNotEmpty(),
                onClick = { onConfirm(front.trim(), back.trim()) },
            ) {
                Text("সংরক্ষণ")
            }
        },
    )
}

@Composable
fun AddPracticeQuestionDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        type: QuestionType,
        prompt: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correct: String,
        explanation: String,
    ) -> Unit,
) {
    if (!open) return
    var type by remember { mutableStateOf(QuestionType.MCQ) }
    var prompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correct by remember { mutableStateOf("A") }
    var explanation by remember { mutableStateOf("") }

    LaunchedEffect(open) {
        if (open) {
            type = QuestionType.MCQ
            prompt = ""
            optA = ""
            optB = ""
            optC = ""
            optD = ""
            correct = "A"
            explanation = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("নতুন অনুশীলন প্রশ্ন", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SelectableChoiceChip(
                        label = "MCQ",
                        selected = type == QuestionType.MCQ,
                        onClick = { type = QuestionType.MCQ },
                        modifier = Modifier.weight(1f),
                    )
                    SelectableChoiceChip(
                        label = "CQ / সৃজনশীল",
                        selected = type == QuestionType.CQ,
                        onClick = { type = QuestionType.CQ },
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text(if (type == QuestionType.MCQ) "প্রশ্ন লিখুন" else "উদ্দীপক ও প্রশ্ন লিখুন") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (type == QuestionType.MCQ) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("অপশন A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("অপশন B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("অপশন C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("অপশন D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("সঠিক উত্তর", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("A", "B", "C", "D").forEach { letter ->
                            SelectableChoiceChip(
                                label = letter,
                                selected = correct == letter,
                                onClick = { correct = letter },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = correct,
                        onValueChange = { correct = it },
                        label = { Text("মূল উত্তর সংকেত") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("ব্যাখ্যা (ঐচ্ছিক)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
        confirmButton = {
            Button(
                enabled = prompt.trim().isNotEmpty(),
                onClick = {
                    onConfirm(type, prompt.trim(), optA, optB, optC, optD, correct, explanation)
                },
            ) {
                Text("সংরক্ষণ")
            }
        },
    )
}
