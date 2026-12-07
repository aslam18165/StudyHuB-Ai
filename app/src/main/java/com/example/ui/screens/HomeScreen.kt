package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.DailyIntensity
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyTargetTopicItem
import com.example.domain.FocusProblemItem
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.formatStudyMinutesBn
import com.example.ui.components.AddMoreStudySheet
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.BookTimeBreakdownCard
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.CompletedStudiesSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ModeStatusPill
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectDifficultyBadge
import com.example.ui.components.SubjectProgressRingCard
import com.example.ui.components.WeeklyStreakStripCard
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardContainerColor
import com.example.ui.components.studyCardGlow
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
    bottomContentPadding: androidx.compose.ui.unit.Dp = 96.dp,
) {
    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }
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
            top = 12.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_screen"),
    ) {
        item(key = "home_top_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.studyhub_logo),
                        contentDescription = "StudyHub লোগো",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    )
                    Column {
                        Text(
                            text = "StudyHub",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "HSC ব্যবসায় শিক্ষা • অফলাইন ট্র্যাকার",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    ModeStatusPill(
                        isAiReady = uiState.aiModeStatus.isAiActive,
                        preferOffline = uiState.aiModeStatus.preferOfflineMode,
                        isSignedIn = uiState.aiModeStatus.isSignedIn,
                        providerLabel = if (uiState.aiModeStatus.engineMode == com.example.domain.AiEngineMode.CUSTOM_API_KEY) {
                            "API Key AI"
                        } else {
                            "Gemini AI"
                        },
                        modifier = Modifier
                            .clickable(onClick = onOpenAiSettings)
                            .testTag("home_mode_pill"),
                    )
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "সার্চ করুন",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_overflow_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "আরও অপশন",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("অ্যাপের পরিচিতি ও গাইড") },
                                leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showInfoDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("থিম বদল (${uiState.preferences.themeMode.labelBn})") },
                                leadingIcon = { Icon(Icons.Filled.Contrast, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.cycleThemeMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("অ্যাপ রিফ্রেশ করুন") },
                                leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.refreshApp(showFeedback = true)
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "home_today_section_header", contentType = "section_header") {
            SectionHeaderRow(
                icon = Icons.Filled.EditNote,
                title = "আজকের প্রস্তাবিত পড়া",
                badgeText = badgeLabel,
                actionLabel = completedActionLabel,
                actionIcon = Icons.Filled.TaskAlt,
                onActionClick = { showCompletedStudiesSheet = true },
                actionTestTag = "open_completed_studies_button",
                isExpanded = todayTargetExpanded,
                onToggleExpand = { todayTargetExpanded = !todayTargetExpanded },
                expandTestTag = "toggle_today_recommendations_expand",
            )
        }

        if (!todayTargetExpanded) {
            item(key = "today_target_collapsed_summary", contentType = "collapsed_summary") {
                Card(
                    onClick = { todayTargetExpanded = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = studyCardColors(),
                    border = studyCardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .studyCardGlow(16.dp)
                        .testTag("today_target_collapsed_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            imageVector = Icons.Filled.ExpandMore,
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
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = studyCardColors(),
                            border = BorderStroke(1.2.dp, semantic.verifiedFg.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .studyCardGlow(18.dp)
                                .testTag("daily_target_completed_card"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = semantic.verifiedBg,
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_more_study_button"),
                                ) {
                                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("add_more_study_secondary_button"),
                        ) {
                            Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(17.dp))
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
                onSignIn = {
                    viewModel.signInWithGoogle(context)
                },
                onDismissAuthError = {
                    viewModel.clearAuthError()
                },
                onOpenAiSettings = onOpenAiSettings,
            )
        }

        item(key = "home_daily_ai_insight", contentType = "ai_insight_card") {
            DailyAiInsightCard(
                uiState = uiState,
                onRequestInsight = { force -> viewModel.requestDailyAiInsight(force) },
                onDismissInsight = { viewModel.dismissDailyAiInsight() },
                onSignIn = { viewModel.signInWithGoogle(context) },
                onDismissAuthError = { viewModel.clearAuthError() },
                onOpenAiSettings = onOpenAiSettings,
            )
        }

        item(key = "home_overall_progress", contentType = "hero_progress_card") {
            Card(
                onClick = { progressExpanded = !progressExpanded },
                shape = RoundedCornerShape(20.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(20.dp)
                    .testTag("home_hero_card"),
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "${GuidanceEngine.toBanglaDigits(stats.overallPercent)}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "সামগ্রিক প্রস্তুতি অগ্রগতি",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${GuidanceEngine.toBanglaDigits(stats.completedChapters)}/${GuidanceEngine.toBanglaDigits(stats.totalChapters)} অধ্যায় • ${GuidanceEngine.toBanglaDigits(stats.completedTopics)}/${GuidanceEngine.toBanglaDigits(stats.totalTopics)} টপিক সম্পন্ন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val heroProgressAnimated by animateFloatAsState(
                                targetValue = stats.overallProgressFraction.coerceIn(0f, 1f),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                label = "home_hero_progress",
                            )
                            LinearProgressIndicator(
                                progress = { heroProgressAnimated },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.80f),
                                strokeCap = StrokeCap.Round,
                            )
                        }
                        val heroChevronRotation by animateFloatAsState(
                            targetValue = if (progressExpanded) 180f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            label = "hero_chevron",
                        )
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = if (progressExpanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer { rotationZ = heroChevronRotation },
                        )
                    }

                    AnimatedVisibility(
                        visible = progressExpanded,
                        enter = fadeIn(tween(180)) + expandVertically(
                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                        ),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp),
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.studyhub_banner),
                                    contentDescription = "HSC ব্যবসায় শিক্ষা স্টাডি ব্যানার",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = guidance.headlineBn,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = guidance.summaryBn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = "${GuidanceEngine.toBanglaDigits(stats.overallPercent)}%",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                LabeledProgressBar(
                                    progress = stats.overallProgressFraction,
                                    percent = stats.overallPercent,
                                    label = "সামগ্রিক সিলেবাস অগ্রগতি (${GuidanceEngine.toBanglaDigits(stats.completedChapters)}/${GuidanceEngine.toBanglaDigits(stats.totalChapters)} অধ্যায়)",
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HeroStatTile(
                                        value = "${GuidanceEngine.toBanglaDigits(stats.completedTopics)}/${GuidanceEngine.toBanglaDigits(stats.totalTopics)}",
                                        label = "টপিক সম্পন্ন",
                                        modifier = Modifier.weight(1f),
                                    )
                                    HeroStatTile(
                                        value = GuidanceEngine.toBanglaDigits(stats.savedNotesCount),
                                        label = "নোট সংরক্ষিত",
                                        modifier = Modifier.weight(1f),
                                    )
                                    HeroStatTile(
                                        value = GuidanceEngine.toBanglaDigits(stats.bookmarkedCount),
                                        label = "বুকমার্ক",
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Flag,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = guidance.dailyPaceNoteBn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        TextButton(
                                            onClick = { showGoalDialog = true },
                                            modifier = Modifier.testTag("home_goal_settings_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("লক্ষ্য বদলান")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "home_weekly_streak", contentType = "streak_card") {
            WeeklyStreakStripCard(streak = uiState.studyStreakSummary)
        }

        item(key = "home_revision_quiz_banner_item", contentType = "banner_card") {
            Card(
                onClick = onOpenRevisionQuiz,
                shape = RoundedCornerShape(20.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(20.dp)
                    .testTag("home_revision_quiz_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(
                                    0.85.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    RoundedCornerShape(14.dp),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Column {
                            Text(
                                text = "দৈনিক রিভিশন কুইজ ও ফ্ল্যাশকার্ড",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "সংরক্ষিত প্রশ্ন ${GuidanceEngine.toBanglaDigits(uiState.practiceQuestions.size)}টি • রিভিশন বাকি ${GuidanceEngine.toBanglaDigits(revisionNeededCount)}টি • কার্ড ${GuidanceEngine.toBanglaDigits(uiState.flashcards.size)}টি",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "কুইজ খুলুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(8.dp).size(18.dp),
                        )
                    }
                }
            }
        }

        if (uiState.subjectsWithStats.isNotEmpty()) {
            item(key = "home_subject_progress_carousel", contentType = "subject_carousel") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeaderRow(
                        icon = Icons.Filled.MenuBook,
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
                icon = Icons.Filled.WarningAmber,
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
            items(
                items = topFocusProblems,
                key = { it.id },
                contentType = { "focus_problem_card" },
            ) { problem ->
                FocusProblemCard(
                    item = problem,
                    onClick = { onOpenChapter(problem.chapterId) },
                )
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

@Composable
private fun HeroStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyRecommendationCard(
    item: DailyRecommendationItem,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onToggleTopic: (Int, DailyTargetTopicItem) -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val semantic = LocalStudySemanticColors.current
    val isDone = item.isTodayTargetCompleted
    val cardBorderColor by animateColorAsState(
        targetValue = if (isDone) semantic.verifiedFg.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(200),
        label = "rec_border_${item.chapterId}",
    )

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = studyCardColors(),
        border = if (isDone) BorderStroke(1.1.dp, cardBorderColor) else studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(16.dp)
            .testTag("daily_rec_${item.chapterId}"),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(textMerge.cardPadding),
        ) {
            IconButton(
                onClick = onComplete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("complete_rec_${item.chapterId}"),
            ) {
                AnimatedContent(
                    targetState = isDone,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))) togetherWith
                            (fadeOut(tween(100)) + scaleOut(targetScale = 0.8f))
                    },
                    label = "rec_check_${item.chapterId}",
                ) { done ->
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (done) "সম্পন্ন হয়েছে (আনডু করতে চাপুন)" else "সম্পন্ন হিসেবে চিহ্নিত করুন",
                        tint = if (done) semantic.verifiedFg else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(if (textMerge.enabled) 4.dp else 6.dp),
                modifier = Modifier.weight(1f),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${item.subjectNameBn} (${item.paperLabel})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                    if (item.isBookmarked) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = "বুকমার্ক করা",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .size(14.dp)
                                .align(Alignment.CenterVertically),
                        )
                    }
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        ChapterPriorityBadge(priorityLevel = item.priorityLevel)
                    }
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        SubjectDifficultyBadge(
                            difficulty = item.subjectDifficulty,
                            autoAdjusted = item.isDifficultyAutoAdjusted,
                        )
                    }
                    item.allocatedMinutes?.let { minutes ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = "নির্ধারিত সময়",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = formatStudyMinutesBn(minutes),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (isDone) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.verifiedBg,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = if (item.isChapterCompleted) "অধ্যায় সম্পন্ন" else "আজকের অংশ সম্পন্ন",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = semantic.verifiedFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    } else if (item.isManuallyAdded) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = "অতিরিক্ত যোগ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(item.chapterNumber)}: ${item.chapterTitleBn}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (item.totalTopicsInChapter > 0) {
                        "${item.reasonBn} • অধ্যায়ে সম্পন্ন ${GuidanceEngine.toBanglaDigits(item.completedTopicsInChapter)}/${GuidanceEngine.toBanglaDigits(item.totalTopicsInChapter)} টপিক"
                    } else {
                        item.reasonBn
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )

                if (item.targetTopics.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        item.targetTopics.forEachIndexed { idx, topic ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (topic.isCompleted) {
                                    semantic.verifiedBg.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (topic.isCompleted) {
                                        semantic.verifiedFg.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleTopic(idx, topic) }
                                    .testTag("daily_topic_chip_${item.chapterId}_$idx"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (topic.isCompleted) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = null,
                                        tint = if (topic.isCompleted) {
                                            semantic.verifiedFg
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = topic.titleBn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            textDecoration = if (topic.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (topic.isCompleted) {
                                            semantic.verifiedFg
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyAiInsightCard(
    uiState: StudyHubUiState,
    onRequestInsight: (Boolean) -> Unit,
    onDismissInsight: () -> Unit,
    onSignIn: () -> Unit,
    onDismissAuthError: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(20.dp)
            .testTag("daily_ai_insight_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "আজকের AI পড়ার কৌশল",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(onClick = onOpenAiSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("মোড")
                }
            }

            if (!uiState.aiModeStatus.isAiActive) {
                Text(
                    text = if (uiState.aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। চাইলে AI ও অফলাইন মোড সেটিংস থেকে অনলাইন Gemini AI চালু করতে পারেন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
                OutlinedButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("AI ও অফলাইন মোড সেটিংস")
                }
            } else {
                when (val state = uiState.dailyAiInsightState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = "আজকের বাকি অধ্যায় ও সময় অনুযায়ী সংক্ষিপ্ত রোডম্যাপ পেতে নিচের বাটনে চাপুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onRequestInsight(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_daily_ai_insight_button"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI পড়ার পরামর্শ আনুন")
                        }
                    }
                    is AiTaskState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = "আজকের পড়ার কৌশল তৈরি হচ্ছে...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onRequestInsight(true) }) {
                                Text("আবার চেষ্টা করুন")
                            }
                            TextButton(onClick = onDismissInsight) {
                                Text("বন্ধ করুন")
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        ) {
                            Text(
                                text = state.data,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = textMerge.bodyTextAlign,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { onRequestInsight(true) }) {
                                Text("নতুন পরামর্শ")
                            }
                            TextButton(onClick = onDismissInsight) {
                                Text("লুকান")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusProblemCard(
    item: FocusProblemItem,
    onClick: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .studyCardGlow(16.dp)
            .testTag("focus_problem_${item.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(if (textMerge.enabled) 2.dp else 4.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${item.subjectNameBn} (${item.paperLabel})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = item.type.labelBn,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(item.chapterNumber)}: ${item.chapterTitleBn}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = item.detailBn,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = textMerge.bodyTextAlign,
            )
        }
    }
}
