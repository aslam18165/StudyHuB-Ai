package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyTargetTopicItem
import com.example.ui.StudyHubUiState
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassBottomSheet
import com.example.ui.theme.LocalStudySemanticColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompletedStudiesSheet(
    uiState: StudyHubUiState,
    onDismiss: () -> Unit,
    onOpenChapter: (Long) -> Unit,
    onRestoreRecommendationToToday: (DailyRecommendationItem) -> Unit,
    onToggleDailyTopicIncomplete: (chapterId: Long, topicIndex: Int, topic: DailyTargetTopicItem) -> Unit,
    onReopenCompletedChapter: (chapterId: Long, addToTodayPlan: Boolean) -> Unit,
    onReopenCompletedTopic: (topicId: Long, addToTodayPlan: Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalStudySemanticColors.current
    var selectedFilter by remember { mutableIntStateOf(0) }

    val subjectsById = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val topicsByChapter = remember(uiState.topics) { uiState.topics.groupBy { it.chapterId } }

    val todayCompletedRecs = remember(uiState.dailyStudyGuidance.recommendations) {
        uiState.dailyStudyGuidance.recommendations.filter { rec ->
            rec.isTodayTargetCompleted || rec.targetTopics.any { it.isCompleted }
        }
    }
    val todayCompletedChapterIds = remember(todayCompletedRecs) {
        todayCompletedRecs.map { it.chapterId }.toSet()
    }
    val allCompletedChapters = remember(uiState.chapters) {
        uiState.chapters.filter { it.isCompleted }
    }
    val extraCompletedChapters = remember(allCompletedChapters, todayCompletedChapterIds) {
        allCompletedChapters.filter { it.id !in todayCompletedChapterIds }
    }
    val partialChaptersWithCompletedTopics = remember(uiState.chapters, topicsByChapter, todayCompletedChapterIds) {
        uiState.chapters.filter { ch ->
            !ch.isCompleted &&
                ch.id !in todayCompletedChapterIds &&
                topicsByChapter[ch.id].orEmpty().any { it.isCompleted }
        }
    }
    val totalSectionCount = todayCompletedRecs.size + extraCompletedChapters.size + partialChaptersWithCompletedTopics.size

    StudyGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("completed_studies_sheet"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "শেষ করা পড়া ও পুনরায় প্রস্তাবনা",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "সম্পন্ন অধ্যায় বা টপিক চাইলে আবার অসমাপ্ত কিংবা আজকের পড়ায় ফেরাতে পারবেন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectableChoiceChip(
                    label = "সব (${GuidanceEngine.toBanglaDigits(totalSectionCount)})",
                    selected = selectedFilter == 0,
                    onClick = { selectedFilter = 0 },
                    modifier = Modifier.testTag("completed_filter_all"),
                )
                SelectableChoiceChip(
                    label = "আজকের সম্পন্ন (${GuidanceEngine.toBanglaDigits(todayCompletedRecs.size)})",
                    selected = selectedFilter == 1,
                    onClick = { selectedFilter = 1 },
                    modifier = Modifier.testTag("completed_filter_today"),
                )
                SelectableChoiceChip(
                    label = "সম্পন্ন অধ্যায় (${GuidanceEngine.toBanglaDigits(allCompletedChapters.size)})",
                    selected = selectedFilter == 2,
                    onClick = { selectedFilter = 2 },
                    modifier = Modifier.testTag("completed_filter_chapters"),
                )
            }

            val displayedTodayRecs = if (selectedFilter == 0 || selectedFilter == 1) todayCompletedRecs else emptyList()
            val displayedChapters = when (selectedFilter) {
                0 -> extraCompletedChapters
                2 -> allCompletedChapters
                else -> emptyList()
            }
            val displayedPartialChapters = if (selectedFilter == 0) partialChaptersWithCompletedTopics else emptyList()

            if (displayedTodayRecs.isEmpty() && displayedChapters.isEmpty() && displayedPartialChapters.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.TaskAlt,
                    title = "এখনো কোনো শেষ করা পড়া নেই",
                    subtitle = "আজকের প্রস্তাবিত পড়া বা অধ্যায় সম্পন্ন করলে এখানে তালিকা দেখাবে এবং চাইলে আবার অসমাপ্ত বা আজকের পড়ায় ফেরাতে পারবেন।",
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                ) {
                    if (displayedTodayRecs.isNotEmpty()) {
                        item(key = "header_today_completed", contentType = "section_header") {
                            Text(
                                text = "আজকের টার্গেট থেকে সম্পন্ন (${GuidanceEngine.toBanglaDigits(displayedTodayRecs.size)}টি)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(
                            items = displayedTodayRecs,
                            key = { "today_done_${it.chapterId}" },
                            contentType = { "completed_today_card" },
                        ) { rec ->
                            CompletedTodayRecCard(
                                rec = rec,
                                verifiedBg = semantic.verifiedBg,
                                verifiedFg = semantic.verifiedFg,
                                onOpenChapter = {
                                    onDismiss()
                                    onOpenChapter(rec.chapterId)
                                },
                                onRestoreToday = { onRestoreRecommendationToToday(rec) },
                                onUndoTopic = { idx, topic ->
                                    onToggleDailyTopicIncomplete(rec.chapterId, idx, topic)
                                },
                            )
                        }
                    }

                    if (displayedChapters.isNotEmpty()) {
                        item(key = "header_completed_chapters", contentType = "section_header") {
                            Text(
                                text = if (selectedFilter == 2) {
                                    "সব সম্পন্ন অধ্যায় (${GuidanceEngine.toBanglaDigits(displayedChapters.size)}টি)"
                                } else {
                                    "আগে সম্পন্ন হওয়া অধ্যায় (${GuidanceEngine.toBanglaDigits(displayedChapters.size)}টি)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = if (displayedTodayRecs.isNotEmpty()) 4.dp else 0.dp),
                            )
                        }
                        items(
                            items = displayedChapters,
                            key = { "done_ch_${it.id}" },
                            contentType = { "completed_chapter_card" },
                        ) { chapter ->
                            CompletedChapterRestoreCard(
                                chapter = chapter,
                                subject = subjectsById[chapter.subjectId],
                                topicCount = topicsByChapter[chapter.id].orEmpty().size,
                                verifiedBg = semantic.verifiedBg,
                                verifiedFg = semantic.verifiedFg,
                                onOpenChapter = {
                                    onDismiss()
                                    onOpenChapter(chapter.id)
                                },
                                onMarkIncomplete = { onReopenCompletedChapter(chapter.id, false) },
                                onAddBackToToday = { onReopenCompletedChapter(chapter.id, true) },
                            )
                        }
                    }

                    if (displayedPartialChapters.isNotEmpty()) {
                        item(key = "header_partial_topics", contentType = "section_header") {
                            Text(
                                text = "অধ্যায়ের শেষ করা টপিকসমূহ (${GuidanceEngine.toBanglaDigits(displayedPartialChapters.size)}টি অধ্যায়)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        items(
                            items = displayedPartialChapters,
                            key = { "partial_ch_${it.id}" },
                            contentType = { "completed_partial_card" },
                        ) { chapter ->
                            val doneTopics = remember(topicsByChapter, chapter.id) {
                                topicsByChapter[chapter.id].orEmpty().filter { it.isCompleted }
                            }
                            CompletedPartialTopicsCard(
                                chapter = chapter,
                                subject = subjectsById[chapter.subjectId],
                                completedTopics = doneTopics,
                                verifiedBg = semantic.verifiedBg,
                                verifiedFg = semantic.verifiedFg,
                                onOpenChapter = {
                                    onDismiss()
                                    onOpenChapter(chapter.id)
                                },
                                onReopenTopic = { topicId ->
                                    onReopenCompletedTopic(topicId, false)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
