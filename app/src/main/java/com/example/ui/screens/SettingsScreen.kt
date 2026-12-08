package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiTaskState
import com.example.domain.VerificationStatus
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.InfoIconButton
import com.example.ui.components.SignInTroubleshootingDialog
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.designsystem.StudyGroupedActionRow
import com.example.ui.designsystem.StudyGroupedGlassContainer
import com.example.ui.designsystem.StudyGroupedHairlineDivider
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.theme.colorFromArgb
import com.example.ui.theme.formatArgbToHex
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenMySubjects: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenStudyMaterials: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
    onOpenUiCustomization: () -> Unit = {},
    bottomContentPadding: Dp = 114.dp,
) {
    val context = LocalContext.current
    var showGoalDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showTroubleshootingDialog by remember { mutableStateOf(false) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri, context.contentResolver)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackupFromUri(uri, context.contentResolver)
    }

    val exportNotesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) viewModel.exportNotesToUri(uri, context.contentResolver)
    }

    val remainingChapters = maxOf(0, uiState.summaryStats.totalChapters - uiState.summaryStats.completedChapters)
    val verifiedChaptersCount = remember(uiState.chapters) {
        uiState.chapters.count { it.verificationStatus == VerificationStatus.USER_VERIFIED }
    }
    val effects = uiState.preferences.uiEffects
    val customArgb = uiState.preferences.customAccentColorArgb
    val activeHex = remember(customArgb) { formatArgbToHex(customArgb) }
    val transparencyPct = (effects.cardTransparency.coerceIn(0f, 1f) * 100f).roundToInt()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomContentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
    ) {
        item(key = "settings_header", contentType = "header") {
            StudyModernTopBar(
                title = "সেটিংস ও ডেটা ব্যাকআপ",
                subtitle = "থিম, AI মোড, লক্ষ্যমাত্রা, এবং আপনার সব নোট ও অগ্রগতির লোকাল ব্যাকআপ",
                trailing = { InfoIconButton(onClick = { showInfoDialog = true }) },
            )
        }

        if (uiState.backupFeedbackState is AiTaskState.Success || uiState.backupFeedbackState is AiTaskState.Error) {
            item(key = "settings_backup_banner", contentType = "feedback") {
                val isError = uiState.backupFeedbackState is AiTaskState.Error
                val msg = when (val fb = uiState.backupFeedbackState) {
                    is AiTaskState.Success -> fb.data
                    is AiTaskState.Error -> fb.message
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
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

        item(key = "settings_grouped_nav", contentType = "grouped_nav") {
            StudyGroupedGlassContainer(cornerRadius = 24.dp) {
                StudyGroupedActionRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "AI ও অফলাইন মোড সেটিংস",
                    subtitle = uiState.aiModeStatus.activeProviderLabel,
                    onClick = onOpenAiSettings,
                    modifier = Modifier.testTag("settings_row_ai"),
                )
                StudyGroupedHairlineDivider()
                StudyGroupedActionRow(
                    icon = Icons.Outlined.Palette,
                    title = "থিম স্বচ্ছতা ও কাস্টম কালার",
                    subtitle = "${uiState.preferences.themeMode.labelBn} • স্বচ্ছতা ${GuidanceEngine.toBanglaDigits(transparencyPct)}% • $activeHex",
                    onClick = onOpenUiCustomization,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(colorFromArgb(customArgb))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    modifier = Modifier.testTag("open_customize_ui_card"),
                )
                StudyGroupedHairlineDivider()
                StudyGroupedActionRow(
                    icon = Icons.Outlined.MenuBook,
                    title = "আমার বই ও ধরন ব্যবস্থাপনা",
                    subtitle = "${GuidanceEngine.toBanglaDigits(uiState.summaryStats.totalSubjects)}টি বিষয় ও সময়ের ভাগ",
                    onClick = onOpenMySubjects,
                    modifier = Modifier.testTag("settings_row_subjects"),
                )
                StudyGroupedHairlineDivider()
                StudyGroupedActionRow(
                    icon = Icons.Outlined.FactCheck,
                    title = "সিলেবাস যাচাই ও টপিক",
                    subtitle = "${GuidanceEngine.toBanglaDigits(verifiedChaptersCount)}/${GuidanceEngine.toBanglaDigits(uiState.summaryStats.totalChapters)} অধ্যায় যাচাইকৃত",
                    onClick = onOpenSyllabus,
                    modifier = Modifier.testTag("settings_row_syllabus"),
                )
                StudyGroupedHairlineDivider()
                StudyGroupedActionRow(
                    icon = Icons.Outlined.Description,
                    title = "নোটস ও অনুশীলন সামগ্রী",
                    subtitle = "${GuidanceEngine.toBanglaDigits(uiState.summaryStats.savedNotesCount)} নোট • ${GuidanceEngine.toBanglaDigits(uiState.flashcards.size)} কার্ড",
                    onClick = onOpenStudyMaterials,
                    modifier = Modifier.testTag("settings_row_materials"),
                )
            }
        }

        item(key = "settings_quick_theme_goal", contentType = "theme_goal_card") {
            SettingsThemeAndPaceCard(
                uiState = uiState,
                viewModel = viewModel,
                onOpenGoalDialog = { showGoalDialog = true },
            )
        }

        item(key = "settings_quick_modes", contentType = "quick_modes") {
            SettingsAiSyncAndMergeCard(
                uiState = uiState,
                viewModel = viewModel,
                context = context,
                onOpenTroubleshooting = { showTroubleshootingDialog = true },
            )
        }

        item(key = "settings_backup_and_reset", contentType = "backup_card") {
            SettingsBackupAndResetCard(
                uiState = uiState,
                viewModel = viewModel,
                context = context,
                onExportJson = { exportJsonLauncher.launch("studyhub_backup.json") },
                onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                onExportNotesTxt = { exportNotesLauncher.launch("studyhub_notes.txt") },
                onRequestReset = { showResetDialog = true },
            )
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
            "থিম স্বচ্ছতা ও কাস্টম কালার" to "পুরো অ্যাপের কার্ড স্বচ্ছতা (০%–১০০%) ও কাস্টম অ্যাকসেন্ট কালার লাইভ প্রিভিউসহ বদলানো যায়।",
            "JSON ব্যাকআপ" to "একই ফাইল অন্য ফোনে বা রিসেটের পর 'রিস্টোর করুন' দিয়ে পুনরায় চালু করা যায়।",
        ),
        onDismiss = { showInfoDialog = false },
    )

    SignInTroubleshootingDialog(
        open = showTroubleshootingDialog,
        onDismiss = { showTroubleshootingDialog = false },
        lastErrorMessage = uiState.authError,
    )
}
