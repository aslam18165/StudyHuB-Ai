package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.AiTaskState
import com.example.domain.MaterialThemeStyle
import com.example.domain.TextMergeMode
import com.example.domain.ThemeColorPreset
import com.example.domain.ThemeMode
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.InfoIconButton
import com.example.ui.components.SelectableChoiceChip
import com.example.ui.components.SignInTroubleshootingDialog
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge
import com.example.ui.theme.swatchColorForPreset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenMySubjects: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onOpenUiCustomization: () -> Unit = {},
    bottomContentPadding: Dp = 96.dp,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showGoalDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showTroubleshootingDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri, context.contentResolver)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri, context.contentResolver)
        }
    }

    val exportNotesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportNotesToUri(uri, context.contentResolver)
        }
    }

    val remainingChapters = maxOf(0, uiState.summaryStats.totalChapters - uiState.summaryStats.completedChapters)
    val textMerge = LocalStudyTextMerge.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("settings_screen"),
    ) {
        item(key = "settings_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "সেটিংস ও ব্যাকআপ",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "থিম, AI ও অফলাইন মোড, লক্ষ্য এবং ব্যাকআপ নিয়ন্ত্রণ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                InfoIconButton(onClick = { showInfoDialog = true })
            }
        }

        if (uiState.backupFeedbackState is AiTaskState.Success || uiState.backupFeedbackState is AiTaskState.Error) {
            item(key = "settings_backup_banner", contentType = "feedback") {
                val isError = uiState.backupFeedbackState is AiTaskState.Error
                val msg = when (val fb = uiState.backupFeedbackState) {
                    is AiTaskState.Success -> fb.data
                    is AiTaskState.Error -> fb.message
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.clearBackupFeedback() }) {
                            Text("ঠিক আছে")
                        }
                    }
                }
            }
        }

        item(key = "settings_customize_ui_card", contentType = "customize_card") {
            val effects = uiState.preferences.uiEffects
            val activeFeatures = remember(effects) {
                buildList {
                    if (effects.cardTransparency > 0.01f) {
                        add("কার্ড স্বচ্ছতা ${(effects.cardTransparency * 100f).toInt()}%")
                    }
                    if (effects.edgeGlowEnabled) add("এজ গ্লো")
                    if (effects.gradientLightingEnabled) add("গ্র্যাডিয়েন্ট")
                    if (effects.glassmorphismEnabled) add("গ্লাস ব্লার")
                    if (effects.touchSpotlightEnabled) add("স্পটলাইট")
                }
            }
            Card(
                onClick = onOpenUiCustomization,
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(effects = effects),
                border = studyCardBorder(effects),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp)
                    .testTag("open_customize_ui_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "কাস্টোমাইজ UI",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = effects.preset.labelBn,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = if (activeFeatures.isEmpty()) {
                                "এজ গ্লো, গ্র্যাডিয়েন্ট লাইটিং, গ্লাস ও স্পটলাইট সাজান"
                            } else {
                                "সক্রিয়: ${activeFeatures.joinToString(" • ")}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "কাস্টোমাইজ UI খুলুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "settings_theme_and_text", contentType = "theme_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "থিম, Material 3 ও টেক্সট লেআউট",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEach { mode ->
                            SelectableChoiceChip(
                                label = mode.labelBn,
                                selected = uiState.preferences.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.name}"),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Material 3 থিম স্টাইল",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MaterialThemeStyle.entries.forEach { style ->
                                val selected = uiState.preferences.materialThemeStyle == style
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 0.85.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.setMaterialThemeStyle(style) }
                                        .testTag("material_style_${style.name}"),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(1.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = style.labelBn,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = style.subtitleBn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ThemeColorPreset.entries.forEach { preset ->
                            val selected = uiState.preferences.themeColorPreset == preset
                            val swatch = swatchColorForPreset(preset)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                border = BorderStroke(
                                    width = if (selected) 1.4.dp else 0.85.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setThemeColorPreset(preset) }
                                    .testTag("color_preset_${preset.name}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                    Text(
                                        text = preset.labelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FormatAlignJustify,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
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
                                            "অফ রয়েছে — নিচের ৩টি পড়ার মোড থেকে বেছে নিন"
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

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextMergeMode.activeModes.forEach { mode ->
                                val selected = activeMergeMode == mode
                                val modeIcon = when (mode) {
                                    TextMergeMode.COMPACT -> Icons.Filled.Compress
                                    TextMergeMode.READER_FOCUS -> Icons.Filled.AutoStories
                                    TextMergeMode.ACADEMIC -> Icons.Filled.School
                                    TextMergeMode.OFF -> Icons.Filled.FormatAlignJustify
                                }
                                Surface(
                                    onClick = { viewModel.setTextMergeMode(mode) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 0.85.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("text_merge_mode_${mode.name}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.surface
                                                    },
                                                ),
                                        ) {
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                },
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = mode.labelBn,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                                    },
                                                ) {
                                                    Text(
                                                        text = mode.shortTagBn,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = mode.subtitleBn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "সক্রিয় মোড",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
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

        item(key = "settings_nav_card", contentType = "nav_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                    SettingsNavRow(
                        icon = Icons.Filled.Flag,
                        title = "দৈনিক লক্ষ্য ও সময়সূচি",
                        subtitle = uiState.dailyStudyGuidance.dailyPaceNoteBn,
                        onClick = { showGoalDialog = true },
                    )
                    SettingsNavRow(
                        icon = Icons.Filled.MenuBook,
                        title = "আমার বিষয়সমূহ পরিচালনা",
                        subtitle = "মোট ${uiState.summaryStats.totalSubjects}টি বিষয়",
                        onClick = onOpenMySubjects,
                    )
                    SettingsNavRow(
                        icon = Icons.Filled.ListAlt,
                        title = "সিলেবাস ও টপিক যাচাই",
                        subtitle = "বোর্ড বই অনুযায়ী টপিক যাচাই ও AI খসড়া",
                        onClick = onOpenSyllabus,
                    )
                    SettingsNavRow(
                        icon = Icons.Filled.AutoAwesome,
                        title = "AI ও অফলাইন মোড সেটিংস",
                        subtitle = uiState.aiModeStatus.activeProviderLabel,
                        onClick = onOpenAiSettings,
                    )
                }
            }
        }

        item(key = "settings_quick_modes", contentType = "quick_modes") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Text(
                        text = "দ্রুত মোড সুইচ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("অনলাইন Gemini AI মোড", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("লগইন ছাড়াই AI খসড়া, কুইজ ও কৌশল", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = !uiState.preferences.preferOfflineMode,
                            onCheckedChange = { checked -> viewModel.setOnlineMode(checked, context) },
                            modifier = Modifier.testTag("settings_online_switch"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("১০০% অফলাইন মোড", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("কোনো নেটওয়ার্ক ছাড়াই শুধু লোকাল স্টাডি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = uiState.preferences.preferOfflineMode,
                            onCheckedChange = { checked -> viewModel.setOfflineMode(checked) },
                            modifier = Modifier.testTag("settings_offline_switch"),
                        )
                    }
                    AuthErrorBanner(
                        errorMessage = uiState.authError,
                        onDismiss = { viewModel.clearAuthError() },
                    )
                    if (!uiState.aiModeStatus.isSignedIn) {
                        OutlinedButton(
                            enabled = !uiState.authActionBusy,
                            onClick = { viewModel.signInWithGoogle(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_google_signin_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (uiState.authActionBusy) "সাইন-ইন হচ্ছে..." else "ব্যাকআপ/অ্যাকাউন্টের জন্য Google সাইন-ইন (ঐচ্ছিক)")
                        }
                    }
                    TextButton(
                        onClick = { showTroubleshootingDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_signin_troubleshooting_button"),
                    ) {
                        Icon(Icons.Filled.BuildCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লগইন সমস্যা সমাধান (SHA-1 ও Play Services)")
                    }
                }
            }
        }

        item(key = "settings_backup_and_reset", contentType = "backup_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
                            shape = RoundedCornerShape(12.dp),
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
                            onClick = { exportJsonLauncher.launch("studyhub_backup.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_backup_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("JSON ব্যাকআপ")
                        }
                        OutlinedButton(
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_backup_button"),
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("রিস্টোর করুন")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportNotesLauncher.launch("studyhub_notes.txt") },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("নোট .txt")
                        }
                        OutlinedButton(
                            onClick = {
                                val text = viewModel.exportNotesText()
                                clipboard.setText(AnnotatedString(text))
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(send, "নোট শেয়ার করুন"))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("শেয়ার/কপি")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val text = viewModel.exportNotesText()
                                clipboard.setText(AnnotatedString(text))
                                viewModel.notifyBackupSuccess("সকল নোট ক্লিপবোর্ডে কপি করা হয়েছে।")
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("নোট কপি")
                        }
                        OutlinedButton(
                            onClick = { viewModel.refreshApp(showFeedback = true) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("রিফ্রেশ")
                        }
                    }
                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_starter_curriculum_button"),
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্রাথমিক কারিকুলাম রিসেট করুন")
                    }
                }
            }
        }
    }

    StudyGoalDialog(
        open = showGoalDialog,
        currentTargetDays = uiState.preferences.targetDays,
        currentIntensity = uiState.preferences.dailyIntensity,
        remainingChaptersCount = remainingChapters,
        onDismiss = { showGoalDialog = false },
        onSaveTargetDays = { viewModel.setTargetDays(it) },
        onSelectIntensity = { viewModel.setDailyIntensity(it) },
    )

    ConfirmDestructiveDialog(
        open = showResetDialog,
        title = "কারিকুলাম রিসেট করবেন?",
        message = "এতে আপনার বর্তমান নোট, ফ্ল্যাশকার্ড এবং কাস্টম অধ্যায় মুছে প্রাথমিক নমুনা সিলেবাস ফিরে আসবে। আগে JSON ব্যাকআপ নিয়ে নেওয়ার পরামর্শ রইল।",
        confirmLabel = "হ্যাঁ, রিসেট করুন",
        onDismiss = { showResetDialog = false },
        onConfirm = {
            viewModel.resetStarterCurriculum()
            showResetDialog = false
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "সেটিংস ও ব্যাকআপ তথ্য",
        items = listOf(
            "JSON ব্যাকআপ" to "একই ফাইল অন্য ফোনে বা রিসেটের পর 'রিস্টোর করুন' দিয়ে পুনরায় চালু করা যায়।",
            "ডাইনামিক ও কাস্টম থিম" to "Android 12+ এ সিস্টেম ডাইনামিক কালার অথবা ৬টি প্রিসেট রঙের যেকোনোটি বেছে নিন।",
        ),
        onDismiss = { showInfoDialog = false },
    )

    SignInTroubleshootingDialog(
        open = showTroubleshootingDialog,
        onDismiss = { showTroubleshootingDialog = false },
        lastErrorMessage = uiState.authError,
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
