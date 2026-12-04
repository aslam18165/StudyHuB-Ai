package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyRecommendationItem
import com.example.data.local.FocusProblemItem
import com.example.data.local.FocusProblemType
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ModeStatusPill
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectProgressRingCard
import com.example.ui.components.ThemeCycleButton
import com.example.ui.components.WeeklyStreakStripCard
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenRevisionQuiz: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val streakSummary by viewModel.studyStreakSummary.collectAsStateWithLifecycle()
    val dailyGuidance by viewModel.dailyStudyGuidance.collectAsStateWithLifecycle()
    val focusProblems by viewModel.focusProblems.collectAsStateWithLifecycle()
    val targetDays by viewModel.targetDays.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dailyAiInsightState by viewModel.dailyAiInsightState.collectAsStateWithLifecycle()
    val allPracticeQuestions by viewModel.allPracticeQuestions.collectAsStateWithLifecycle()
    val allFlashcards by viewModel.allFlashcards.collectAsStateWithLifecycle()

    var showGoalDialog by remember { mutableStateOf(false) }
    var showHomeInfo by remember { mutableStateOf(false) }

    val remainingChapters = (summaryStats.totalChapters - summaryStats.completedChapters).coerceAtLeast(0)
    val isAiAvailable = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode
    val wrongMcqCount = remember(allPracticeQuestions) { allPracticeQuestions.count { it.needsRevision } }
    val bookmarkedQCount = remember(allPracticeQuestions) { allPracticeQuestions.count { it.isBookmarked } }
    val reviewFlashcardsCount = remember(allFlashcards) { allFlashcards.count { it.masteryLevel < 2 } }
    val totalRevisionItems = wrongMcqCount + bookmarkedQCount + reviewFlashcardsCount

    Scaffold(
        contentWindowInsets = contentWindowInsets,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "StudyHub",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenApiKeySettings)
                            .testTag("home_mode_pill_button")
                    ) {
                        ModeStatusPill(
                            isAiReady = isAiAvailable,
                            preferOffline = apiKeyStatus.preferOfflineMode,
                            providerLabel = apiKeyStatus.activeProviderLabel
                        )
                    }
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "গ্লোবাল সার্চ"
                        )
                    }
                    InfoIconButton(
                        onClick = { showHomeInfo = true },
                        modifier = Modifier.testTag("home_info_button")
                    )
                    ThemeCycleButton(
                        themeMode = themeMode,
                        onCycle = { viewModel.cycleThemeMode() }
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Unified Progress + Today's Goal Card
                item(key = "home_today_summary") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "আজ কী কী করতে হবে",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showGoalDialog = true }
                                        .testTag("home_target_days_chip"),
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (targetDays != null) {
                                                "লক্ষ্য: ${toBanglaDigits(targetDays!!)} দিন"
                                            } else {
                                                dailyGuidance.intensity.labelBn
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = dailyGuidance.headlineBn,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )

                            if (dailyGuidance.summaryBn.isNotBlank()) {
                                Text(
                                    text = dailyGuidance.summaryBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            LabeledProgressBar(
                                progress = summaryStats.overallProgressFraction,
                                percent = summaryStats.overallPercent,
                                label = "সামগ্রিক: ${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)} অধ্যায় সম্পন্ন"
                            )
                        }
                    }
                }

                // Weekly Streak Card
                item(key = "home_weekly_streak") {
                    WeeklyStreakStripCard(streak = streakSummary)
                }

                // Smart Revision Quiz Shortcut Card
                item(key = "home_revision_quiz_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onOpenRevisionQuiz)
                            .testTag("home_revision_quiz_card"),
                        shape = MaterialTheme.shapes.medium,
                        color = if (wrongMcqCount > 0) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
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
                                        text = "রিভিশন কুইজ মোড",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (totalRevisionItems > 0) {
                                            "ভুল MCQ: ${toBanglaDigits(wrongMcqCount)} • বুকমার্ক: ${toBanglaDigits(bookmarkedQCount)} • কার্ড: ${toBanglaDigits(reviewFlashcardsCount)}"
                                        } else {
                                            "ভুল হওয়া MCQ, বুকমার্ক ও কার্ড একসাথে অনুশীলন করুন"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "রিভিশন কুইজ খুলুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Subject-wise Progress Rings Carousel
                if (subjectsWithStats.isNotEmpty()) {
                    item(key = "home_subject_rings_header") {
                        SectionHeaderRow(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "বিষয়ভিত্তিক প্রগতি",
                            badgeText = "${toBanglaDigits(subjectsWithStats.size)}টি বিষয়"
                        )
                    }
                    item(key = "home_subject_rings_row") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(subjectsWithStats, key = { "ring_${it.subject.id}" }) { stat ->
                                SubjectProgressRingCard(
                                    item = stat,
                                    onClick = { onOpenSubject(stat.subject.id) }
                                )
                            }
                        }
                    }
                }

                // Today's Actionable Chapter Cards
                items(dailyGuidance.recommendations, key = { "today_${it.chapterId}" }) { rec ->
                    TodayTaskRow(
                        rec = rec,
                        onOpenChapter = { onOpenChapter(rec.chapterId) },
                        onMarkDone = { viewModel.toggleChapterCompleted(rec.chapterId, true) }
                    )
                }

                // Compact AI Insight Bar
                item(key = "home_ai_insight") {
                    Surface(
                        modifier = Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isAiAvailable) {
                                            "${apiKeyStatus.activeProviderLabel} আজকের কৌশল"
                                        } else {
                                            "ঐচ্ছিক AI পরামর্শ (অফলাইন)"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                if (isAiAvailable) {
                                    OutlinedButton(
                                        onClick = { viewModel.requestDailyAiInsight() },
                                        enabled = dailyAiInsightState !is AiTaskState.Loading,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("daily_ai_insight_button")
                                    ) {
                                        Text("সাজেশন নিন", style = MaterialTheme.typography.labelMedium)
                                    }
                                } else {
                                    TextButton(onClick = onOpenApiKeySettings) {
                                        Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("API কী সেট")
                                    }
                                }
                            }

                            when (val state = dailyAiInsightState) {
                                is AiTaskState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("পরামর্শ তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is AiTaskState.Success -> {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = state.data,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.dismissDailyAiInsight() },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                is AiTaskState.Error -> {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                AiTaskState.Idle -> Unit
                            }
                        }
                    }
                }

                // Section 2: "আমার সমস্যাসমূহ"
                item(key = "problems_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "আমার সমস্যাসমূহ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${toBanglaDigits(focusProblems.size)}টি",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (focusProblems.isEmpty()) {
                    item(key = "problems_empty") {
                        EmptyStateCard(
                            icon = Icons.Filled.CheckCircle,
                            title = "দারুণ! কোনো আটকে থাকা সমস্যা নেই",
                            subtitle = "সব অধ্যায় ও টপিক সুন্দরভাবে সাজানো আছে।"
                        )
                    }
                } else {
                    items(focusProblems, key = { it.id }) { problem ->
                        FocusProblemRow(
                            item = problem,
                            onClick = { onOpenChapter(problem.chapterId) }
                        )
                    }
                }

                item(key = "home_bottom_spacer") {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(96.dp)
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        StudyGoalDialog(
            currentTargetDays = targetDays,
            currentIntensity = dailyGuidance.intensity,
            remainingChaptersCount = remainingChapters,
            onDismiss = { showGoalDialog = false },
            onSaveTargetDays = { viewModel.setTargetDays(it) },
            onSelectIntensity = { viewModel.setDailyIntensity(it) }
        )
    }

    if (showHomeInfo) {
        StudyInfoDialog(
            title = "বিস্তারিত অগ্রগতি ও তথ্য",
            items = listOf(
                "বিষয় ও অধ্যায়" to "${toBanglaDigits(summaryStats.totalSubjects)}টি বিষয় • ${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)} অধ্যায় সম্পন্ন",
                "টপিক অগ্রগতি" to "${toBanglaDigits(summaryStats.completedTopics)}/${toBanglaDigits(summaryStats.totalTopics)}টি টপিক সম্পন্ন (যাচাইকৃত: ${toBanglaDigits(summaryStats.verifiedItemsCount)})",
                "সংগ্রহ" to "সংরক্ষিত নোট: ${toBanglaDigits(summaryStats.savedNotesCount)}টি • বুকমার্ক: ${toBanglaDigits(summaryStats.bookmarkedCount)}টি",
                "কাজের ধরন" to "উপরের লক্ষ্য-চিপে ট্যাপ করে নির্দিষ্ট দিন অথবা দৈনিক গতি ঠিক করতে পারবেন। কোনো টাইমার বা কাউন্টডাউন ছাড়াই পুরো পরিকল্পনা অফলাইনে চলে।"
            ),
            footerNote = "কোনো অধ্যায়ের ডানপাশের টিক চিহ্নে ট্যাপ করলেই সেটি তাৎক্ষণিকভাবে সম্পন্ন চিহ্নিত হবে।",
            onDismiss = { showHomeInfo = false }
        )
    }
}

@Composable
private fun TodayTaskRow(
    rec: DailyRecommendationItem,
    onOpenChapter: () -> Unit,
    onMarkDone: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenChapter)
            .testTag("today_task_chapter_${rec.chapterId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${rec.subjectNameBn} (${rec.paperLabel})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ChapterPriorityBadge(priorityLevel = rec.priorityLevel)
                    if (rec.isBookmarked) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "বুকমার্ক করা",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "অধ্যায় ${toBanglaDigits(rec.chapterNumber)}: ${rec.chapterTitleBn}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (rec.pendingTopicTitles.isNotEmpty()) {
                    Text(
                        text = rec.pendingTopicTitles.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = rec.reasonBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            IconButton(
                onClick = onMarkDone,
                modifier = Modifier.testTag("quick_done_chapter_${rec.chapterId}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "সম্পন্ন হিসেবে চিহ্নিত করুন",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FocusProblemRow(
    item: FocusProblemItem,
    onClick: () -> Unit
) {
    val badgeBg = when (item.type) {
        FocusProblemType.PARTIAL_CHAPTER -> MaterialTheme.colorScheme.tertiaryContainer
        FocusProblemType.BOOKMARKED_PRIORITY -> MaterialTheme.colorScheme.secondaryContainer
        FocusProblemType.NO_TOPICS -> MaterialTheme.colorScheme.primaryContainer
        FocusProblemType.UNVERIFIED_SYLLABUS -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when (item.type) {
        FocusProblemType.PARTIAL_CHAPTER -> MaterialTheme.colorScheme.onTertiaryContainer
        FocusProblemType.BOOKMARKED_PRIORITY -> MaterialTheme.colorScheme.onSecondaryContainer
        FocusProblemType.NO_TOPICS -> MaterialTheme.colorScheme.onPrimaryContainer
        FocusProblemType.UNVERIFIED_SYLLABUS -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("problem_card_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = item.type.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = item.subjectNameBn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = "অধ্যায় ${toBanglaDigits(item.chapterNumber)}: ${item.chapterTitleBn}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = item.detailBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "অধ্যায় খুলুন",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
