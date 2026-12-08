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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.data.local.SyllabusTopicEntity
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyTargetTopicItem
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletedTodayRecCard(
    rec: DailyRecommendationItem,
    verifiedBg: Color,
    verifiedFg: Color,
    onOpenChapter: () -> Unit,
    onRestoreToday: () -> Unit,
    onUndoTopic: (Int, DailyTargetTopicItem) -> Unit,
) {
    StudyGlassCard(
        cornerRadius = 20.dp,
        elevatedDepth = false,
        onClick = onOpenChapter,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_today_card_${rec.chapterId}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${rec.subjectNameBn} (${rec.paperLabel})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = verifiedBg,
                ) {
                    Text(
                        text = if (rec.isChapterCompleted) "অধ্যায় সম্পন্ন" else "আজকের অংশ সম্পন্ন",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = verifiedFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(rec.chapterNumber)}: ${rec.chapterTitleBn}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (rec.isTodayTargetCompleted) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            val doneTopicsWithIndex = rec.targetTopics
                .mapIndexed { idx, topic -> idx to topic }
                .filter { it.second.isCompleted }

            if (doneTopicsWithIndex.isNotEmpty()) {
                Text(
                    text = "সম্পন্ন টপিক (অসমাপ্ত করতে টপিকে চাপুন):",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    doneTopicsWithIndex.forEach { (idx, topic) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = verifiedBg.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, verifiedFg.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUndoTopic(idx, topic) }
                                .testTag("undo_today_topic_${rec.chapterId}_$idx"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = verifiedFg,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = topic.titleBn,
                                    style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                    color = verifiedFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = "অসমাপ্ত করুন",
                                    tint = verifiedFg,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onRestoreToday,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback()
                    .testTag("restore_today_rec_${rec.chapterId}"),
            ) {
                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("আবার আজকের প্রস্তাবিত পড়ায় ফেরান")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletedChapterRestoreCard(
    chapter: ChapterEntity,
    subject: SubjectEntity?,
    topicCount: Int,
    verifiedBg: Color,
    verifiedFg: Color,
    onOpenChapter: () -> Unit,
    onMarkIncomplete: () -> Unit,
    onAddBackToToday: () -> Unit,
) {
    StudyGlassCard(
        cornerRadius = 20.dp,
        elevatedDepth = false,
        onClick = onOpenChapter,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_chapter_card_${chapter.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = subject?.let { "${it.nameBn} (${it.paperLabel})" } ?: "বিষয়",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = verifiedBg,
                ) {
                    Text(
                        text = if (topicCount > 0) {
                            "${GuidanceEngine.toBanglaDigits(topicCount)} টপিক সম্পন্ন"
                        } else {
                            "অধ্যায় সম্পন্ন"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = verifiedFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.LineThrough,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onMarkIncomplete,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("uncomplete_chapter_${chapter.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("অসমাপ্ত করুন")
                }
                FilledTonalButton(
                    onClick = onAddBackToToday,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("repropose_chapter_${chapter.id}"),
                ) {
                    Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("আজকের পড়ায় ফেরান")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompletedPartialTopicsCard(
    chapter: ChapterEntity,
    subject: SubjectEntity?,
    completedTopics: List<SyllabusTopicEntity>,
    verifiedBg: Color,
    verifiedFg: Color,
    onOpenChapter: () -> Unit,
    onReopenTopic: (Long) -> Unit,
) {
    StudyGlassCard(
        cornerRadius = 20.dp,
        elevatedDepth = false,
        onClick = onOpenChapter,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_partial_card_${chapter.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Text(
                text = subject?.let { "${it.nameBn} (${it.paperLabel})" } ?: "বিষয়",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "শেষ করা টপিক (অসমাপ্ত করতে টপিকে চাপুন):",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                completedTopics.forEach { topic ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = verifiedBg.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, verifiedFg.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onReopenTopic(topic.id) }
                            .testTag("uncomplete_topic_${topic.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = verifiedFg,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = topic.titleBn,
                                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                color = verifiedFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = "অসমাপ্ত করুন",
                                tint = verifiedFg,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
