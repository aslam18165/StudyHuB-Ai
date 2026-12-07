package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.ChapterPriority
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectAnalyticsCard
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge

private enum class MaterialTab(val labelBn: String) {
    NOTES("নোটসমূহ"),
    BOOKMARKS("বুকমার্ক"),
    ANALYTICS("অগ্রগতি"),
}

@Composable
fun StudyMaterialsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenRevisionQuiz: () -> Unit,
    bottomContentPadding: Dp = 96.dp,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(MaterialTab.NOTES) }
    var searchQuery by remember { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }

    val subjectsById = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val chaptersById = remember(uiState.chapters) { uiState.chapters.associateBy { it.id } }

    val exportNotesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val content = viewModel.exportNotesText()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
            }
        }.onSuccess {
            viewModel.notifyBackupSuccess("সকল নোট ও ফ্ল্যাশকার্ড .txt ফাইলে এক্সপোর্ট হয়েছে।")
        }.onFailure { err ->
            viewModel.notifyBackupError(err.message ?: "নোট এক্সপোর্ট করা যায়নি।")
        }
    }

    val notedChapters = remember(uiState.chapters, searchQuery, subjectsById) {
        val q = searchQuery.trim().lowercase()
        uiState.chapters.filter { ch ->
            if (ch.noteText.isBlank()) return@filter false
            if (q.isEmpty()) return@filter true
            val subName = subjectsById[ch.subjectId]?.nameBn.orEmpty()
            ch.titleBn.lowercase().contains(q) ||
                ch.noteText.lowercase().contains(q) ||
                subName.lowercase().contains(q)
        }
    }

    val bookmarkedChapters = remember(uiState.chapters) {
        uiState.chapters.filter { it.isBookmarked }
    }
    val bookmarkedTopics = remember(uiState.topics) {
        uiState.topics.filter { it.isBookmarked }
    }

    val boardFocusChapters = remember(uiState.chapters) {
        uiState.chapters.filter { it.priorityLevel == ChapterPriority.BOARD_FOCUS }
    }
    val textMerge = LocalStudyTextMerge.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("study_materials_screen"),
    ) {
        item(key = "materials_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "স্টাডি সংগ্রহ ও বিশ্লেষণ",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "নোট, বুকমার্ক এবং বিষয়ভিত্তিক প্রস্তুতি চিত্র",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                InfoIconButton(onClick = { showInfoDialog = true })
            }
        }

        item(key = "materials_quiz_banner", contentType = "quiz_banner") {
            Card(
                onClick = onOpenRevisionQuiz,
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(textMerge.cardPadding),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ফ্ল্যাশকার্ড ও রিভিশন কুইজ চালু করুন",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "প্রশ্ন ${GuidanceEngine.toBanglaDigits(uiState.practiceQuestions.size)}টি • ফ্ল্যাশকার্ড ${GuidanceEngine.toBanglaDigits(uiState.flashcards.size)}টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.size(32.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "materials_export_actions", contentType = "action_row") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { exportNotesLauncher.launch("studyhub_notes.txt") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_notes_txt_button"),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নোট .txt")
                }
                Button(
                    onClick = {
                        val text = viewModel.exportNotesText()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "StudyHub HSC Notes")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "নোট শেয়ার করুন"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_notes_button"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শেয়ার করুন")
                }
            }
        }

        item(key = "materials_tabs", contentType = "tab_bar") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MaterialTab.entries.forEach { tab ->
                    SelectableChoiceChip(
                        label = tab.labelBn,
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("material_tab_${tab.name}"),
                    )
                }
            }
        }

        when (activeTab) {
            MaterialTab.NOTES -> {
                item(key = "materials_notes_search", contentType = "search_bar") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("সংরক্ষিত নোটের ভেতর খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (notedChapters.isEmpty()) {
                    item(key = "materials_notes_empty", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.Filled.EditNote,
                            title = "কোনো নোট সংরক্ষিত নেই",
                            subtitle = "অধ্যায়ের ভেতর গিয়ে আপনার নোট বা AI খসড়া সংরক্ষণ করলে এখানে দেখতে পাবেন।",
                        )
                    }
                } else {
                    items(notedChapters, key = { it.id }, contentType = { "note_card" }) { chapter ->
                        val sub = subjectsById[chapter.subjectId]
                        Card(
                            onClick = { onOpenChapter(chapter.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = studyCardColors(),
                            border = studyCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .studyCardGlow(16.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(if (textMerge.enabled) 4.dp else 6.dp),
                                modifier = Modifier.padding(textMerge.cardPadding),
                            ) {
                                Text(
                                    text = "${sub?.nameBn ?: ""} (${sub?.paperLabel ?: ""})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(chapter.chapterNumber)}: ${chapter.titleBn}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = chapter.noteText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = textMerge.bodyTextAlign,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            MaterialTab.BOOKMARKS -> {
                if (bookmarkedChapters.isEmpty() && bookmarkedTopics.isEmpty()) {
                    item(key = "materials_bookmarks_empty", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.Filled.Bookmark,
                            title = "কোনো বুকমার্ক নেই",
                            subtitle = "অধ্যায় বা টপিক বুকমার্ক করে রাখলে দ্রুত পড়ার জন্য এখানে পাওয়া যাবে।",
                        )
                    }
                } else {
                    items(bookmarkedChapters, key = { "ch_${it.id}" }, contentType = { "bookmark_chapter" }) { ch ->
                        val sub = subjectsById[ch.subjectId]
                        Card(
                            onClick = { onOpenChapter(ch.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = studyCardColors(),
                            border = studyCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .studyCardGlow(16.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(textMerge.cardPadding),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${sub?.nameBn ?: ""} • অধ্যায়",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    ChapterPriorityBadge(priorityLevel = ch.priorityLevel)
                                }
                                Text(
                                    text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    items(bookmarkedTopics, key = { "top_${it.id}" }, contentType = { "bookmark_topic" }) { topic ->
                        val ch = chaptersById[topic.chapterId]
                        val sub = ch?.let { subjectsById[it.subjectId] }
                        Card(
                            onClick = { ch?.let { onOpenChapter(it.id) } },
                            shape = RoundedCornerShape(16.dp),
                            colors = studyCardColors(),
                            border = studyCardBorder(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .studyCardGlow(16.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(textMerge.cardPadding),
                            ) {
                                Text(
                                    text = "${sub?.nameBn ?: ""} • টপিক",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = topic.titleBn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
            MaterialTab.ANALYTICS -> {
                item(key = "materials_analytics_card", contentType = "analytics_card") {
                    val boardFocusCompleted = remember(boardFocusChapters) { boardFocusChapters.count { it.isCompleted } }
                    val flashcardsMastered = remember(uiState.flashcards) { uiState.flashcards.count { it.masteryLevel == 2 } }
                    val revisionQueueCount = remember(uiState.practiceQuestions) { uiState.practiceQuestions.count { it.needsRevision } }
                    SubjectAnalyticsCard(
                        subjectsWithStats = uiState.subjectsWithStats,
                        boardFocusCompleted = boardFocusCompleted,
                        boardFocusTotal = boardFocusChapters.size,
                        flashcardsMastered = flashcardsMastered,
                        flashcardsTotal = uiState.flashcards.size,
                        revisionQueueCount = revisionQueueCount,
                    )
                }
                items(uiState.subjectsWithStats, key = { "stat_${it.subject.id}" }, contentType = { "analytics_row" }) { stat ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = studyCardContainerColor(),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = studyCardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(if (textMerge.enabled) 6.dp else 8.dp),
                            modifier = Modifier.padding(textMerge.cardPadding),
                        ) {
                            Text(
                                text = "${stat.subject.nameBn} (${stat.subject.paperLabel})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LabeledProgressBar(
                                progress = stat.progressFraction,
                                percent = stat.progressPercent,
                                label = "অধ্যায় ${GuidanceEngine.toBanglaDigits(stat.completedChapters)}/${GuidanceEngine.toBanglaDigits(stat.totalChapters)} • নোট ${GuidanceEngine.toBanglaDigits(stat.notesCount)}টি",
                            )
                        }
                    }
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        title = "স্টাডি সংগ্রহ ও বিশ্লেষণ",
        items = listOf(
            "নোট এক্সপোর্ট" to "সকল অধ্যায়ের লেখা নোট ও ফ্ল্যাশকার্ড একসাথে .txt ফাইলে সেভ বা শেয়ার করা যায়।",
            "অগ্রগতি চার্ট" to "প্রতিটি বিষয়ে আপনার প্রস্তুতি শতকরা কতদূর এগিয়েছে তা বিশ্লেষণ ট্যাবে দেখা যায়।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}
