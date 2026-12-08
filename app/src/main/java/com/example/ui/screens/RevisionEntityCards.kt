package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.domain.ChapterRevisionRecord
import com.example.domain.RevisionConfidence
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.PaperBadge
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChapterRevisionCard(
    chapter: ChapterEntity,
    subject: SubjectEntity?,
    record: ChapterRevisionRecord?,
    completedTopicCount: Int,
    totalTopicCount: Int,
    flashcardCount: Int,
    needsRevisionQuestionCount: Int,
    isSelectedForAi: Boolean,
    onLogRevision: (RevisionConfidence) -> Unit,
    onResetRevision: () -> Unit,
    onRunAiGuide: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenChapter: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val revCount = record?.revisionCount ?: 0

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        baseColor = if (isSelectedForAi) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("revision_chapter_card_${chapter.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    if (subject != null) {
                        Text(
                            text = subject.nameBn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        PaperBadge(label = subject.paperLabel)
                    }
                    ChapterPriorityBadge(priorityLevel = chapter.priorityLevel)
                }

                if (revCount > 0 && record != null) {
                    val badgeBg = when (record.confidence) {
                        RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.errorContainer
                        RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
                        RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val badgeFg = when (record.confidence) {
                        RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.onErrorContainer
                        RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
                        RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    Surface(
                        shape = CircleShape,
                        color = badgeBg,
                    ) {
                        Text(
                            text = "${record.confidence.shortBn} • ${GuidanceEngine.toBanglaDigits(revCount)}বার",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "রিভিশন বাকি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (totalTopicCount > 0) {
                    Text(
                        text = "টপিক: ${GuidanceEngine.toBanglaDigits(completedTopicCount)}/${GuidanceEngine.toBanglaDigits(totalTopicCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chapter.noteText.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "নোট সংরক্ষিত",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (flashcardCount > 0) {
                    Text(
                        text = "ফ্ল্যাশকার্ড: ${GuidanceEngine.toBanglaDigits(flashcardCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (needsRevisionQuestionCount > 0) {
                    Text(
                        text = "ভুল/রিভিশন প্রশ্ন: ${GuidanceEngine.toBanglaDigits(needsRevisionQuestionCount)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (record != null && record.lastRevisedAtMs > 0L) {
                    Text(
                        text = "সর্বশেষ: ${formatRevisionTimeBn(record.lastRevisedAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                RevisionConfidence.entries.forEach { conf ->
                    val isCurrent = revCount > 0 && record?.confidence == conf
                    val chipBg = when {
                        isCurrent && conf == RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.errorContainer
                        isCurrent && conf == RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.tertiaryContainer
                        isCurrent && conf == RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.primaryContainer
                        else -> studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    }
                    val chipFg = when {
                        isCurrent && conf == RevisionConfidence.NEEDS_WORK -> MaterialTheme.colorScheme.onErrorContainer
                        isCurrent && conf == RevisionConfidence.MODERATE -> MaterialTheme.colorScheme.onTertiaryContainer
                        isCurrent && conf == RevisionConfidence.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val chipShape = RoundedCornerShape(12.dp)
                    Surface(
                        shape = chipShape,
                        color = chipBg,
                        border = BorderStroke(
                            0.85.dp,
                            if (isCurrent) chipFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .studyInteractiveSurface(shape = chipShape, onClick = { onLogRevision(conf) })
                            .testTag("rev_log_${chapter.id}_${conf.name}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = conf.shortBn,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = chipFg,
                                maxLines = 1,
                            )
                        }
                    }
                }
                if (revCount > 0) {
                    IconButton(
                        onClick = onResetRevision,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "রিভিশন রিসেট করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onRunAiGuide,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_ch_ai_${chapter.id}"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI শিট", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenQuiz,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_ch_quiz_${chapter.id}"),
                ) {
                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কুইজ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                TextButton(
                    onClick = onOpenChapter,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rev_ch_open_${chapter.id}"),
                ) {
                    Text("অধ্যায় খুলুন", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookRevisionCard(
    subject: SubjectEntity,
    totalChapters: Int,
    revisedChapters: Int,
    masteredChapters: Int,
    weakChapters: Int,
    notesCount: Int,
    weakQuestionsCount: Int,
    onViewBookChapters: () -> Unit,
    onLogWholeBookRevision: (RevisionConfidence) -> Unit,
    onRunBookAiGuide: () -> Unit,
    onOpenBookQuiz: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val fraction = if (totalChapters > 0) revisedChapters.toFloat() / totalChapters.toFloat() else 0f
    val percent = (fraction * 100f).roundToInt().coerceIn(0, 100)

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("revision_book_card_${subject.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = subject.nameBn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        PaperBadge(label = subject.paperLabel)
                    }
                    Text(
                        text = "${subject.category} • বিষয় কোড: ${subject.codeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${GuidanceEngine.toBanglaDigits(percent)}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                strokeCap = StrokeCap.Round,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "রিভিশন: ${GuidanceEngine.toBanglaDigits(revisedChapters)}/${GuidanceEngine.toBanglaDigits(totalChapters)} অধ্যায়",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "আয়ত্ত: ${GuidanceEngine.toBanglaDigits(masteredChapters)}টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (weakChapters > 0) {
                    Text(
                        text = "দুর্বল: ${GuidanceEngine.toBanglaDigits(weakChapters)}টি",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = "নোট: ${GuidanceEngine.toBanglaDigits(notesCount)}টি",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (weakQuestionsCount > 0) {
                    Text(
                        text = "বাকি প্রশ্ন: ${GuidanceEngine.toBanglaDigits(weakQuestionsCount)}টি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onViewBookChapters,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_book_chapters_${subject.id}"),
                ) {
                    Text("অধ্যায়সমূহ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRunBookAiGuide,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_book_ai_${subject.id}"),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI বই গাইড", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { onLogWholeBookRevision(RevisionConfidence.MASTERED) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_book_mark_done_${subject.id}"),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পুরো বই রিভিশন ✓", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenBookQuiz,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("rev_book_quiz_${subject.id}"),
                ) {
                    Icon(Icons.Outlined.Quiz, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("বই কুইজ", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

fun formatRevisionTimeBn(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "এখনো হয়নি"
    val diffDays = TimeUnit.MILLISECONDS.toDays((nowMs - timestampMs).coerceAtLeast(0L)).toInt()
    return when {
        diffDays <= 0 -> "আজ"
        diffDays == 1 -> "গতকাল"
        diffDays < 7 -> "${GuidanceEngine.toBanglaDigits(diffDays)} দিন আগে"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestampMs))
    }
}
