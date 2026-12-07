package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.ui.StudyHubUiState
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardGlow

private enum class SearchCategory(val labelBn: String) {
    ALL("সবগুলো"),
    CHAPTERS("অধ্যায়"),
    TOPICS("টপিক"),
    FLASHCARDS("ফ্ল্যাশকার্ড"),
    QUESTIONS("প্রশ্ন"),
}

private data class SearchResultRow(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val chapterId: Long,
    val openPractice: Boolean,
)

@Composable
fun GlobalSearchScreen(
    uiState: StudyHubUiState,
    onBack: () -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenPractice: (Long) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SearchCategory.ALL) }

    val subjectsById = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val chaptersById = remember(uiState.chapters) { uiState.chapters.associateBy { it.id } }

    val results = remember(query, category, uiState.chapters, uiState.topics, uiState.flashcards, uiState.practiceQuestions) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@remember emptyList()
        buildList {
            if (category == SearchCategory.ALL || category == SearchCategory.CHAPTERS) {
                uiState.chapters.forEach { ch ->
                    if (ch.titleBn.lowercase().contains(q) || ch.summaryBn.lowercase().contains(q) || ch.noteText.lowercase().contains(q)) {
                        val sub = subjectsById[ch.subjectId]
                        add(
                            SearchResultRow(
                                key = "ch_${ch.id}",
                                badge = "অধ্যায়",
                                title = "অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                                subtitle = "${sub?.nameBn.orEmpty()} (${sub?.paperLabel.orEmpty()})",
                                chapterId = ch.id,
                                openPractice = false,
                            )
                        )
                    }
                }
            }
            if (category == SearchCategory.ALL || category == SearchCategory.TOPICS) {
                uiState.topics.forEach { topic ->
                    if (topic.titleBn.lowercase().contains(q) || topic.subtopicsText.lowercase().contains(q)) {
                        val ch = chaptersById[topic.chapterId]
                        val sub = ch?.let { subjectsById[it.subjectId] }
                        add(
                            SearchResultRow(
                                key = "top_${topic.id}",
                                badge = "টপিক",
                                title = topic.titleBn,
                                subtitle = "${sub?.nameBn.orEmpty()} • অধ্যায় ${GuidanceEngine.toBanglaDigits(ch?.chapterNumber ?: 1)}",
                                chapterId = topic.chapterId,
                                openPractice = false,
                            )
                        )
                    }
                }
            }
            if (category == SearchCategory.ALL || category == SearchCategory.FLASHCARDS) {
                uiState.flashcards.forEach { card ->
                    if (card.frontText.lowercase().contains(q) || card.backText.lowercase().contains(q)) {
                        val ch = chaptersById[card.chapterId]
                        add(
                            SearchResultRow(
                                key = "fc_${card.id}",
                                badge = "ফ্ল্যাশকার্ড",
                                title = card.frontText,
                                subtitle = "${ch?.titleBn.orEmpty()} • ${card.backText}",
                                chapterId = card.chapterId,
                                openPractice = true,
                            )
                        )
                    }
                }
            }
            if (category == SearchCategory.ALL || category == SearchCategory.QUESTIONS) {
                uiState.practiceQuestions.forEach { pq ->
                    if (pq.promptText.lowercase().contains(q) || pq.explanationText.lowercase().contains(q)) {
                        val ch = chaptersById[pq.chapterId]
                        add(
                            SearchResultRow(
                                key = "pq_${pq.id}",
                                badge = pq.questionType.name,
                                title = pq.promptText,
                                subtitle = ch?.titleBn.orEmpty(),
                                chapterId = pq.chapterId,
                                openPractice = true,
                            )
                        )
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("global_search_screen"),
    ) {
        item(key = "global_search_header", contentType = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                BackNavigationButton(onClick = onBack)
                Text(
                    text = "সব বিষয় ও নোটে খুঁজুন",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }

        item(key = "global_search_input", contentType = "search_bar") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("অধ্যায়, টপিক, নোট, ফ্ল্যাশকার্ড বা প্রশ্ন লিখুন...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_search_input"),
            )
        }

        item(key = "global_search_categories", contentType = "filter_bar") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = SearchCategory.entries,
                    key = { it.name },
                    contentType = { "search_cat_chip" },
                ) { cat ->
                    SelectableChoiceChip(
                        label = cat.labelBn,
                        selected = category == cat,
                        onClick = { category = cat },
                    )
                }
            }
        }

        if (query.isBlank()) {
            item(key = "global_search_prompt_empty", contentType = "empty_card") {
                EmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = "খুঁজতে টাইপ করা শুরু করুন",
                    subtitle = "সব বিষয়, অধ্যায়, নোট, টপিক, ফ্ল্যাশকার্ড ও প্রশ্ন থেকে তাৎক্ষণিক ফলাফল দেখুন।",
                )
            }
        } else if (results.isEmpty()) {
            item(key = "global_search_no_results", contentType = "empty_card") {
                EmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = "কোনো মিল পাওয়া যায়নি",
                    subtitle = "অন্য কোনো শব্দ বা বিভাগ দিয়ে চেষ্টা করুন।",
                )
            }
        } else {
            items(results, key = { it.key }, contentType = { "search_result" }) { row ->
                Card(
                    onClick = {
                        if (row.openPractice) onOpenPractice(row.chapterId) else onOpenChapter(row.chapterId)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = studyCardColors(),
                    border = studyCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = row.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (row.subtitle.isNotBlank()) {
                            Text(
                                text = row.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
