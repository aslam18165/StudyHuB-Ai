package com.example.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GuidanceEngine
import com.example.domain.ChapterPriority
import com.example.domain.StudyStreakSummary
import com.example.domain.SubjectWithStats
import com.example.domain.ThemeMode
import com.example.domain.VerificationStatus
import com.example.ui.navigation.StudyRoutes
import com.example.ui.navigation.TopTabKey
import com.example.ui.theme.LocalStudySemanticColors

@Composable
fun BackNavigationButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("back_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "পিছনে যান",
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun AuthErrorBanner(
    errorMessage: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (errorMessage.isNullOrBlank()) return
    var showTroubleshooting by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auth_error_banner"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "ত্রুটি বার্তা বন্ধ করুন",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            TextButton(
                onClick = { showTroubleshooting = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("auth_error_troubleshooting_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.BuildCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "সমস্যা সমাধান ও SHA-1 গাইড দেখুন",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }

    SignInTroubleshootingDialog(
        open = showTroubleshooting,
        onDismiss = { showTroubleshooting = false },
        lastErrorMessage = errorMessage,
    )
}

@Composable
fun InfoIconButton(
    onClick: () -> Unit,
    label: String = "বিস্তারিত তথ্য",
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("info_button"),
    ) {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun ThemeCycleButton(
    themeMode: ThemeMode,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Filled.Contrast
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
    }
    IconButton(
        onClick = onCycle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("theme_toggle_button"),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "থিম পরিবর্তন (${themeMode.labelBn})",
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun AppRefreshButton(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onRefresh,
        enabled = !isRefreshing,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("app_refresh_button"),
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "অ্যাপ রিফ্রেশ করুন",
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun VerificationBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalStudySemanticColors.current
    val (label, bg, fg, icon) = when (status) {
        VerificationStatus.USER_VERIFIED -> Quad(
            "যাচাইকৃত",
            semantic.verifiedBg,
            semantic.verifiedFg,
            Icons.Filled.Verified,
        )
        VerificationStatus.AI_APPROVED -> Quad(
            "AI অনুমোদিত (অযাচাইকৃত)",
            semantic.aiBg,
            semantic.aiFg,
            Icons.Filled.AutoAwesome,
        )
        VerificationStatus.STARTER_UNVERIFIED -> Quad(
            "প্রাথমিক নমুনা (অযাচাইকৃত)",
            semantic.unverifiedBg,
            semantic.unverifiedFg,
            Icons.Filled.Info,
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun PaperBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun ModeStatusPill(
    isAiReady: Boolean,
    preferOffline: Boolean,
    isSignedIn: Boolean = true,
    providerLabel: String = "Gemini AI",
    modifier: Modifier = Modifier,
) {
    val active = !preferOffline && isAiReady
    val needsSetup = !preferOffline && !isAiReady
    val bg = when {
        active -> MaterialTheme.colorScheme.primaryContainer
        needsSetup -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        needsSetup -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when {
        active -> Icons.Filled.AutoAwesome
        needsSetup -> Icons.Filled.Settings
        else -> Icons.Filled.CloudOff
    }
    val text = when {
        active -> "$providerLabel প্রস্তুত"
        needsSetup -> "AI সেটআপ"
        else -> "অফলাইন"
    }

    Surface(
        color = bg,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LabeledProgressBar(
    progress: Float,
    percent: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "labeled_progress",
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${GuidanceEngine.toBanglaDigits(percent)}%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(20.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                    .border(
                        0.85.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        RoundedCornerShape(16.dp),
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun ChapterPriorityBadge(
    priorityLevel: ChapterPriority,
    modifier: Modifier = Modifier,
) {
    if (priorityLevel == ChapterPriority.NORMAL) return
    val isBoard = priorityLevel == ChapterPriority.BOARD_FOCUS
    val bg = if (isBoard) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer
    val fg = if (isBoard) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val icon = if (isBoard) Icons.Filled.Flag else Icons.Filled.Star

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text(
                text = priorityLevel.labelBn,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg,
            )
        }
    }
}

@Composable
fun ChapterPrioritySelectorRow(
    selectedPriority: ChapterPriority,
    onSelect: (ChapterPriority) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "গুরুত্ব ও অগ্রাধিকার ট্যাগ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ChapterPriority.entries.forEach { level ->
                val selected = selectedPriority == level
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(level) }
                        .testTag("priority_chip_${level.name}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        if (level == ChapterPriority.BOARD_FOCUS) {
                            Icon(
                                Icons.Filled.Flag,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        } else if (level == ChapterPriority.IMPORTANT) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = level.labelBn,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectProgressRingCard(
    item: SubjectWithStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val clamped = item.progressFraction.coerceIn(0f, 1f)
    val animatedRingProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "ring_progress_${item.subject.id}",
    )

    Card(
        onClick = onClick,
        colors = studyCardColors(),
        border = studyCardBorder(),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .width(140.dp)
            .studyCardGlow(16.dp)
            .testTag("home_ring_subject_${item.subject.id}"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(62.dp),
            ) {
                Canvas(modifier = Modifier.size(62.dp)) {
                    val strokePx = 6.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                    if (animatedRingProgress > 0f) {
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedRingProgress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                }
                Text(
                    text = "${GuidanceEngine.toBanglaDigits(item.progressPercent)}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = primaryColor,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = item.subject.nameBn,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(34.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${item.subject.paperLabel} • ${GuidanceEngine.toBanglaDigits(item.completedChapters)}/${GuidanceEngine.toBanglaDigits(item.totalChapters)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun WeeklyStreakStripCard(
    streak: StudyStreakSummary,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Card(
        onClick = { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = studyCardColors(),
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(16.dp)
            .testTag("weekly_streak_card"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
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
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "স্টাডি ধারাবাহিকতা",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "গত ৭ দিনে সক্রিয়: ${GuidanceEngine.toBanglaDigits(streak.activeThisWeekCount)} দিন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${GuidanceEngine.toBanglaDigits(streak.currentStreakDays)} দিন স্ট্রিক",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    val streakChevronRotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "streak_chevron",
                    )
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = streakChevronRotation },
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(
                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                ),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (streak.weekDays.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            streak.weekDays.forEach { day ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = day.dayShortBn,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (day.isToday) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    val circleBg = when {
                                        day.isActive -> MaterialTheme.colorScheme.primary
                                        day.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    val circleBorder = when {
                                        day.isActive || day.isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(circleBg)
                                            .border(1.dp, circleBorder, CircleShape),
                                    ) {
                                        if (day.isActive) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "${day.dayShortBn} সক্রিয়",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = if (streak.currentStreakDays > 0) {
                            "দারুণ! প্রতিদিন অন্তত ১টি অধ্যায়, টপিক বা কুইজ অনুশীলন করলে আপনার ধারাবাহিকতা বজায় থাকবে।"
                        } else {
                            "আজকের যেকোনো একটি অধ্যায় বা কুইজ অনুশীলন করে আপনার স্টাডি স্ট্রিক শুরু করুন।"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    badgeText: String? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    isExpanded: Boolean? = null,
    onToggleExpand: (() -> Unit)? = null,
    expandTestTag: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onToggleExpand != null) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleExpand() }
                } else {
                    Modifier
                }
            )
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(
                        0.85.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        RoundedCornerShape(9.dp),
                    ),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!badgeText.isNullOrBlank() && actionLabel != null && onActionClick != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            if (!badgeText.isNullOrBlank() && (actionLabel == null || onActionClick == null)) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (actionLabel != null && onActionClick != null) {
                TextButton(
                    onClick = onActionClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = (if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
                        .minimumInteractiveComponentSize(),
                ) {
                    if (actionIcon != null) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
            if (isExpanded != null && onToggleExpand != null) {
                val sectionChevronRotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    label = "section_chevron",
                )
                IconButton(
                    onClick = onToggleExpand,
                    modifier = (if (expandTestTag != null) Modifier.testTag(expandTestTag) else Modifier)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = if (isExpanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = sectionChevronRotation },
                    )
                }
            }
        }
    }
}

@Composable
fun SubjectAnalyticsCard(
    subjectsWithStats: List<SubjectWithStats>,
    boardFocusCompleted: Int,
    boardFocusTotal: Int,
    flashcardsMastered: Int,
    flashcardsTotal: Int,
    revisionQueueCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = studyCardContainerColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = studyCardBorder(),
        modifier = modifier
            .fillMaxWidth()
            .studyCardGlow(24.dp)
            .testTag("subject_analytics_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "বিষয়ভিত্তিক অগ্রগতি চার্ট ও বিশ্লেষণ",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsMiniStatTile(
                    value = "${GuidanceEngine.toBanglaDigits(boardFocusCompleted)}/${GuidanceEngine.toBanglaDigits(boardFocusTotal)}",
                    label = "বোর্ড ফোকাস",
                    modifier = Modifier.weight(1f),
                )
                AnalyticsMiniStatTile(
                    value = "${GuidanceEngine.toBanglaDigits(flashcardsMastered)}/${GuidanceEngine.toBanglaDigits(flashcardsTotal)}",
                    label = "কার্ড আয়ত্ত",
                    modifier = Modifier.weight(1f),
                )
                AnalyticsMiniStatTile(
                    value = "${GuidanceEngine.toBanglaDigits(revisionQueueCount)}টি",
                    label = "রিভিশন বাকি",
                    modifier = Modifier.weight(1f),
                )
            }

            if (subjectsWithStats.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    subjectsWithStats.take(8).forEachIndexed { idx, stat ->
                        val usePrimary = idx % 2 == 0
                        val barColor = if (usePrimary) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${stat.subject.nameBn} (${stat.subject.paperLabel})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${GuidanceEngine.toBanglaDigits(stat.progressPercent)}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = barColor,
                                )
                            }
                            val animatedFraction by animateFloatAsState(
                                targetValue = stat.progressFraction.coerceIn(0f, 1f),
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                                label = "analytics_bar_${stat.subject.id}",
                            )
                            LinearProgressIndicator(
                                progress = { animatedFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(CircleShape),
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsMiniStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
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

private data class NavTabMeta(
    val tab: TopTabKey,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_NAV_ITEMS = listOf(
    NavTabMeta(TopTabKey.HOME, "হোম", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTabMeta(TopTabKey.REVISION, "রিভিশন", Icons.Filled.History, Icons.Filled.History, "nav_revision"),
    NavTabMeta(TopTabKey.STUDY_MATERIALS, "সংগ্রহ", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_materials"),
    NavTabMeta(TopTabKey.MORE_MENU, "মেনু", Icons.Filled.Close, Icons.Filled.Menu, "nav_menu"),
)

@Composable
fun FloatingCapsuleNavigationBar(
    currentTab: TopTabKey,
    isMenuOpen: Boolean,
    onSelectTab: (TopTabKey) -> Unit,
    onToggleMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = studyCardContainerColor(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 2.dp,
            shadowElevation = 6.dp,
            border = studyCardBorder(),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("floating_capsule_nav_bar"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Dedicated decorative frost sheen strictly behind nav controls (never blurs icons/text)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .selectiveFrostBackdrop(radiusDp = 12.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.26f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                TOP_NAV_ITEMS.forEach { item ->
                    val isMenuItem = item.tab == TopTabKey.MORE_MENU
                    val selected = if (isMenuItem) {
                        isMenuOpen || currentTab == TopTabKey.MORE_MENU
                    } else {
                        !isMenuOpen && currentTab == item.tab
                    }
                    val targetBg = when {
                        isMenuItem && isMenuOpen -> MaterialTheme.colorScheme.primary
                        selected -> MaterialTheme.colorScheme.primaryContainer
                        else -> Color.Transparent
                    }
                    val targetFg = when {
                        isMenuItem && isMenuOpen -> MaterialTheme.colorScheme.onPrimary
                        selected -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val bg by animateColorAsState(targetValue = targetBg, animationSpec = tween(180), label = "nav_bg_${item.tab.name}")
                    val fg by animateColorAsState(targetValue = targetFg, animationSpec = tween(180), label = "nav_fg_${item.tab.name}")
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.10f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "nav_scale_${item.tab.name}",
                    )

                    val iconVector = if (isMenuItem) {
                        if (isMenuOpen) Icons.Filled.Close else Icons.Filled.Menu
                    } else {
                        if (selected) item.selectedIcon else item.unselectedIcon
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isMenuItem) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(20.dp))
                                .background(bg)
                                .clickable {
                                    if (isMenuItem) onToggleMenu() else onSelectTab(item.tab)
                                }
                                .padding(vertical = 7.dp, horizontal = 4.dp)
                                .testTag(item.testTag),
                        ) {
                            if (isMenuItem) {
                                AnimatedContent(
                                    targetState = isMenuOpen,
                                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                                    label = "menu_icon_toggle",
                                ) { open ->
                                    Icon(
                                        imageVector = if (open) Icons.Filled.Close else Icons.Filled.Menu,
                                        contentDescription = item.labelBn,
                                        tint = fg,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            },
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = item.labelBn,
                                    tint = fg,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                            }
                            Text(
                                text = item.labelBn,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = fg,
                                maxLines = 1,
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

private data class FloatingMenuOptionMeta(
    val route: String,
    val labelBn: String,
    val subtitleBn: String,
    val icon: ImageVector,
    val testTag: String,
)

@Composable
fun RightFloatingMenuBar(
    visible: Boolean,
    currentRoute: String?,
    onDismiss: () -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenMySubjects: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        FloatingMenuOptionMeta(
            route = StudyRoutes.SUBJECTS,
            labelBn = "বিষয়সমূহ",
            subtitleBn = "সকল বই ও অধ্যায়",
            icon = Icons.Filled.MenuBook,
            testTag = "floating_menu_subjects",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.MY_SUBJECTS,
            labelBn = "আমার বিষয়",
            subtitleBn = "বুকমার্ক ও নোটসমূহ",
            icon = Icons.Filled.Bookmarks,
            testTag = "floating_menu_my_subjects",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.AI_SETTINGS,
            labelBn = "AI মোড ও Key",
            subtitleBn = "ইঞ্জিন ও মডেল নিয়ন্ত্রণ",
            icon = Icons.Filled.AutoAwesome,
            testTag = "floating_menu_ai_settings",
        ),
        FloatingMenuOptionMeta(
            route = StudyRoutes.SETTINGS,
            labelBn = "সেটিংস",
            subtitleBn = "থিম, ব্যাকআপ ও লক্ষ্য",
            icon = Icons.Filled.Settings,
            testTag = "floating_menu_settings",
        ),
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onDismiss,
                    )
                    .testTag("right_floating_menu_scrim"),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(1f, 1f),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                targetScale = 0.93f,
                transformOrigin = TransformOrigin(1f, 1f),
                animationSpec = tween(130),
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 92.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = studyCardContainerColor(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                border = studyCardBorder(),
                modifier = Modifier
                    .widthIn(min = 204.dp, max = 236.dp)
                    .testTag("right_floating_menu_bar"),
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .selectiveFrostBackdrop(radiusDp = 12.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(8.dp),
                    ) {
                    Text(
                        text = "অতিরিক্ত মেনু",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    options.forEach { option ->
                        val active = currentRoute == option.route
                        val itemBg = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                        val itemFg = if (active) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val subFg = if (active) {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .background(itemBg)
                                .clickable {
                                    onDismiss()
                                    when (option.route) {
                                        StudyRoutes.SUBJECTS -> onOpenSubjects()
                                        StudyRoutes.MY_SUBJECTS -> onOpenMySubjects()
                                        StudyRoutes.AI_SETTINGS -> onOpenAiSettings()
                                        StudyRoutes.SETTINGS -> onOpenSettings()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag(option.testTag),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (active) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        }
                                    ),
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.labelBn,
                                    tint = if (active) MaterialTheme.colorScheme.primary else itemFg,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.labelBn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                    color = itemFg,
                                    maxLines = 1,
                                )
                                Text(
                                    text = option.subtitleBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subFg,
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
fun StudyNavRail(
    currentTab: TopTabKey,
    currentRoute: String?,
    onSelectTab: (TopTabKey) -> Unit,
    onOpenSubjects: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        NavigationRail(
            containerColor = studyCardContainerColor(MaterialTheme.colorScheme.surface),
            header = {
                Image(
                    painter = painterResource(id = R.drawable.studyhub_logo),
                    contentDescription = "StudyHub লোগো",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.85.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                )
            },
        ) {
        NavigationRailItem(
            selected = currentTab == TopTabKey.HOME,
            onClick = { onSelectTab(TopTabKey.HOME) },
            icon = {
                Icon(
                    imageVector = if (currentTab == TopTabKey.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                    contentDescription = "হোম",
                )
            },
            label = { Text("হোম") },
            modifier = Modifier.testTag("rail_nav_home"),
        )
        NavigationRailItem(
            selected = currentTab == TopTabKey.REVISION,
            onClick = { onSelectTab(TopTabKey.REVISION) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = "রিভিশন",
                )
            },
            label = { Text("রিভিশন") },
            modifier = Modifier.testTag("rail_nav_revision"),
        )
        NavigationRailItem(
            selected = currentTab == TopTabKey.STUDY_MATERIALS,
            onClick = { onSelectTab(TopTabKey.STUDY_MATERIALS) },
            icon = {
                Icon(
                    imageVector = if (currentTab == TopTabKey.STUDY_MATERIALS) Icons.Filled.Layers else Icons.Outlined.Layers,
                    contentDescription = "সংগ্রহ",
                )
            },
            label = { Text("সংগ্রহ") },
            modifier = Modifier.testTag("rail_nav_materials"),
        )
        NavigationRailItem(
            selected = currentRoute == StudyRoutes.SUBJECTS,
            onClick = onOpenSubjects,
            icon = {
                Icon(
                    imageVector = if (currentRoute == StudyRoutes.SUBJECTS) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                    contentDescription = "বিষয়",
                )
            },
            label = { Text("বিষয়") },
            modifier = Modifier.testTag("rail_nav_subjects"),
        )
        NavigationRailItem(
            selected = currentRoute == StudyRoutes.SETTINGS,
            onClick = onOpenSettings,
            icon = {
                Icon(
                    imageVector = if (currentRoute == StudyRoutes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                    contentDescription = "সেটিংস",
                )
            },
            label = { Text("সেটিংস") },
            modifier = Modifier.testTag("rail_nav_settings"),
        )
        }
        VerticalDivider(
            thickness = 0.85.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        )
    }
}
