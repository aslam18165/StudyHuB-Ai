package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GuidanceEngine
import com.example.domain.AiEngineMode
import com.example.domain.AiTaskState
import com.example.domain.DailyRecommendationItem
import com.example.domain.DailyStudyGuidance
import com.example.domain.DailyTargetTopicItem
import com.example.domain.FocusProblemItem
import com.example.domain.StudySummaryStats
import com.example.ui.StudyHubUiState
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.ChapterPriorityBadge
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ModeStatusPill
import com.example.ui.components.SubjectDifficultyBadge
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.StudyCircularGlassButton
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyGroupedGlassContainer
import com.example.ui.designsystem.StudyGroupedHairlineDivider
import com.example.ui.designsystem.StudyHeroBentoPanel
import com.example.ui.designsystem.StudyMetricBentoTile
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.designsystem.tweenSpec
import com.example.ui.formatStudyMinutesBn
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@Composable
internal fun HomeModernTopBar(
    uiState: StudyHubUiState,
    onOpenSearch: () -> Unit,
    onShowInfo: () -> Unit,
    onCycleTheme: () -> Unit,
    onRefreshApp: () -> Unit,
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.studyhub_logo),
                    contentDescription = "StudyHub লোগো",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(3.dp)
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "StudyHub",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "HSC ব্যবসায় শিক্ষা",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StudyCircularGlassButton(
                icon = Icons.Outlined.Search,
                contentDescription = "সার্চ করুন",
                onClick = onOpenSearch,
                modifier = Modifier.testTag("home_search_button"),
            )

            Box {
                StudyCircularGlassButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = "আরও অপশন",
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("home_overflow_button"),
                )
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("অ্যাপের পরিচিতি ও গাইড") },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onShowInfo()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("থিম বদল (${uiState.preferences.themeMode.labelBn})") },
                        leadingIcon = { Icon(Icons.Outlined.Contrast, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onCycleTheme()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("অ্যাপ রিফ্রেশ করুন") },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                        onClick = {
                            showOverflowMenu = false
                            onRefreshApp()
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeHeroBentoSection(
    uiState: StudyHubUiState,
    stats: StudySummaryStats,
    guidance: DailyStudyGuidance,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenGoalDialog: () -> Unit,
) {
    val motion = LocalStudyMotionConfig.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val animatedProgress by animateFloatAsState(
        targetValue = stats.overallProgressFraction.coerceIn(0f, 1f),
        animationSpec = motion.springSpec(),
        label = "home_hero_ring",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.springSpec(),
        label = "home_hero_chevron",
    )

    StudyHeroBentoPanel(
        cornerRadius = 28.dp,
        modifier = Modifier
            .studyInteractiveSurface(
                shape = RoundedCornerShape(28.dp),
                onClickLabel = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                onClick = onToggleExpand,
            )
            .testTag("home_hero_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            // Top Status Strip — zero collision with top app bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                ModeStatusPill(
                    isAiReady = uiState.aiModeStatus.isAiActive,
                    preferOffline = uiState.aiModeStatus.preferOfflineMode,
                    isSignedIn = uiState.aiModeStatus.isSignedIn,
                    providerLabel = if (uiState.aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY) {
                        "API Key AI"
                    } else {
                        "Gemini AI"
                    },
                    compactLabel = false,
                    modifier = Modifier
                        .studyInteractiveSurface(shape = CircleShape, onClick = onOpenAiSettings)
                        .testTag("home_mode_pill"),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .studyInteractiveSurface(shape = CircleShape, onClick = onOpenGoalDialog)
                            .testTag("home_goal_settings_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "লক্ষ্য",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }

            // Asymmetric Bento Ring + Headline Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(86.dp),
                ) {
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val strokePx = 8.5.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        if (animatedProgress > 0f) {
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${GuidanceEngine.toBanglaDigits(stats.overallPercent)}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = primaryColor,
                        )
                        Text(
                            text = "সম্পন্ন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "সামগ্রিক প্রস্তুতি অগ্রগতি",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = guidance.headlineBn,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${GuidanceEngine.toBanglaDigits(stats.completedChapters)}/${GuidanceEngine.toBanglaDigits(stats.totalChapters)} অধ্যায় • ${GuidanceEngine.toBanglaDigits(stats.completedTopics)}/${GuidanceEngine.toBanglaDigits(stats.totalTopics)} টপিক",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 3 Bento Metric Tiles
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StudyMetricBentoTile(
                    icon = Icons.Outlined.MenuBook,
                    value = "${GuidanceEngine.toBanglaDigits(stats.completedChapters)}/${GuidanceEngine.toBanglaDigits(stats.totalChapters)}",
                    label = "অধ্যায়",
                    modifier = Modifier.weight(1f),
                )
                StudyMetricBentoTile(
                    icon = Icons.Outlined.EditNote,
                    value = GuidanceEngine.toBanglaDigits(stats.savedNotesCount),
                    label = "নোট",
                    tint = MaterialTheme.colorScheme.secondary,
                    containerTint = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StudyMetricBentoTile(
                    icon = Icons.Outlined.Bookmarks,
                    value = GuidanceEngine.toBanglaDigits(stats.bookmarkedCount),
                    label = "বুকমার্ক",
                    tint = MaterialTheme.colorScheme.tertiary,
                    containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
            }

            // Expandable Detail Drawer
            AnimatedVisibility(
                visible = expanded,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(18.dp)),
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
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                        ) {
                            Text(
                                text = guidance.summaryBn,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    LabeledProgressBar(
                        progress = stats.overallProgressFraction,
                        percent = stats.overallPercent,
                        label = "মোট সিলেবাস (${GuidanceEngine.toBanglaDigits(stats.completedTopics)}/${GuidanceEngine.toBanglaDigits(stats.totalTopics)} টপিক)",
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = guidance.dailyPaceNoteBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeRevisionQuizBentoCard(
    questionsCount: Int,
    revisionNeededCount: Int,
    flashcardsCount: Int,
    onOpenRevisionQuiz: () -> Unit,
) {
    StudyGlassCard(
        cornerRadius = 24.dp,
        onClick = onOpenRevisionQuiz,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_revision_quiz_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                    .border(
                        0.85.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                        RoundedCornerShape(15.dp),
                    ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Quiz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "দৈনিক রিভিশন কুইজ ও ফ্ল্যাশকার্ড",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "প্রশ্ন ${GuidanceEngine.toBanglaDigits(questionsCount)}টি • রিভিশন বাকি ${GuidanceEngine.toBanglaDigits(revisionNeededCount)}টি • কার্ড ${GuidanceEngine.toBanglaDigits(flashcardsCount)}টি",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "কুইজ খুলুন",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(9.dp).size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DailyRecommendationCard(
    item: DailyRecommendationItem,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onToggleTopic: (Int, DailyTargetTopicItem) -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val semantic = LocalStudySemanticColors.current
    val isDone = item.isTodayTargetCompleted
    val motion = LocalStudyMotionConfig.current
    val cardBorderColor by animateColorAsState(
        targetValue = if (isDone) semantic.verifiedFg.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = motion.tweenSpec(200),
        label = "rec_border_${item.chapterId}",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(if (isDone) 1.15.dp else 0.85.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .studyInteractiveSurface(shape = RoundedCornerShape(22.dp), onClick = onClick)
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
                        (fadeIn(motion.tweenSpec(150)) + scaleIn(
                            initialScale = 0.78f,
                            animationSpec = motion.springSpec(dampingRatio = Spring.DampingRatioMediumBouncy),
                        )) togetherWith (fadeOut(motion.tweenSpec(100)) + scaleOut(targetScale = 0.8f))
                    },
                    label = "rec_check_${item.chapterId}",
                ) { done ->
                    Icon(
                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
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
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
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
                            shape = CircleShape,
                            color = semantic.verifiedBg,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = if (item.isChapterCompleted) "অধ্যায় সম্পন্ন" else "আজকের অংশ সম্পন্ন",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = semantic.verifiedFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    } else if (item.isManuallyAdded) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        ) {
                            Text(
                                text = "অতিরিক্ত যোগ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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
                            val chipShape = RoundedCornerShape(11.dp)
                            Surface(
                                shape = chipShape,
                                color = if (topic.isCompleted) {
                                    semantic.verifiedBg.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)
                                },
                                border = BorderStroke(
                                    0.9.dp,
                                    if (topic.isCompleted) {
                                        semantic.verifiedFg.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier
                                    .studyInteractiveSurface(
                                        shape = chipShape,
                                        onClick = { onToggleTopic(idx, topic) },
                                    )
                                    .testTag("daily_topic_chip_${item.chapterId}_$idx"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (topic.isCompleted) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.RadioButtonUnchecked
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
internal fun DailyAiInsightCard(
    uiState: StudyHubUiState,
    onRequestInsight: (Boolean) -> Unit,
    onDismissInsight: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    StudyGlassCard(
        cornerRadius = 24.dp,
        modifier = Modifier
            .fillMaxWidth()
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "আজকের AI পড়ার কৌশল",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(
                    onClick = onOpenAiSettings,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(15.dp))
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
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScaleFeedback(),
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
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("request_daily_ai_insight_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI পড়ার পরামর্শ আনুন")
                        }
                    }
                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 2)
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
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        ) {
                            Text(
                                text = state.data,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = textMerge.bodyTextAlign,
                                modifier = Modifier.padding(14.dp),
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
internal fun FocusProblemsGroupedPanel(
    problems: List<FocusProblemItem>,
    onOpenChapter: (Long) -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    StudyGroupedGlassContainer(cornerRadius = 24.dp) {
        problems.forEachIndexed { idx, item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .studyInteractiveSurface(
                        shape = RoundedCornerShape(14.dp),
                        onClick = { onOpenChapter(item.chapterId) },
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("focus_problem_${item.id}"),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (textMerge.enabled) 2.dp else 4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${item.subjectNameBn} (${item.paperLabel})",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                        Text(
                            text = item.type.labelBn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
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
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "অধ্যায় খুলুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (idx < problems.lastIndex) {
                StudyGroupedHairlineDivider()
            }
        }
    }
}
