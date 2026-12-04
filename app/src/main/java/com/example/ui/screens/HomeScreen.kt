package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.FocusProblemItem
import com.example.data.local.FocusProblemType
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ModeStatusPill
import com.example.ui.components.TargetDaysDialog
import com.example.ui.components.ThemeCycleButton
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: StudyHubViewModel,
    onOpenChapter: (Long) -> Unit,
    onOpenApiKeySettings: () -> Unit,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val dailyGuidance by viewModel.dailyStudyGuidance.collectAsStateWithLifecycle()
    val focusProblems by viewModel.focusProblems.collectAsStateWithLifecycle()
    val targetDays by viewModel.targetDays.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dailyAiInsightState by viewModel.dailyAiInsightState.collectAsStateWithLifecycle()

    var showTargetDaysDialog by remember { mutableStateOf(false) }

    val remainingChapters = (summaryStats.totalChapters - summaryStats.completedChapters).coerceAtLeast(0)

    Scaffold(
        contentWindowInsets = contentWindowInsets,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "StudyHub",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "আজকের করণীয় ও মনোযোগের বিষয়",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenApiKeySettings)
                            .testTag("home_mode_pill_button")
                    ) {
                        ModeStatusPill(
                            isAiReady = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
                            preferOffline = apiKeyStatus.preferOfflineMode,
                            providerLabel = apiKeyStatus.activeProviderLabel
                        )
                    }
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Compact Progress + Manual Target Days Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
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
                                    text = "সিলেবাস অগ্রগতি",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                AssistChip(
                                    onClick = { showTargetDaysDialog = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (targetDays != null) {
                                                "লক্ষ্য: ${toBanglaDigits(targetDays!!)} দিন"
                                            } else {
                                                "দিন সেট করুন"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("home_target_days_chip")
                                )
                            }

                            LabeledProgressBar(
                                progress = summaryStats.overallProgressFraction,
                                percent = summaryStats.overallPercent,
                                label = "সম্পন্ন ${toBanglaDigits(summaryStats.completedChapters)}টি • বাকি ${toBanglaDigits(remainingChapters)}টি অধ্যায়"
                            )
                        }
                    }
                }

                // 1. Today's Action Plan ("আজ কী কী করতে হবে")
                item {
                    DailyGuidanceCard(
                        guidance = dailyGuidance,
                        targetDays = targetDays,
                        isAiAvailable = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
                        providerLabel = apiKeyStatus.activeProviderLabel,
                        dailyAiInsightState = dailyAiInsightState,
                        onSelectIntensity = { viewModel.setDailyIntensity(it) },
                        onOpenTargetDays = { showTargetDaysDialog = true },
                        onClearTargetDays = { viewModel.setTargetDays(null) },
                        onOpenChapter = onOpenChapter,
                        onRequestAiInsight = { viewModel.requestDailyAiInsight() },
                        onDismissAiInsight = { viewModel.dismissDailyAiInsight() },
                        onOpenApiKeySettings = onOpenApiKeySettings
                    )
                }

                // 2. My Problems / Focus Areas ("আমার সমস্যাসমূহ")
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                text = "${toBanglaDigits(focusProblems.size)}টি মনোযোগ প্রয়োজন",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (focusProblems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.CheckCircle,
                            title = "দারুণ! কোনো আটকে থাকা সমস্যা নেই",
                            subtitle = "আপনার অধ্যায়গুলোতে টপিক ও যাচাই সুন্দরভাবে সাজানো আছে। আজকের করণীয় তালিকা অনুযায়ী এগিয়ে যান।"
                        )
                    }
                } else {
                    items(focusProblems, key = { it.id }) { problem ->
                        FocusProblemCard(
                            item = problem,
                            onClick = { onOpenChapter(problem.chapterId) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showTargetDaysDialog) {
        TargetDaysDialog(
            currentTargetDays = targetDays,
            remainingChaptersCount = remainingChapters,
            onDismiss = { showTargetDaysDialog = false },
            onSaveDays = { viewModel.setTargetDays(it) }
        )
    }
}

@Composable
private fun DailyGuidanceCard(
    guidance: DailyStudyGuidance,
    targetDays: Int?,
    isAiAvailable: Boolean,
    providerLabel: String,
    dailyAiInsightState: AiTaskState<String>,
    onSelectIntensity: (DailyIntensity) -> Unit,
    onOpenTargetDays: () -> Unit,
    onClearTargetDays: () -> Unit,
    onOpenChapter: (Long) -> Unit,
    onRequestAiInsight: () -> Unit,
    onDismissAiInsight: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "আজ কী কী করতে হবে",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Pace mode chips: either custom Target Days or DailyIntensity presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (targetDays != null) {
                    FilterChip(
                        selected = true,
                        onClick = onOpenTargetDays,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("${toBanglaDigits(targetDays)} দিনের লক্ষ্য") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = onClearTargetDays,
                        label = { Text("স্বাভাবিক মোড") }
                    )
                } else {
                    DailyIntensity.entries.forEach { level ->
                        FilterChip(
                            selected = guidance.intensity == level,
                            onClick = { onSelectIntensity(level) },
                            label = { Text(level.labelBn) }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = onOpenTargetDays,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("দিন সেট করুন") }
                    )
                }
            }

            Text(
                text = guidance.headlineBn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (guidance.summaryBn.isNotBlank()) {
                Text(
                    text = guidance.summaryBn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            guidance.recommendations.forEach { rec ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenChapter(rec.chapterId) }
                        .testTag("today_task_chapter_${rec.chapterId}"),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rec.subjectNameBn} (${rec.paperLabel})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (rec.isBookmarked) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = "বুকমার্ক করা",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "অধ্যায় ${toBanglaDigits(rec.chapterNumber)}: ${rec.chapterTitleBn}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (rec.pendingTopicTitles.isNotEmpty()) {
                            Text(
                                text = "আজকের টপিক: ${rec.pendingTopicTitles.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TaskAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = rec.reasonBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isAiAvailable) {
                    OutlinedButton(
                        onClick = onRequestAiInsight,
                        modifier = Modifier.testTag("daily_ai_insight_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("$providerLabel AI পরামর্শ দেখুন")
                    }
                } else {
                    TextButton(onClick = onOpenApiKeySettings) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI পরামর্শের জন্য API কী সেট করুন")
                    }
                }
            }

            AnimatedVisibility(visible = dailyAiInsightState !is AiTaskState.Idle) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI-প্রস্তাবিত পড়ার পরামর্শ (অযাচাইকৃত)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = onDismissAiInsight,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(16.dp))
                            }
                        }
                        when (dailyAiInsightState) {
                            is AiTaskState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("পরামর্শ তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AiTaskState.Success -> {
                                Text(
                                    text = dailyAiInsightState.data,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            is AiTaskState.Error -> {
                                Text(
                                    text = dailyAiInsightState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            AiTaskState.Idle -> Unit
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("problem_card_${item.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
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
                        text = "${item.subjectNameBn} (${item.paperLabel})",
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
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "অধ্যায় খুলুন",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
