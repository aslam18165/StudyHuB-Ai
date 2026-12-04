package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChapterPriority
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectAnalyticsCard
import com.example.ui.viewmodel.StudyHubViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyMaterialsScreen(
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenRevisionQuiz: () -> Unit,
    onBack: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val chapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val topics by viewModel.allTopics.collectAsStateWithLifecycle()
    val flashcards by viewModel.allFlashcards.collectAsStateWithLifecycle()
    val practiceQuestions by viewModel.allPracticeQuestions.collectAsStateWithLifecycle()
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf("নোটসমূহ") }
    var showInfoDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val text = viewModel.exportNotesText()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(text.toByteArray(Charsets.UTF_8))
                    }
                }
            }.onSuccess {
                viewModel.notifyBackupSuccess("নোটসমূহ টেক্সট ফাইল হিসেবে সংরক্ষিত হয়েছে।")
            }
        }
    }
    val subjectMap = remember(subjects) { subjects.associateBy { it.id } }
    val chapterMap = remember(chapters) { chapters.associateBy { it.id } }

    val notedChapters = remember(chapters) { chapters.filter { it.noteText.isNotBlank() } }
    val bookmarkedChapters = remember(chapters) { chapters.filter { it.isBookmarked } }
    val bookmarkedTopics = remember(topics) { topics.filter { it.isBookmarked } }

    val boardFocusChapters = remember(chapters) {
        chapters.filter { it.priorityLevel == ChapterPriority.BOARD_FOCUS }
    }
    val boardFocusCompleted = remember(boardFocusChapters) {
        boardFocusChapters.count { it.isCompleted }
    }
    val flashcardsMastered = remember(flashcards) {
        flashcards.count { it.masteryLevel >= 2 }
    }
    val wrongMcqCount = remember(practiceQuestions) { practiceQuestions.count { it.needsRevision } }
    val bookmarkedQCount = remember(practiceQuestions) { practiceQuestions.count { it.isBookmarked } }
    val reviewFlashcardsCount = remember(flashcards) { flashcards.count { it.masteryLevel < 2 } }
    val revisionQueueCount = wrongMcqCount + bookmarkedQCount + reviewFlashcardsCount

    Scaffold(
        contentWindowInsets = contentWindowInsets,
        containerColor = MaterialTheme.colorScheme.background,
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
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("materials_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "গ্লোবাল সার্চ"
                        )
                    }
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
                    InfoIconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("materials_info_button")
                    )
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
                item(key = "materials_summary") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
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

                // Revision Quiz Mode Entry Card
                item(key = "materials_revision_quiz_entry") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenRevisionQuiz)
                            .testTag("materials_revision_quiz_button"),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Quiz,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "রিভিশন কুইজ মোড খুলুন",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "ভুল MCQ: ${toBanglaDigits(wrongMcqCount)} • বুকমার্ক: ${toBanglaDigits(bookmarkedQCount)} • কার্ড: ${toBanglaDigits(reviewFlashcardsCount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "রিভিশন কুইজ মোড",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                        item(key = "materials_export_actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { exportTxtLauncher.launch("studyhub_notes.txt") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("materials_export_txt_button")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("নোট সেভ (.txt)")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val text = viewModel.exportNotesText()
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "StudyHub নোটসমূহ")
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "নোট শেয়ার করুন"))
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("materials_share_notes_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("শেয়ার করুন")
                                }
                            }
                        }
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
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
                        item(key = "materials_analytics_chart") {
                            SubjectAnalyticsCard(
                                subjectsWithStats = subjectsWithStats,
                                boardFocusCompleted = boardFocusCompleted,
                                boardFocusTotal = boardFocusChapters.size,
                                flashcardsMastered = flashcardsMastered,
                                flashcardsTotal = flashcards.size,
                                revisionQueueCount = revisionQueueCount
                            )
                        }
                        items(subjectsWithStats, key = { "prog_${it.subject.id}" }) { stat ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onOpenSubject(stat.subject.id) },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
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

                item {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(96.dp)
                    )
                }
            }
        }
    }

    if (showInfoDialog) {
        StudyInfoDialog(
            title = "স্টাডি সংগ্রহ ও অগ্রগতি (তথ্য)",
            items = listOf(
                "অধ্যায় ও টপিক অগ্রগতি" to "অধ্যায় ${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)} • টপিক ${toBanglaDigits(summaryStats.completedTopics)}/${toBanglaDigits(summaryStats.totalTopics)} (${toBanglaDigits(summaryStats.overallPercent)}%)।",
                "নোট ও বুকমার্ক" to "সংরক্ষিত নোট ${toBanglaDigits(summaryStats.savedNotesCount)}টি • বুকমার্ক ${toBanglaDigits(summaryStats.bookmarkedCount)}টি।",
                "যাচাইকৃত টপিক" to "${toBanglaDigits(summaryStats.verifiedItemsCount)}টি টপিক NCTB সিলেবাস অনুযায়ী যাচাইকৃত।"
            ),
            footerNote = "আপনার লেখা নোট, বুকমার্ক ও অগ্রগতি সম্পূর্ণ অফলাইনে ডিভাইসের SQLite ডাটাবেসে সংরক্ষিত থাকে।",
            onDismiss = { showInfoDialog = false }
        )
    }
}
