package com.example.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ThemeColorPreset
import com.example.data.local.ThemeMode
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.InfoIconButton
import com.example.ui.components.StudyGoalDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.theme.swatchColorForPreset
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val colorPreset by viewModel.themeColorPreset.collectAsStateWithLifecycle()
    val backupFeedbackState by viewModel.backupFeedbackState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইল লেখা যায়নি।")
                }
            }.onSuccess {
                viewModel.notifyBackupSuccess("অফলাইন JSON ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে।")
            }.onFailure { err ->
                viewModel.notifyBackupError(err.message ?: "ব্যাকআপ সংরক্ষণ ব্যর্থ হয়েছে।")
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("ফাইল পড়া যায়নি।")
                }
            }.onSuccess { rawJson ->
                viewModel.importBackupJson(rawJson)
            }.onFailure { err ->
                viewModel.notifyBackupError(err.message ?: "ব্যাকআপ ফাইল পড়া যায়নি।")
            }
        }
    }

    val exportNotesTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val text = viewModel.exportNotesText()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(text.toByteArray(Charsets.UTF_8))
                    } ?: error("নোট ফাইল লেখা যায়নি।")
                }
            }.onSuccess {
                viewModel.notifyBackupSuccess("গুরুত্বপূর্ণ নোট ও ফ্ল্যাশকার্ড টেক্সট ফাইল হিসেবে সংরক্ষিত হয়েছে।")
            }.onFailure { err ->
                viewModel.notifyBackupError(err.message ?: "নোট এক্সপোর্ট ব্যর্থ হয়েছে।")
            }
        }
    }

    var showGoalDialog by remember { mutableStateOf(false) }
    var showAppInfo by remember { mutableStateOf(false) }

    val remainingChapters = (summaryStats.totalChapters - summaryStats.completedChapters).coerceAtLeast(0)

    Scaffold(
        contentWindowInsets = contentWindowInsets,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "সেটিংস",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "থিম, রঙ, লক্ষ্য ও নিয়ন্ত্রণ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    InfoIconButton(
                        onClick = { showAppInfo = true },
                        modifier = Modifier.testTag("settings_info_button")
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Material Theme & Color Switcher Card
                item(key = "settings_appearance") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "মেটেরিয়াল থিম ও রঙ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                        text = "মোড ও অ্যাপের রঙ (${colorPreset.labelBn})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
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

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ThemeColorPreset.entries.forEach { preset ->
                                        val isSelected = colorPreset == preset
                                        val swatchColor = if (preset == ThemeColorPreset.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            swatchColorForPreset(preset)
                                        }
                                        ColorSwatchItem(
                                            preset = preset,
                                            swatchColor = swatchColor,
                                            isSelected = isSelected,
                                            onClick = { viewModel.setThemeColorPreset(preset) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Merged Study Goal, Subject Control & Syllabus Card
                item(key = "settings_study_controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "পড়াশোনা ও বিষয় নিয়ন্ত্রণ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                SettingsActionRow(
                                    icon = Icons.Filled.CalendarMonth,
                                    title = "পড়ার লক্ষ্য ও গতি",
                                    subtitle = if (targetDays != null) {
                                        "${toBanglaDigits(targetDays!!)} দিনের লক্ষ্য • ${dailyGuidance.dailyPaceNoteBn}"
                                    } else {
                                        "${dailyGuidance.intensity.labelBn} (${dailyGuidance.intensity.descriptionBn})"
                                    },
                                    onClick = { showGoalDialog = true },
                                    modifier = Modifier.testTag("settings_target_days_button")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                SettingsActionRow(
                                    icon = Icons.Filled.Tune,
                                    title = "আমার বিষয় তালিকা (যোগ / বাদ)",
                                    subtitle = "${toBanglaDigits(summaryStats.totalSubjects)}টি সক্রিয় বিষয়",
                                    onClick = onOpenMySubjects,
                                    modifier = Modifier.testTag("settings_my_subjects_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                SettingsActionRow(
                                    icon = Icons.AutoMirrored.Filled.ListAlt,
                                    title = "বিস্তারিত সিলেবাস ও যাচাই",
                                    subtitle = "যাচাইকৃত: ${toBanglaDigits(summaryStats.verifiedItemsCount)} • বাকি: ${toBanglaDigits(summaryStats.unverifiedItemsCount)}",
                                    onClick = onOpenSyllabus,
                                    modifier = Modifier.testTag("settings_syllabus_row")
                                )
                            }
                        }
                    }
                }

                // 3. Merged API Key & Offline Mode Card
                item(key = "settings_ai_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "AI ও অফলাইন সংযোগ",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                SettingsActionRow(
                                    icon = Icons.Filled.Key,
                                    title = "API কী সেটিংস (OpenAI / Gemini)",
                                    subtitle = if (apiKeyStatus.isSaved) {
                                        "${apiKeyStatus.activeProviderLabel} • ${apiKeyStatus.maskedPreview}"
                                    } else {
                                        "সেট করা নেই (ঐচ্ছিক)"
                                    },
                                    onClick = onOpenApiKeySettings,
                                    modifier = Modifier.testTag("settings_api_key_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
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

                // 4. Offline Backup & Notes Export Card (Zero storage permissions)
                item(key = "settings_backup_export") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "ডাটা ব্যাকআপ ও নোট এক্সপোর্ট (অফলাইন)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Card(
                            modifier = Modifier.animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column {
                                SettingsActionRow(
                                    icon = Icons.Filled.Backup,
                                    title = "সম্পূর্ণ ব্যাকআপ সংরক্ষণ (.json)",
                                    subtitle = "বিষয়, অধ্যায়, নোট, ফ্ল্যাশকার্ড, প্রশ্ন ও স্ট্রিক সংরক্ষণ করুন",
                                    onClick = {
                                        createBackupLauncher.launch("studyhub_backup.json")
                                    },
                                    modifier = Modifier.testTag("settings_backup_export_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsActionRow(
                                    icon = Icons.Filled.Restore,
                                    title = "ব্যাকআপ পুনরুদ্ধার (.json)",
                                    subtitle = "পূর্বের সংরক্ষিত JSON ব্যাকআপ ফাইল থেকে ডাটা ফিরিয়ে আনুন",
                                    onClick = {
                                        restoreBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    modifier = Modifier.testTag("settings_backup_restore_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsActionRow(
                                    icon = Icons.Filled.Download,
                                    title = "নোট ও ফ্ল্যাশকার্ড সংরক্ষণ (.txt)",
                                    subtitle = "সকল অধ্যায়ের গুরুত্বপূর্ণ নোট ও ফ্ল্যাশকার্ড টেক্সট ফাইলে সেভ করুন",
                                    onClick = {
                                        exportNotesTxtLauncher.launch("studyhub_notes.txt")
                                    },
                                    modifier = Modifier.testTag("settings_export_notes_txt_row")
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                SettingsActionRow(
                                    icon = Icons.Filled.Share,
                                    title = "নোট শেয়ার করুন",
                                    subtitle = "হোয়াটসঅ্যাপ, ইমেইল বা নোট অ্যাপে লেখা নোটগুলো পাঠান",
                                    onClick = {
                                        scope.launch {
                                            val formatted = viewModel.exportNotesText()
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "StudyHub অধ্যায় নোট ও রিভিশন")
                                                putExtra(Intent.EXTRA_TEXT, formatted)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, "নোট শেয়ার করুন")
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_share_notes_row")
                                )

                                when (val fb = backupFeedbackState) {
                                    is AiTaskState.Loading -> {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text("ডাটা প্রক্রিয়াকরণ চলছে...", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    is AiTaskState.Success -> {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = fb.data,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { viewModel.clearBackupFeedback() },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    is AiTaskState.Error -> {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Surface(color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = fb.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { viewModel.clearBackupFeedback() },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                    AiTaskState.Idle -> Unit
                                }
                            }
                        }
                    }
                }

                item(key = "settings_bottom_spacer") {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(96.dp)
                    )
                }
            }
        }
    }

    if (showGoalDialog) {
        StudyGoalDialog(
            currentTargetDays = targetDays,
            currentIntensity = dailyGuidance.intensity,
            remainingChaptersCount = remainingChapters,
            onDismiss = { showGoalDialog = false },
            onSaveTargetDays = { viewModel.setTargetDays(it) },
            onSelectIntensity = { viewModel.setDailyIntensity(it) }
        )
    }

    if (showAppInfo) {
        StudyInfoDialog(
            title = "StudyHub সম্পর্কে বিস্তারিত",
            items = listOf(
                "অফলাইন SQLite ডেটাবেস" to "আপনার সব বিষয়, অধ্যায়, টপিক, নোট ও বুকমার্ক কেবল ডিভাইসের লোকাল SQLite-এ সংরক্ষিত থাকে। কোনো ক্লাউড সিঙ্ক নেই।",
                "মেটেরিয়াল ইউ (Material You)" to "ডাইনামিক রঙ বেছে নিলে Android 12+ ডিভাইসের ওয়ালপেপার অনুযায়ী রঙ বদলাবে, অথবা পছন্দের যেকোনো রঙ বাছাই করতে পারবেন।",
                "API কী নিরাপত্তা" to "OpenAI ও Gemini API কী Android Keystore AES-256-GCM এনক্রিপশনে ডিভাইসে নিরাপদ থাকে।"
            ),
            footerNote = "কোনো স্টাডি টাইমার, কাউন্টডাউন বা পমোডোরো ঘড়ি ছাড়াই এটি শুধুমাত্র সিলেবাস অগ্রগতি ও দৈনিক লক্ষ্য নির্ধারণে কাজ করে।",
            onDismiss = { showAppInfo = false }
        )
    }
}

@Composable
private fun ColorSwatchItem(
    preset: ThemeColorPreset,
    swatchColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag("color_swatch_${preset.name}")
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .then(
                    if (isSelected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isSelected -> Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = preset.labelBn,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                preset == ThemeColorPreset.DYNAMIC -> Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = preset.labelBn,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = preset.labelBn,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
