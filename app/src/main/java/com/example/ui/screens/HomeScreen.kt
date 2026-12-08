package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.DailyIntensity
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AddMoreStudySheet
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.BookTimeBreakdownCard
import com.example.ui.components.CompletedStudiesSheet
import com.example.ui.components.DashboardSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectProgressRingCard
import com.example.ui.components.WeeklyStreakStripCard
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun HomeScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenSubjects: () -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenRevisionQuiz: () -> Unit,
    bottomContentPadding: Dp = 96.dp,
) {
    var showInfoDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showAddMoreStudySheet by remember { mutableStateOf(false) }
    var showCompletedStudiesSheet by remember { mutableStateOf(false) }
    var progressExpanded by rememberSaveable { mutableStateOf(false) }
    var todayTargetExpanded by rememberSaveable { mutableStateOf(true) }

    val stats = uiState.summaryStats
    val guidance = uiState.dailyStudyGuidance
    val remainingChapters = remember(stats.totalChapters, stats.completedChapters) {
        maxOf(0, stats.totalChapters - stats.completedChapters)
    }
    val revisionNeededCount = remember(uiState.practiceQuestions) {
        uiState.practiceQuestions.count { it.needsRevision }
    }
    val orderedRecommendations = remember(guidance.recommendations) {
        guidance.recommendations.sortedBy { it.isTodayTargetCompleted }
    }
    val topFocusProblems = remember(uiState.focusProblems) {
        uiState.focusProblems.take(6)
    }
    val badgeLabel = remember(guidance.recommendations.size, guidance.isTodayTargetCompleted, guidance.completedTodayCount) {
        when {
            guidance.recommendations.isEmpty() -> null
            guidance.isTodayTargetCompleted -> "সব সম্পন্ন"
            else -> "${GuidanceEngine.toBanglaDigits(guidance.completedTodayCount)}/${GuidanceEngine.toBanglaDigits(guidance.recommendations.size)} সম্পন্ন"
        }
    }
    val completedActionLabel = remember(guidance.recommendations, uiState.chapters) {
        val todayDoneIds = guidance.recommendations
            .filter { it.isTodayTargetCompleted || it.targetTopics.any { t -> t.isCompleted } }
            .map { it.chapterId }
            .toSet()
        val extraDoneChapters = uiState.chapters.count { it.isCompleted && it.id !in todayDoneIds }
        val completedActionCount = todayDoneIds.size + extraDoneChapters
        if (completedActionCount > 0) {
            "শেষ করা (${GuidanceEngine.toBanglaDigits(completedActionCount)})"
        } else {
            "শেষ করা"
        }
    }
    val textMerge = LocalStudyTextMerge.current

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
    ) {
        item(key = "home_top_header", contentType = "header") {
            HomeModernTopBar(
                uiState = uiState,
                onOpenSearch = onOpenSearch,
                onShowInfo = { showInfoDialog = true },
                onCycleTheme = { viewModel.cycleThemeMode() },
                onRefreshApp = { viewModel.refreshApp(showFeedback = true) },
            )
        }

        if (!uiState.isSeeded) {
            item(key = "home_loading_skeleton", contentType = "dashboard_skeleton") {
                DashboardSkeleton()
            }
        } else {
            // Bento Hero Stage at the top of the workspace
            item(key = "home_overall_progress", contentType = "hero_bento_card") {
                HomeHeroBentoSection(
                    uiState = uiState,
                    stats = stats,
                    guidance = guidance,
                    expanded = progressExpanded,
                    onToggleExpand = { progressExpanded = !progressExpanded },
                    onOpenAiSettings = onOpenAiSettings,
                    onOpenGoalDialog = { showGoalDialog = true },
                )
            }

            item(key = "home_today_section_header", contentType = "section_header") {
                SectionHeaderRow(
                    icon = Icons.Outlined.EditNote,
                    title = "আজকের প্রস্তাবিত পড়া",
                    badgeText = badgeLabel,
                    actionLabel = completedActionLabel,
                    actionIcon = Icons.Outlined.TaskAlt,
                    onActionClick = { showCompletedStudiesSheet = true },
                    actionTestTag = "open_completed_studies_button",
                    isExpanded = todayTargetExpanded,
                    onToggleExpand = { todayTargetExpanded = !todayTargetExpanded },
                    expandTestTag = "toggle_today_recommendations_expand",
                )
            }

            if (!todayTargetExpanded) {
                item(key = "today_target_collapsed_summary", contentType = "collapsed_summary") {
                    StudyGlassCard(
                        cornerRadius = 20.dp,
                        onClick = { todayTargetExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_target_collapsed_card"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = guidance.headlineBn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (guidance.isTodayTargetCompleted) {
                                        "আজকের টার্গেট সম্পন্ন — খুলতে বা আরও পড়তে চাপুন"
                                    } else {
                                        "${GuidanceEngine.toBanglaDigits(guidance.recommendations.size)}টি অধ্যায় দেখতে চাপুন"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = "বিস্তারিত দেখুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (todayTargetExpanded) {
                val todaySugState = uiState.suggestionStateFor(AiSuggestionSurface.TODAY_TARGET)
                item(key = "today_target_ai_suggestion_bar", contentType = "ai_suggestion_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "সহজ/কঠিন বই ও রুটিন অনুযায়ী পড়া বাছাই",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            AiSuggestionButton(
                                label = "AI Suggestion",
                                isLoading = todaySugState is AiTaskState.Loading,
                                onClick = {
                                    viewModel.requestContextualAiSuggestions(AiSuggestionSurface.TODAY_TARGET)
                                },
                                testTag = "home_today_ai_suggestion_button",
                            )
                        }
                        AiSuggestionPreviewCard(
                            state = todaySugState,
                            onRefresh = {
                                viewModel.requestContextualAiSuggestions(
                                    surface = AiSuggestionSurface.TODAY_TARGET,
                                    forceRefresh = true,
                                )
                            },
                            onDismiss = {
                                viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.TODAY_TARGET)
                            },
                            onApplyItem = { item ->
                                viewModel.applyContextualAiSuggestion(AiSuggestionSurface.TODAY_TARGET, item)
                            },
                            testTagPrefix = "home_today",
                        )
                    }
                }

                when {
                    guidance.recommendations.isEmpty() -> {
                        item(key = "daily_target_empty_or_all_done", contentType = "empty_card") {
                            EmptyStateCard(
                                icon = Icons.Filled.CheckCircle,
                                title = if (guidance.isAllCompleted) "সব অধ্যায় সম্পন্ন হয়েছে!" else "নতুন প্রস্তাবনা পাওয়া যায়নি",
                                subtitle = if (guidance.isAllCompleted) {
                                    "অভিনন্দন! নিয়মিত রিভিশন কুইজ ও ফ্ল্যাশকার্ড দিয়ে প্রস্তুতি ঝালিয়ে নিন।"
                                } else {
                                    "বিষয় ও অধ্যায় যোগ করলে এখানে প্রতিদিনের পড়ার পরামর্শ দেখাবে।"
                                },
                            )
                        }
                    }
                    guidance.isTodayTargetCompleted -> {
                        item(key = "daily_target_completed_banner", contentType = "completed_banner") {
                            val semantic = LocalStudySemanticColors.current
                            StudyGlassCard(
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_target_completed_card"),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = semantic.verifiedBg,
                                            border = BorderStroke(1.dp, semantic.verifiedFg.copy(alpha = 0.35f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = semantic.verifiedFg,
                                                modifier = Modifier
                                                    .padding(8.dp)
                                                    .size(22.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "আজকের টার্গেট সম্পূর্ণ হয়েছে!",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "আপনার আজকের নির্ধারিত ${GuidanceEngine.toBanglaDigits(guidance.recommendations.size)}টি অধ্যায়ের পড়া সম্পন্ন হয়েছে। আপনি না চাইলে পরের দিনের অধ্যায় যোগ হবে না।",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { showAddMoreStudySheet = true },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .pressScaleFeedback()
                                            .testTag("add_more_study_button"),
                                    ) {
                                        Icon(Icons.Outlined.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("আজকে আমি আরো পড়তে চাই")
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (guidance.bookTimeAllocations.isNotEmpty()) {
                            item(key = "today_book_time_breakdown", contentType = "book_breakdown_card") {
                                BookTimeBreakdownCard(
                                    allocations = guidance.bookTimeAllocations,
                                    totalMinutes = guidance.plannedMinutes
                                        ?: uiState.preferences.dailyStudyMinutes
                                        ?: 120,
                                )
                            }
                        }

                        items(
                            items = orderedRecommendations,
                            key = { it.chapterId },
                            contentType = { "daily_rec_card" },
                        ) { rec ->
                            DailyRecommendationCard(
                                item = rec,
                                onClick = { onOpenChapter(rec.chapterId) },
                                onComplete = { viewModel.toggleDailyRecommendationCheck(rec) },
                                onToggleTopic = { idx, topic ->
                                    viewModel.toggleDailyTargetTopic(rec.chapterId, idx, topic)
                                },
                            )
                        }

                        item(key = "inline_add_more_study_action", contentType = "action_button") {
                            OutlinedButton(
                                onClick = { showAddMoreStudySheet = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback()
                                    .testTag("add_more_study_secondary_button"),
                            ) {
                                Icon(Icons.Outlined.AddCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("আজকে আমি আরো পড়তে চাই")
                            }
                        }
                    }
                }
            }

            item(key = "daily_target_planner", contentType = "daily_planner_card") {
                DailyTargetPlannerCard(
                    uiState = uiState,
                    onApplyStudyMinutes = { minutes ->
                        viewModel.setDailyStudyMinutesAndPlan(minutes, autoPlanWithAi = true)
                    },
                    onSendChatMessage = { message ->
                        viewModel.sendDailyPlannerChatMessage(message)
                    },
                    onResetCustomPlan = {
                        viewModel.clearCustomAiDailyPlan()
                    },
                    onDismissError = {
                        viewModel.dismissDailyPlannerError()
                    },
                    onOpenAiSettings = onOpenAiSettings,
                )
            }

            item(key = "home_weekly_streak", contentType = "streak_card") {
                WeeklyStreakStripCard(streak = uiState.studyStreakSummary)
            }

            item(key = "home_revision_quiz_banner_item", contentType = "banner_card") {
                HomeRevisionQuizBentoCard(
                    questionsCount = uiState.practiceQuestions.size,
                    revisionNeededCount = revisionNeededCount,
                    flashcardsCount = uiState.flashcards.size,
                    onOpenRevisionQuiz = onOpenRevisionQuiz,
                )
            }

            item(key = "home_daily_ai_insight", contentType = "ai_insight_card") {
                DailyAiInsightCard(
                    uiState = uiState,
                    onRequestInsight = { force -> viewModel.requestDailyAiInsight(force) },
                    onDismissInsight = { viewModel.dismissDailyAiInsight() },
                    onOpenAiSettings = onOpenAiSettings,
                )
            }

            if (uiState.subjectsWithStats.isNotEmpty()) {
                item(key = "home_subject_progress_carousel", contentType = "subject_carousel") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderRow(
                            icon = Icons.Outlined.MenuBook,
                            title = "বিষয়ভিত্তিক অগ্রগতি",
                            badgeText = "${GuidanceEngine.toBanglaDigits(uiState.subjectsWithStats.size)}টি",
                            actionLabel = "সব দেখুন",
                            onActionClick = onOpenSubjects,
                            actionTestTag = "home_all_subjects_button",
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = uiState.subjectsWithStats,
                                key = { it.subject.id },
                                contentType = { "subject_ring_card" },
                            ) { item ->
                                SubjectProgressRingCard(
                                    item = item,
                                    onClick = { onOpenSubject(item.subject.id) },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "home_focus_problems_header", contentType = "section_header") {
                SectionHeaderRow(
                    icon = Icons.Outlined.WarningAmber,
                    title = "মনোযোগ প্রয়োজন এমন অধ্যায়",
                    badgeText = if (uiState.focusProblems.isEmpty()) null else "${GuidanceEngine.toBanglaDigits(uiState.focusProblems.size)}টি",
                )
            }

            if (uiState.focusProblems.isEmpty()) {
                item(key = "home_focus_problems_empty", contentType = "empty_card") {
                    EmptyStateCard(
                        icon = Icons.Filled.CheckCircle,
                        title = "কোনো অসমাপ্ত জট পাওয়া যায়নি",
                        subtitle = "আপনার অধ্যায়গুলো সুন্দরভাবে গুছানো আছে।",
                    )
                }
            } else {
                item(key = "home_focus_problems_group", contentType = "focus_problem_group") {
                    FocusProblemsGroupedPanel(
                        problems = topFocusProblems,
                        onOpenChapter = onOpenChapter,
                    )
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        title = "StudyHub — HSC বিজনেস স্টাডিজ",
        items = listOf(
            "অফলাইন ও নিরাপদ" to "আপনার সমস্ত অধ্যায়, টপিক, নোট, ফ্ল্যাশকার্ড এবং অনুশীলন প্রশ্ন ডিভাইসের লোকাল ডেটাবেসে সংরক্ষিত থাকে।",
            "লগইনহীন AI ও অফলাইন মোড" to "কোনো ঝামেলা ছাড়াই অফলাইন ও লগইন ছাড়া Firebase AI চলে; চাইলে AI সেটিংস থেকে নিজস্ব Gemini API Key-ও ব্যবহার করতে পারবেন।",
            "ব্যাকআপ ও রিস্টোর" to "সেটিংস থেকে যেকোনো সময় JSON ব্যাকআপ এবং নোট .txt ফাইল আকারে এক্সপোর্ট ও পুনরুদ্ধার করা যায়।",
        ),
        footerNote = "নির্দেশনা: প্রাথমিক নমুনা সিলেবাস বোর্ড বইয়ের সাথে মিলিয়ে 'যাচাইকৃত' হিসেবে চিহ্নিত করুন।",
        onDismiss = { showInfoDialog = false },
    )

    StudyGoalDialog(
        open = showGoalDialog,
        currentTargetDays = uiState.preferences.targetDays,
        currentIntensity = uiState.preferences.dailyIntensity,
        remainingChaptersCount = remainingChapters,
        onDismiss = { showGoalDialog = false },
        onSaveTargetDays = { days -> viewModel.setTargetDays(days) },
        onSelectIntensity = { intensity: DailyIntensity -> viewModel.setDailyIntensity(intensity) },
    )

    if (showAddMoreStudySheet) {
        AddMoreStudySheet(
            uiState = uiState,
            onDismiss = {
                viewModel.dismissExtraStudyError()
                showAddMoreStudySheet = false
            },
            onDismissError = { viewModel.dismissExtraStudyError() },
            onRequestAiExtra = { minutes, instruction ->
                viewModel.requestExtraAiStudyTopics(
                    extraMinutes = minutes,
                    customInstruction = instruction,
                    onSuccess = { showAddMoreStudySheet = false },
                )
            },
            onConfirmManualExtra = { wholeChapterIds, topicIdsByChapter ->
                viewModel.appendManualExtraStudyItems(wholeChapterIds, topicIdsByChapter)
                showAddMoreStudySheet = false
            },
        )
    }

    if (showCompletedStudiesSheet) {
        CompletedStudiesSheet(
            uiState = uiState,
            onDismiss = { showCompletedStudiesSheet = false },
            onOpenChapter = onOpenChapter,
            onRestoreRecommendationToToday = { rec ->
                viewModel.restoreCompletedRecommendationToToday(rec)
            },
            onToggleDailyTopicIncomplete = { chapterId, idx, topic ->
                viewModel.toggleDailyTargetTopic(chapterId, idx, topic)
            },
            onReopenCompletedChapter = { chapterId, addToToday ->
                viewModel.reopenCompletedChapter(chapterId, addToToday)
            },
            onReopenCompletedTopic = { topicId, addToToday ->
                viewModel.reopenCompletedTopic(topicId, addToToday)
            },
        )
    }
}
