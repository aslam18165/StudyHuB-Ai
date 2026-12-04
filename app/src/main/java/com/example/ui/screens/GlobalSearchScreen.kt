package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.viewmodel.StudyHubViewModel

private enum class SearchCategory(val labelBn: String) {
    ALL("সবগুলো"),
    CHAPTERS("অধ্যায় ও নোট"),
    TOPICS("টপিক"),
    FLASHCARDS("ফ্ল্যাশকার্ড"),
    QUESTIONS("প্রশ্ন")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenPractice: (Long) -> Unit
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val chapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val topics by viewModel.allTopics.collectAsStateWithLifecycle()
    val flashcards by viewModel.allFlashcards.collectAsStateWithLifecycle()
    val questions by viewModel.allPracticeQuestions.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SearchCategory.ALL) }

    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val chapterMap = remember(chapters) { chapters.associateBy { it.id } }
    val trimmedQuery = query.trim()

    val matchedSubjects = remember(subjects, trimmedQuery, selectedCategory) {
        if (trimmedQuery.isEmpty() || selectedCategory != SearchCategory.ALL) emptyList()
        else subjects.filter {
            it.nameBn.contains(trimmedQuery, ignoreCase = true) ||
                it.paperLabel.contains(trimmedQuery, ignoreCase = true) ||
                it.codeLabel.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val matchedChapters = remember(chapters, trimmedQuery, selectedCategory) {
        if (trimmedQuery.isEmpty() || (selectedCategory != SearchCategory.ALL && selectedCategory != SearchCategory.CHAPTERS)) {
            emptyList()
        } else {
            chapters.filter {
                it.titleBn.contains(trimmedQuery, ignoreCase = true) ||
                    it.summaryBn.contains(trimmedQuery, ignoreCase = true) ||
                    it.noteText.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val matchedTopics = remember(topics, trimmedQuery, selectedCategory) {
        if (trimmedQuery.isEmpty() || (selectedCategory != SearchCategory.ALL && selectedCategory != SearchCategory.TOPICS)) {
            emptyList()
        } else {
            topics.filter {
                it.titleBn.contains(trimmedQuery, ignoreCase = true) ||
                    it.subtopicsText.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val matchedFlashcards = remember(flashcards, trimmedQuery, selectedCategory) {
        if (trimmedQuery.isEmpty() || (selectedCategory != SearchCategory.ALL && selectedCategory != SearchCategory.FLASHCARDS)) {
            emptyList()
        } else {
            flashcards.filter {
                it.frontText.contains(trimmedQuery, ignoreCase = true) ||
                    it.backText.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val matchedQuestions = remember(questions, trimmedQuery, selectedCategory) {
        if (trimmedQuery.isEmpty() || (selectedCategory != SearchCategory.ALL && selectedCategory != SearchCategory.QUESTIONS)) {
            emptyList()
        } else {
            questions.filter {
                it.promptText.contains(trimmedQuery, ignoreCase = true) ||
                    it.explanationText.contains(trimmedQuery, ignoreCase = true) ||
                    it.optionA.contains(trimmedQuery, ignoreCase = true) ||
                    it.optionB.contains(trimmedQuery, ignoreCase = true) ||
                    it.optionC.contains(trimmedQuery, ignoreCase = true) ||
                    it.optionD.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val totalHits = matchedSubjects.size + matchedChapters.size + matchedTopics.size +
        matchedFlashcards.size + matchedQuestions.size

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = "গ্লোবাল সার্চ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "বিষয়, অধ্যায়, নোট, টপিক, ফ্ল্যাশকার্ড ও প্রশ্ন খুঁজুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "global_search_input_block") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("global_search_input"),
                            placeholder = { Text("যেকোনো শব্দ লিখুন (যেমন: জাবেদা, রেওয়ামিল, NPV)...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "খুঁজুন") },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "মুছুন")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SearchCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = selectedCategory == category,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category.labelBn) },
                                    modifier = Modifier.testTag("global_search_filter_${category.name}")
                                )
                            }
                        }
                    }
                }

                if (trimmedQuery.isEmpty()) {
                    item(key = "global_search_idle") {
                        EmptyStateCard(
                            icon = Icons.Filled.Search,
                            title = "সব পড়াশোনা এক জায়গায় খুঁজুন",
                            subtitle = "অধ্যায়ের নাম, লেখা নোট, সিলেবাস টপিক, ফ্ল্যাশকার্ড বা CQ/MCQ প্রশ্ন থেকে যেকোনো শব্দ লিখে খুঁজুন।"
                        )
                    }
                } else if (totalHits == 0) {
                    item(key = "global_search_empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.Search,
                            title = "কোনো ফলাফল পাওয়া যায়নি",
                            subtitle = "\"$trimmedQuery\" এর সাথে মিলে এমন কোনো অধ্যায়, নোট, টপিক বা প্রশ্ন নেই।"
                        )
                    }
                } else {
                    item(key = "global_search_count") {
                        Text(
                            text = "মোট ${toBanglaDigits(totalHits)}টি ফলাফল পাওয়া গেছে",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (matchedSubjects.isNotEmpty()) {
                        item(key = "search_subjects_header") {
                            SectionHeaderRow(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = "বিষয়",
                                badgeText = "${toBanglaDigits(matchedSubjects.size)}টি"
                            )
                        }
                        items(matchedSubjects, key = { "gs_sub_${it.id}" }) { sub ->
                            SearchResultCard(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                eyebrow = "${sub.paperLabel} • ${sub.category}",
                                title = sub.nameBn,
                                snippet = "বিষয়ের সব অধ্যায় ও অগ্রগতি দেখুন",
                                onClick = { onOpenSubject(sub.id) }
                            )
                        }
                    }

                    if (matchedChapters.isNotEmpty()) {
                        item(key = "search_chapters_header") {
                            SectionHeaderRow(
                                icon = Icons.Filled.Description,
                                title = "অধ্যায় ও নোট",
                                badgeText = "${toBanglaDigits(matchedChapters.size)}টি"
                            )
                        }
                        items(matchedChapters, key = { "gs_ch_${it.id}" }) { ch ->
                            val sub = subjectMap[ch.subjectId]
                            val snippetText = when {
                                ch.noteText.contains(trimmedQuery, ignoreCase = true) -> "নোট: ${ch.noteText.trim()}"
                                ch.summaryBn.isNotBlank() -> ch.summaryBn
                                else -> "অধ্যায়ের বিস্তারিত ও নোট খুলুন"
                            }
                            SearchResultCard(
                                icon = Icons.Filled.Description,
                                eyebrow = if (sub != null) "${sub.nameBn} (${sub.paperLabel})" else "অধ্যায়",
                                title = "অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                                snippet = snippetText,
                                priorityLevel = ch.priorityLevel,
                                onClick = { onOpenChapter(ch.id) }
                            )
                        }
                    }

                    if (matchedTopics.isNotEmpty()) {
                        item(key = "search_topics_header") {
                            SectionHeaderRow(
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                title = "টপিক ও উপ-টপিক",
                                badgeText = "${toBanglaDigits(matchedTopics.size)}টি"
                            )
                        }
                        items(matchedTopics, key = { "gs_top_${it.id}" }) { top ->
                            val ch = chapterMap[top.chapterId]
                            val sub = ch?.let { subjectMap[it.subjectId] }
                            SearchResultCard(
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                eyebrow = if (ch != null && sub != null) {
                                    "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else "টপিক",
                                title = top.titleBn,
                                snippet = top.subtopicsText.ifBlank { "অধ্যায় খুলে টপিকটি দেখুন" },
                                onClick = { ch?.let { onOpenChapter(it.id) } }
                            )
                        }
                    }

                    if (matchedFlashcards.isNotEmpty()) {
                        item(key = "search_cards_header") {
                            SectionHeaderRow(
                                icon = Icons.Filled.Style,
                                title = "ফ্ল্যাশকার্ড",
                                badgeText = "${toBanglaDigits(matchedFlashcards.size)}টি"
                            )
                        }
                        items(matchedFlashcards, key = { "gs_fc_${it.id}" }) { fc ->
                            val ch = chapterMap[fc.chapterId]
                            val sub = ch?.let { subjectMap[it.subjectId] }
                            SearchResultCard(
                                icon = Icons.Filled.Style,
                                eyebrow = if (ch != null && sub != null) {
                                    "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else "ফ্ল্যাশকার্ড",
                                title = fc.frontText,
                                snippet = "উত্তর: ${fc.backText}",
                                onClick = { ch?.let { onOpenPractice(it.id) } }
                            )
                        }
                    }

                    if (matchedQuestions.isNotEmpty()) {
                        item(key = "search_questions_header") {
                            SectionHeaderRow(
                                icon = Icons.Filled.Quiz,
                                title = "CQ ও MCQ প্রশ্ন",
                                badgeText = "${toBanglaDigits(matchedQuestions.size)}টি"
                            )
                        }
                        items(matchedQuestions, key = { "gs_pq_${it.id}" }) { pq ->
                            val ch = chapterMap[pq.chapterId]
                            val sub = ch?.let { subjectMap[it.subjectId] }
                            SearchResultCard(
                                icon = Icons.Filled.Quiz,
                                eyebrow = if (ch != null && sub != null) {
                                    "${pq.questionType} • ${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}"
                                } else pq.questionType,
                                title = pq.promptText,
                                snippet = pq.explanationText.ifBlank { "প্র্যাকটিস স্ক্রিনে অনুশীলন করুন" },
                                onClick = { ch?.let { onOpenPractice(it.id) } }
                            )
                        }
                    }
                }

                item(key = "global_search_spacer") { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    snippet: String,
    priorityLevel: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (priorityLevel != null) {
                        ChapterPriorityBadge(priorityLevel = priorityLevel)
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "খুলুন",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
