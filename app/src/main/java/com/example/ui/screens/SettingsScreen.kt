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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyIntensity
import com.example.data.local.ThemeMode
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.TargetDaysDialog
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: StudyHubViewModel,
    onOpenMySubjects: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val dailyGuidance by viewModel.dailyStudyGuidance.collectAsStateWithLifecycle()
    val targetDays by viewModel.targetDays.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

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
                            text = "সেটিংস ও নিয়ন্ত্রণ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "সিলেবাস লক্ষ্য, সাবজেক্ট কন্ট্রোল ও API কী",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Target Days Goal Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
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
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "সিলেবাস শেষ করার লক্ষ্য (দিন)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = if (targetDays != null) {
                                    "নির্ধারিত সময়সীমা: ${toBanglaDigits(targetDays!!)} দিন। ${dailyGuidance.dailyPaceNoteBn}"
                                } else {
                                    "বর্তমানে ম্যানুয়াল দিন নির্ধারণ করা নেই (${dailyGuidance.intensity.labelBn} চালু)। আপনি চাইলে নির্দিষ্ট দিনে পুরো সিলেবাস শেষ করার লক্ষ্য সেট করতে পারেন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (targetDays == null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DailyIntensity.entries.forEach { level ->
                                        FilterChip(
                                            selected = dailyGuidance.intensity == level,
                                            onClick = { viewModel.setDailyIntensity(level) },
                                            label = { Text(level.labelBn) }
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showTargetDaysDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_target_days_button")
                            ) {
                                Text(
                                    if (targetDays != null) "দিন পরিবর্তন বা স্বাভাবিক মোডে ফিরুন"
                                    else "ম্যানুয়ালি দিন নির্ধারণ করুন"
                                )
                            }
                        }
                    }
                }

                // 2. Subject Control & Syllabus
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "সাবজেক্ট কন্ট্রোল ও সিলেবাস",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column {
                                SettingsActionRow(
                                    icon = Icons.Filled.Tune,
                                    title = "আমার বিষয় তালিকা (যোগ / বাদ)",
                                    subtitle = "${toBanglaDigits(summaryStats.totalSubjects)}টি বিষয় সক্রিয় • যেগুলো সিলেবাসে নেই তা বাদ দিন",
                                    onClick = onOpenMySubjects,
                                    modifier = Modifier.testTag("settings_my_subjects_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                SettingsActionRow(
                                    icon = Icons.AutoMirrored.Filled.ListAlt,
                                    title = "বিস্তারিত সিলেবাস ও NCTB যাচাই",
                                    subtitle = "যাচাইকৃত: ${toBanglaDigits(summaryStats.verifiedItemsCount)} • বাকি: ${toBanglaDigits(summaryStats.unverifiedItemsCount)}",
                                    onClick = onOpenSyllabus,
                                    modifier = Modifier.testTag("settings_syllabus_row")
                                )
                            }
                        }
                    }
                }

                // 3. API Key & AI Settings (OpenAI + Gemini)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "API কী ও AI সহায়তা (OpenAI / Gemini)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column {
                                SettingsActionRow(
                                    icon = Icons.Filled.Key,
                                    title = "API কী সেটিংস ও সংযোগ পরীক্ষা",
                                    subtitle = if (apiKeyStatus.isSaved) {
                                        "${apiKeyStatus.activeProviderLabel} • ${apiKeyStatus.maskedPreview}"
                                    } else {
                                        "OpenAI (sk-...) বা Google Gemini (AIza...) কী সেট করুন"
                                    },
                                    onClick = onOpenApiKeySettings,
                                    modifier = Modifier.testTag("settings_api_key_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "সম্পূর্ণ অফলাইন মোড",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "চালু থাকলে কোনো AI নেটওয়ার্ক কল হবে না",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = apiKeyStatus.preferOfflineMode,
                                        onCheckedChange = { viewModel.setPreferOfflineMode(it) },
                                        modifier = Modifier.testTag("settings_offline_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Theme & Offline Assurance
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "থিম ও অ্যাপ তথ্য",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "ডিসপ্লে থিম",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThemeMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = themeMode == mode,
                                            onClick = { viewModel.setThemeMode(mode) },
                                            label = { Text(mode.labelBn) },
                                            modifier = Modifier.testTag("theme_chip_${mode.name}")
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "StudyHub অফলাইন-প্রথম: আপনার সকল বিষয়, অধ্যায়, টপিক ও নোট লোকাল SQLite-এ সংরক্ষিত থাকে। কোনো ক্লাউড সিঙ্ক বা টাইমার/কাউন্টডাউন নেই।",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
