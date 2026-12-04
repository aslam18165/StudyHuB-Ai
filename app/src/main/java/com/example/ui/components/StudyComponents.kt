package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ThemeMode
import com.example.data.local.VerificationStatus
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.theme.AiDraftBlueBgDark
import com.example.ui.theme.AiDraftBlueBgLight
import com.example.ui.theme.AiDraftBlueDark
import com.example.ui.theme.AiDraftBlueLight
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.UnverifiedAmberBgDark
import com.example.ui.theme.UnverifiedAmberBgLight
import com.example.ui.theme.UnverifiedAmberDark
import com.example.ui.theme.UnverifiedAmberLight
import com.example.ui.theme.VerifiedGreenBgDark
import com.example.ui.theme.VerifiedGreenBgLight
import com.example.ui.theme.VerifiedGreenDark
import com.example.ui.theme.VerifiedGreenLight

@Composable
fun BackNavigationButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("back_button")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "পিছনে যান"
        )
    }
}

@Composable
fun ThemeCycleButton(
    themeMode: ThemeMode,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Filled.Brightness4
        ThemeMode.LIGHT -> Icons.Filled.LightMode
        ThemeMode.DARK -> Icons.Filled.DarkMode
    }
    IconButton(
        onClick = onCycle,
        modifier = modifier.testTag("theme_toggle_button")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "থিম পরিবর্তন (${themeMode.labelBn})"
        )
    }
}

@Composable
fun VerificationBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val (label, bgColor, fgColor, icon) = when (status) {
        VerificationStatus.USER_VERIFIED -> Quad(
            "যাচাইকৃত",
            if (isDark) VerifiedGreenBgDark else VerifiedGreenBgLight,
            if (isDark) VerifiedGreenDark else VerifiedGreenLight,
            Icons.Filled.Verified
        )
        VerificationStatus.AI_APPROVED -> Quad(
            "AI অনুমোদিত (অযাচাইকৃত)",
            if (isDark) AiDraftBlueBgDark else AiDraftBlueBgLight,
            if (isDark) AiDraftBlueDark else AiDraftBlueLight,
            Icons.Filled.AutoAwesome
        )
        else -> Quad(
            "প্রাথমিক নমুনা (অযাচাইকৃত)",
            if (isDark) UnverifiedAmberBgDark else UnverifiedAmberBgLight,
            if (isDark) UnverifiedAmberDark else UnverifiedAmberLight,
            Icons.Filled.Info
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PaperBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ModeStatusPill(
    isAiReady: Boolean,
    preferOffline: Boolean,
    providerLabel: String = "AI",
    modifier: Modifier = Modifier
) {
    val (label, icon, containerColor, contentColor) = when {
        preferOffline -> Quad(
            "অফলাইন মোড",
            Icons.Outlined.CloudOff,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        isAiReady -> Quad(
            "$providerLabel প্রস্তুত",
            Icons.Filled.AutoAwesome,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        else -> Quad(
            "অফলাইন মোড",
            Icons.Outlined.CloudOff,
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
fun LabeledProgressBar(
    progress: Float,
    percent: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${toBanglaDigits(percent)}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            strokeCap = StrokeCap.Round,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AddSubjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, paper: String, category: String, code: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var paper by remember { mutableStateOf("১ম পত্র") }
    var category by remember { mutableStateOf("ব্যবসায় শিক্ষা") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন বিষয় যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("বিষয়ের নাম (যেমন: অর্থনীতি)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_subject_name_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("১ম পত্র", "২য় পত্র", "আবশ্যিক").forEach { option ->
                        FilterChip(
                            selected = paper == option,
                            onClick = { paper = option },
                            label = { Text(option) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ব্যবসায় শিক্ষা", "আবশ্যিক").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("বিষয় কোড (ঐচ্ছিক, যেমন: ১০৯)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), paper, category, code.trim().ifBlank { "কাস্টম" })
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_subject_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

@Composable
fun TargetDaysDialog(
    currentTargetDays: Int?,
    remainingChaptersCount: Int,
    onDismiss: () -> Unit,
    onSaveDays: (Int?) -> Unit
) {
    var daysText by remember(currentTargetDays) {
        mutableStateOf(currentTargetDays?.toString() ?: "30")
    }
    val parsedDays = daysText.toIntOrNull()?.takeIf { it in 1..730 }
    val presets = listOf(15, 30, 45, 60, 90)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("সিলেবাস শেষ করার সময়সীমা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "কত দিনের মধ্যে বাকি ${toBanglaDigits(remainingChaptersCount)}টি অধ্যায় শেষ করতে চান? সেই অনুযায়ী প্রতিদিন কতটি অধ্যায় পড়তে হবে তা স্বয়ংক্রিয়ভাবে হিসাব হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = parsedDays == preset,
                            onClick = { daysText = preset.toString() },
                            label = { Text("${toBanglaDigits(preset)} দিন") }
                        )
                    }
                }

                OutlinedTextField(
                    value = daysText,
                    onValueChange = { input ->
                        val normalized = input
                            .replace('০', '0').replace('১', '1').replace('২', '2')
                            .replace('৩', '3').replace('৪', '4').replace('৫', '5')
                            .replace('৬', '6').replace('৭', '7').replace('৮', '8')
                            .replace('৯', '9')
                            .filter { it.isDigit() }
                            .take(3)
                        daysText = normalized
                    },
                    label = { Text("মোট দিন সংখ্যা লিখুন (১ - ৭৩০)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_days_input")
                )

                if (parsedDays != null && remainingChaptersCount > 0) {
                    val dailyRate = kotlin.math.ceil(remainingChaptersCount / parsedDays.toDouble()).toInt().coerceAtLeast(1)
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "${toBanglaDigits(parsedDays)} দিনে শেষ করতে প্রতিদিন গড়ে ${toBanglaDigits(dailyRate)}টি অধ্যায় পড়া প্রয়োজন।",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedDays != null) {
                        onSaveDays(parsedDays)
                        onDismiss()
                    }
                },
                enabled = parsedDays != null,
                modifier = Modifier.testTag("save_target_days_button")
            ) {
                Text("লক্ষ্য সেট করুন")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentTargetDays != null) {
                    TextButton(
                        onClick = {
                            onSaveDays(null)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("clear_target_days_button")
                    ) {
                        Text("স্বাভাবিক মোড")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("বাতিল")
                }
            }
        }
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
