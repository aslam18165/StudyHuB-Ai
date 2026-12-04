package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyMaterialsScreen(
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenSyllabus: () -> Unit,
    onBack: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val chapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val topics by viewModel.allTopics.collectAsStateWithLifecycle()
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf("নোটসমূহ") }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val chapterMap = remember(chapters) { chapters.associateBy { it.id } }

    val notedChapters = remember(chapters) { chapters.filter { it.noteText.isNotBlank() } }
    val bookmarkedChapters = remember(chapters) { chapters.filter { it.isBookmarked } }
    val bookmarkedTopics = remember(topics) { topics.filter { it.isBookmarked } }

    Scaffold(
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    if (onBack != null) {
                        BackNavigationButton(onClick = onBack)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "স্টাডি সংগ্রহ (অফলাইন)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "নোট, বুকমার্ক ও বিষয়ভিত্তিক অগ্রগতি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onOpenSyllabus,
                        modifier = Modifier.testTag("materials_syllabus_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ListAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সিলেবাস")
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
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Local Completion Summary Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "স্থানীয় SQLite সারাংশ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            LabeledProgressBar(
                                progress = summaryStats.overallProgressFraction,
                                percent = summaryStats.overallPercent,
                                label = "অধ্যায় ${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)} • টপিক ${toBanglaDigits(summaryStats.completedTopics)}/${toBanglaDigits(summaryStats.totalTopics)}"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "সংরক্ষিত নোট: ${toBanglaDigits(summaryStats.savedNotesCount)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "বুকমার্ক: ${toBanglaDigits(summaryStats.bookmarkedCount)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    text = "যাচাইকৃত: ${toBanglaDigits(summaryStats.verifiedItemsCount)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // Section Tabs
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("নোটসমূহ", "বুকমার্ক", "অগ্রগতি").forEach { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                label = { Text(tab) },
                                modifier = Modifier.testTag("materials_tab_$tab")
                            )
                        }
                    }
                }

                when (selectedTab) {
                    "নোটসমূহ" -> {
                        if (notedChapters.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Description,
                                    title = "এখনো কোনো নোট সংরক্ষিত নেই",
                                    subtitle = "যেকোনো অধ্যায়ে গিয়ে অফলাইন নোট লিখলে এখানে সবসময় দেখতে পাবেন।"
                                )
                            }
                        } else {
                            items(notedChapters, key = { it.id }) { chapter ->
                                val sub = subjectMap[chapter.subjectId]
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onOpenChapter(chapter.id) },
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (sub != null) {
                                            Text(
                                                text = "${sub.nameBn} (${sub.paperLabel})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = "অধ্যায় ${toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = chapter.noteText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "বুকমার্ক" -> {
                        if (bookmarkedChapters.isEmpty() && bookmarkedTopics.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Bookmark,
                                    title = "কোনো বুকমার্ক নেই",
                                    subtitle = "গুরুত্বপূর্ণ অধ্যায় বা টপিক বুকমার্ক করলে দ্রুত রিভিশনের জন্য এখানে জমা থাকবে।"
                                )
                            }
                        } else {
                            if (bookmarkedChapters.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "বুকমার্ক করা অধ্যায় (${toBanglaDigits(bookmarkedChapters.size)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(bookmarkedChapters, key = { "bch_${it.id}" }) { chapter ->
                                    val sub = subjectMap[chapter.subjectId]
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable { onOpenChapter(chapter.id) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            if (sub != null) {
                                                Text(
                                                    text = "${sub.nameBn} (${sub.paperLabel})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = "অধ্যায় ${toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            if (bookmarkedTopics.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "বুকমার্ক করা টপিক (${toBanglaDigits(bookmarkedTopics.size)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                items(bookmarkedTopics, key = { "btop_${it.id}" }) { topic ->
                                    val ch = chapterMap[topic.chapterId]
                                    val sub = ch?.let { subjectMap[it.subjectId] }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable(enabled = ch != null) { ch?.let { onOpenChapter(it.id) } },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            if (ch != null && sub != null) {
                                                Text(
                                                    text = "${sub.nameBn} • অধ্যায় ${toBanglaDigits(ch.chapterNumber)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = topic.titleBn,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (topic.subtopicsText.isNotBlank()) {
                                                Text(
                                                    text = topic.subtopicsText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        items(subjectsWithStats, key = { "prog_${it.subject.id}" }) { stat ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenSubject(stat.subject.id) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stat.subject.nameBn,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        PaperBadge(label = stat.subject.paperLabel)
                                    }
                                    LabeledProgressBar(
                                        progress = stat.progressFraction,
                                        percent = stat.progressPercent,
                                        label = "অধ্যায় ${toBanglaDigits(stat.completedChapters)}/${toBanglaDigits(stat.totalChapters)} • নোট ${toBanglaDigits(stat.notesCount)}"
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}
