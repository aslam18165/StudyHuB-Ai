package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatAlignJustify
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiTaskState
import com.example.domain.DailyIntensity
import com.example.domain.TextMergeMode
import com.example.domain.ThemeMode
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AuthErrorBanner
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyGroupedHairlineDivider
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsThemeAndPaceCard(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenGoalDialog: () -> Unit,
) {
    StudyGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Text(
                text = "দ্রুত থিম ও প্রস্তুতির লক্ষ্য",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "থিম মোড",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        SettingsOptionPill(
                            label = mode.labelBn,
                            selected = uiState.preferences.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_mode_${mode.name}"),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "দৈনিক গতি",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DailyIntensity.entries.forEach { intensity ->
                        val shortName = when (intensity) {
                            DailyIntensity.LIGHT -> "হালকা"
                            DailyIntensity.BALANCED -> "সাধারণ"
                            DailyIntensity.INTENSIVE -> "দ্রুত"
                        }
                        val pillLabel = "$shortName (${GuidanceEngine.toBanglaDigits(intensity.chapterQuota)} অধ্যায়/দিন)"
                        SettingsOptionPill(
                            label = pillLabel,
                            selected = uiState.preferences.dailyIntensity == intensity,
                            onClick = { viewModel.setDailyIntensity(intensity) },
                            modifier = Modifier.testTag("settings_intensity_${intensity.name}"),
                        )
                    }
                }
            }

            StudyGroupedHairlineDivider(modifier = Modifier.padding(horizontal = 0.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .studyInteractiveSurface(
                        shape = RoundedCornerShape(16.dp),
                        onClick = onOpenGoalDialog,
                    )
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .testTag("settings_open_goal_dialog"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "প্রস্তুতির সময়সীমা ও লক্ষ্য",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = uiState.dailyStudyGuidance.dailyPaceNoteBn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "লক্ষ্য সম্পাদনা করুন",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsAiSyncAndMergeCard(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    context: Context,
    onOpenTroubleshooting: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    StudyGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Text(
                text = "AI, টেক্সট মার্জ ও সিঙ্ক",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "অনলাইন Gemini AI মোড",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "লগইন ছাড়াই AI খসড়া, কুইজ ও কৌশল",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = !uiState.preferences.preferOfflineMode,
                    onCheckedChange = { checked -> viewModel.setOnlineMode(checked, context) },
                    modifier = Modifier.testTag("settings_online_switch"),
                )
            }

            StudyGroupedHairlineDivider(modifier = Modifier.padding(horizontal = 0.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column {
                        Text(
                            text = "১০০% অফলাইন মোড",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "কোনো নেটওয়ার্ক ছাড়াই শুধু লোকাল স্টাডি",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = uiState.preferences.preferOfflineMode,
                    onCheckedChange = { checked -> viewModel.setOfflineMode(checked) },
                    modifier = Modifier.testTag("settings_offline_switch"),
                )
            }

            StudyGroupedHairlineDivider(modifier = Modifier.padding(horizontal = 0.dp))

            val activeMergeMode = uiState.preferences.textMergeMode
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    ) {
                        Icon(Icons.Outlined.FormatAlignJustify, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "প্রফেশনাল টেক্সট মার্জ",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (activeMergeMode.isEnabled) {
                                    "সক্রিয়: ${activeMergeMode.labelBn} (${activeMergeMode.shortTagBn})"
                                } else {
                                    "পড়ার আরামদায়ক লেআউট মোড বেছে নিন"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                    }
                    Switch(
                        checked = activeMergeMode.isEnabled,
                        onCheckedChange = { viewModel.setProfessionalTextMergeEnabled(it) },
                        modifier = Modifier.testTag("settings_text_merge_switch"),
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextMergeMode.activeModes.forEach { mode ->
                        val selected = activeMergeMode == mode
                        val modeIcon = when (mode) {
                            TextMergeMode.COMPACT -> Icons.Outlined.Compress
                            TextMergeMode.READER_FOCUS -> Icons.Outlined.AutoStories
                            TextMergeMode.ACADEMIC -> Icons.Outlined.School
                            TextMergeMode.OFF -> Icons.Outlined.FormatAlignJustify
                        }
                        Surface(
                            onClick = { viewModel.setTextMergeMode(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                studyCardContainerColor(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = if (selected) {
                                null
                            } else {
                                BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("text_merge_mode_${mode.name}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = mode.labelBn,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    ),
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AuthErrorBanner(
                errorMessage = uiState.authError,
                onDismiss = { viewModel.clearAuthError() },
            )
            if (!uiState.aiModeStatus.isSignedIn) {
                OutlinedButton(
                    enabled = !uiState.authActionBusy,
                    onClick = { viewModel.signInWithGoogle(context) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_google_signin_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.authActionBusy) "সাইন-ইন হচ্ছে..." else "ব্যাকআপ/অ্যাকাউন্টের জন্য Google সাইন-ইন (ঐচ্ছিক)")
                }
            }
            TextButton(
                onClick = onOpenTroubleshooting,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("settings_signin_troubleshooting_button"),
            ) {
                Icon(Icons.Outlined.BuildCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("লগইন সমস্যা সমাধান (SHA-1 ও Play Services)")
            }
        }
    }
}

@Composable
internal fun SettingsBackupAndResetCard(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    context: Context,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportNotesTxt: () -> Unit,
    onRequestReset: () -> Unit,
) {
    StudyGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Backup,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = "ফোনে লোকাল ব্যাকআপ, এক্সপোর্ট ও রিসেট",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Google লগইন ছাড়াই বিষয়, নোট, কুইজ, দৈনিক লক্ষ্য ও সেটিংস JSON ফাইলে সংরক্ষণ ও রিস্টোর করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (uiState.backupFeedbackState !is AiTaskState.Idle) {
                val fb = uiState.backupFeedbackState
                val isError = fb is AiTaskState.Error
                val isLoading = fb is AiTaskState.Loading
                val msg = when (fb) {
                    is AiTaskState.Loading -> "ব্যাকআপ প্রক্রিয়া চলছে..."
                    is AiTaskState.Success -> fb.data
                    is AiTaskState.Error -> fb.message
                    AiTaskState.Idle -> ""
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isError -> MaterialTheme.colorScheme.errorContainer
                        isLoading -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_inline_feedback_banner"),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                isError -> MaterialTheme.colorScheme.error
                                isLoading -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (!isLoading) {
                            TextButton(onClick = { viewModel.clearBackupFeedback() }) {
                                Text("ঠিক আছে")
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("export_json_backup_button"),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("JSON ব্যাকআপ")
                }
                OutlinedButton(
                    onClick = onImportJson,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("import_json_backup_button"),
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("রিস্টোর করুন")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onExportNotesTxt,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নোট .txt")
                }
                OutlinedButton(
                    onClick = {
                        val text = viewModel.exportNotesText()
                        copyToClipboard(context, text)
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(send, "নোট শেয়ার করুন"))
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("শেয়ার/কপি")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val text = viewModel.exportNotesText()
                        copyToClipboard(context, text)
                        viewModel.notifyBackupSuccess("সকল নোট ক্লিপবোর্ডে কপি করা হয়েছে।")
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নোট কপি")
                }
                OutlinedButton(
                    onClick = { viewModel.refreshApp(showFeedback = true) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("রিফ্রেশ")
                }
            }
            Button(
                onClick = onRequestReset,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .pressScaleFeedback()
                    .testTag("reset_starter_curriculum_button"),
            ) {
                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("প্রাথমিক কারিকুলাম রিসেট করুন")
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(ClipboardManager::class.java)
    manager?.setPrimaryClip(ClipData.newPlainText("StudyHub Notes", text))
}

@Composable
private fun SettingsOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            studyCardContainerColor(MaterialTheme.colorScheme.surface.copy(alpha = 0.82f))
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = if (selected) {
            null
        } else {
            BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f))
        },
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .pressScaleFeedback(),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
