package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.AiTaskState
import com.example.domain.ChapterPriority
import com.example.domain.ChapterWithDetails
import com.example.domain.VerificationStatus
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.ChapterPrioritySelectorRow
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.VerificationBadge
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyHeroBentoPanel
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.theme.LocalStudyTextMerge

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChapterOverviewBentoCard(
    details: ChapterWithDetails,
    onToggleCompleted: () -> Unit,
    onToggleVerified: () -> Unit,
    onSelectPriority: (ChapterPriority) -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val chapter = details.chapter
    val isVerified = chapter.verificationStatus == VerificationStatus.USER_VERIFIED

    StudyHeroBentoPanel(cornerRadius = 26.dp) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            if (chapter.summaryBn.isNotBlank()) {
                Text(
                    text = chapter.summaryBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VerificationBadge(status = chapter.verificationStatus)
                SelectableChoiceChip(
                    label = if (chapter.isCompleted) "অধ্যায় সম্পন্ন" else "অধ্যায় সম্পন্ন করুন",
                    selected = chapter.isCompleted,
                    onClick = onToggleCompleted,
                    modifier = Modifier.testTag("chapter_complete_chip"),
                )
                SelectableChoiceChip(
                    label = if (isVerified) "যাচাই বাতিল" else "যাচাইকৃত চিহ্নিত করুন",
                    selected = isVerified,
                    onClick = onToggleVerified,
                    modifier = Modifier.testTag("chapter_verify_chip"),
                )
            }

            if (details.totalTopicCount > 0) {
                val fraction = details.completedTopicCount.toFloat() / details.totalTopicCount.toFloat()
                val pct = (fraction * 100).toInt()
                LabeledProgressBar(
                    progress = fraction,
                    percent = pct,
                    label = "টপিক অগ্রগতি (${GuidanceEngine.toBanglaDigits(details.completedTopicCount)}/${GuidanceEngine.toBanglaDigits(details.totalTopicCount)})",
                )
            }

            ChapterPrioritySelectorRow(
                selectedPriority = chapter.priorityLevel,
                onSelect = onSelectPriority,
            )
        }
    }
}

@Composable
internal fun ChapterPracticeLauncherCard(
    flashcardCount: Int,
    questionCount: Int,
    onOpenPractice: () -> Unit,
) {
    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        onClick = onOpenPractice,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_chapter_practice_button"),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(13.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = "ফ্ল্যাশকার্ড, MCQ ও সৃজনশীল অনুশীলন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "ফ্ল্যাশকার্ড ${GuidanceEngine.toBanglaDigits(flashcardCount)}টি • প্রশ্ন ${GuidanceEngine.toBanglaDigits(questionCount)}টি",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "অনুশীলন খুলুন",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TopicRowCard(
    topic: SyllabusTopicEntity,
    onToggleComplete: () -> Unit,
    onToggleVerify: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    StudyGlassCard(
        cornerRadius = 20.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topic_card_${topic.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = if (topic.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (topic.isCompleted) "অসম্পন্ন করুন" else "সম্পন্ন করুন",
                    tint = if (topic.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = topic.titleBn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (topic.subtopicsText.isNotBlank()) {
                    Text(
                        text = topic.subtopicsText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    VerificationBadge(status = topic.verificationStatus)
                    TextButton(onClick = onToggleVerify) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (topic.verificationStatus == VerificationStatus.USER_VERIFIED) "যাচাই বাতিল" else "যাচাই করুন",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Column {
                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (topic.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "টপিক বুকমার্ক",
                        tint = if (topic.isBookmarked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "টপিক মুছুন",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChapterNotesEditorCard(
    noteDraft: String,
    storedNote: String,
    noteSavedBanner: Boolean,
    onDraftChange: (String) -> Unit,
    onSaveNote: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val isDirty = noteDraft != storedNote

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            OutlinedTextField(
                value = noteDraft,
                onValueChange = onDraftChange,
                label = { Text("অধ্যায়ের মূল সূত্র, সংজ্ঞা বা পয়েন্ট লিখুন") },
                minLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("chapter_note_input"),
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when {
                        noteSavedBanner && !isDirty -> "লোকাল স্টোরেজে সংরক্ষিত হয়েছে"
                        isDirty -> "অসংরক্ষিত পরিবর্তন রয়েছে"
                        else -> "ডিভাইসে অফলাইন সংরক্ষিত"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDirty) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
                Button(
                    enabled = isDirty,
                    onClick = onSaveNote,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(enabled = isDirty)
                        .testTag("save_chapter_note_button"),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নোট সংরক্ষণ")
                }
            }
        }
    }
}

@Composable
internal fun ChapterAiDraftCard(
    isAiActive: Boolean,
    preferOfflineMode: Boolean,
    aiNoteState: AiTaskState<String>,
    aiEditableDraft: String,
    onAiDraftChange: (String) -> Unit,
    onOpenAiSettings: () -> Unit,
    onRequestDraft: (Boolean) -> Unit,
    onClearDraft: () -> Unit,
    onApproveAndAppend: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_ai_draft_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "AI নোট ও অধ্যয়ন খসড়া সহকারী",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!isAiActive) {
                Text(
                    text = if (preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। AI নোট খসড়া পেতে AI মোড সেটিংস থেকে অনলাইন মোড চালু করুন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
                OutlinedButton(
                    onClick = onOpenAiSettings,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("AI ও অফলাইন মোড সেটিংস")
                }
            } else {
                when (aiNoteState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = "এই অধ্যায়ের সংজ্ঞা, মূল পয়েন্ট এবং পরীক্ষার টিপস দিয়ে খসড়া নোট তৈরি করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onRequestDraft(false) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("generate_chapter_ai_note_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI নোট খসড়া তৈরি করুন")
                        }
                    }
                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 2)
                    }
                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = aiNoteState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onRequestDraft(true) }) {
                                Text("আবার চেষ্টা করুন")
                            }
                            TextButton(onClick = onClearDraft) {
                                Text("বাতিল")
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        OutlinedTextField(
                            value = aiEditableDraft,
                            onValueChange = onAiDraftChange,
                            label = { Text("খসড়া পর্যালোচনা ও সম্পাদনা করুন") },
                            minLines = 5,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = onClearDraft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                            ) {
                                Text("বাতিল")
                            }
                            Button(
                                onClick = onApproveAndAppend,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback()
                                    .testTag("approve_ai_note_button"),
                            ) {
                                Text("নোটে সংরক্ষণ")
                            }
                        }
                    }
                }
            }
        }
    }
}
