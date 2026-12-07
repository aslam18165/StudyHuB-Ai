package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiEngineMode
import com.example.domain.AiModelSelection
import com.example.domain.AiTaskState
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AuthErrorBanner
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.InfoIconButton
import com.example.ui.components.SignInTroubleshootingDialog
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.studyCardBorder
import com.example.ui.components.studyCardColors
import com.example.ui.components.studyCardGlow
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun AiModeSettingsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val textMerge = LocalStudyTextMerge.current
    var showInfoDialog by remember { mutableStateOf(false) }
    var showTroubleshootingDialog by remember { mutableStateOf(false) }
    var apiKeyDraft by remember { mutableStateOf(uiState.preferences.customGeminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var copiedDebugToken by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.preferences.customGeminiApiKey) {
        if (apiKeyDraft.isBlank() && uiState.preferences.customGeminiApiKey.isNotBlank()) {
            apiKeyDraft = uiState.preferences.customGeminiApiKey
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_mode_settings_screen"),
    ) {
        item(key = "ai_settings_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    BackNavigationButton(onClick = onBack)
                    Text(
                        text = "AI ও অফলাইন মোড",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
                InfoIconButton(onClick = { showInfoDialog = true })
            }
        }

        if (uiState.backupFeedbackState !is AiTaskState.Idle) {
            item(key = "ai_settings_feedback", contentType = "feedback") {
                val isError = uiState.backupFeedbackState is AiTaskState.Error
                val msg = when (val fb = uiState.backupFeedbackState) {
                    is AiTaskState.Success -> fb.data
                    is AiTaskState.Error -> fb.message
                    else -> ""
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

        item(key = "ai_engine_card", contentType = "engine_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Text(
                        text = "AI ইঞ্জিন ও অফলাইন মোড",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "বর্তমান অবস্থা: ${uiState.aiModeStatus.activeProviderLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "সক্রিয় মডেল: ${uiState.preferences.aiModelSelection.labelBn}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Google লগইন ছাড়াই AI সচল থাকে। অটো মোডে কাজের ধরন অনুযায়ী হালকা বা গভীর মডেল স্বয়ংক্রিয়ভাবে ব্যবহৃত হয়।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                textAlign = textMerge.bodyTextAlign,
                            )
                        }
                    }

                    val preferOffline = uiState.preferences.preferOfflineMode
                    val engineMode = uiState.preferences.aiEngineMode

                    AiEngineOptionCard(
                        icon = Icons.Filled.AutoAwesome,
                        title = AiEngineMode.FIREBASE_AI_LOGIC.labelBn,
                        subtitle = AiEngineMode.FIREBASE_AI_LOGIC.subtitleBn,
                        selected = !preferOffline && engineMode == AiEngineMode.FIREBASE_AI_LOGIC,
                        onClick = { viewModel.setAiEngineMode(AiEngineMode.FIREBASE_AI_LOGIC) },
                        testTag = "ai_engine_firebase_option",
                    )

                    AiEngineOptionCard(
                        icon = Icons.Filled.Key,
                        title = AiEngineMode.CUSTOM_API_KEY.labelBn,
                        subtitle = if (uiState.aiModeStatus.hasCustomApiKey) {
                            "নিজস্ব Key সংরক্ষিত আছে (সর্বশেষ ৪ অক্ষর: ••••${uiState.preferences.customGeminiApiKey.takeLast(4)})"
                        } else {
                            AiEngineMode.CUSTOM_API_KEY.subtitleBn
                        },
                        selected = !preferOffline && engineMode == AiEngineMode.CUSTOM_API_KEY,
                        onClick = { viewModel.setAiEngineMode(AiEngineMode.CUSTOM_API_KEY) },
                        testTag = "ai_engine_custom_key_option",
                    )

                    AnimatedVisibility(visible = !preferOffline && engineMode == AiEngineMode.CUSTOM_API_KEY) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = "Google AI Studio (aistudio.google.com) থেকে পাওয়া আপনার ব্যক্তিগত Gemini API Key এখানে দিন। যদি সরাসরি Firebase AI ফোনে 403/App Check সমস্যা করে, এই Key দিয়ে সঙ্গে সঙ্গেই সব AI ফিচার চলবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = textMerge.bodyTextAlign,
                                )
                                OutlinedTextField(
                                    value = apiKeyDraft,
                                    onValueChange = { apiKeyDraft = it },
                                    label = { Text("Gemini API Key") },
                                    placeholder = { Text("AIza...") },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showApiKey = !showApiKey },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                                contentDescription = if (showApiKey) "Key লুকান" else "Key দেখুন",
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_gemini_api_key_input"),
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Button(
                                        enabled = apiKeyDraft.trim().isNotEmpty(),
                                        onClick = { viewModel.saveCustomGeminiApiKey(apiKeyDraft) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("save_custom_api_key_button"),
                                    ) {
                                        Text("সংরক্ষণ ও চালু করুন")
                                    }
                                    if (uiState.aiModeStatus.hasCustomApiKey) {
                                        OutlinedButton(
                                            onClick = {
                                                apiKeyDraft = ""
                                                viewModel.clearCustomGeminiApiKey()
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("clear_custom_api_key_button"),
                                        ) {
                                            Text("মুছুন")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("সম্পূর্ণ অফলাইন মোড", style = MaterialTheme.typography.bodyMedium)
                                Text("কোনো AI রিকোয়েস্ট পাঠানো হবে না", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = preferOffline,
                            onCheckedChange = { checked -> viewModel.setOfflineMode(checked) },
                            modifier = Modifier.testTag("ai_settings_offline_switch"),
                        )
                    }

                    OutlinedButton(
                        enabled = uiState.cachedAiCount > 0,
                        onClick = { viewModel.clearMyAiCache() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("clear_ai_cache_button"),
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লোকাল AI ক্যাশ পরিষ্কার করুন (${GuidanceEngine.toBanglaDigits(uiState.cachedAiCount)}টি)")
                    }
                }
            }
        }

        item(key = "ai_model_card", contentType = "model_card") {
            val activeModel = uiState.preferences.aiModelSelection
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp)
                    .testTag("ai_model_selector_card"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "AI মডেল নির্বাচন (Model Selector)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Firebase AI ও নিজস্ব API Key উভয় ক্ষেত্রেই প্রযোজ্য",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    AnimatedVisibility(visible = activeModel == AiModelSelection.AUTO) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "অটো রাউটিং: দৈনিক পরামর্শ ও প্ল্যানার চ্যাটে 3.5 Flash Lite, সারাংশ ও ফ্ল্যাশকার্ডে 4 Hydrogen এবং সৃজনশীল/MCQ কুইজ ও বিশ্লেষণে 4 Argon স্বয়ংক্রিয়ভাবে ব্যবহৃত হবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = textMerge.bodyTextAlign,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    AiModelSelection.entries.forEach { modelOption ->
                        val isSelected = activeModel == modelOption
                        val optionIcon = when (modelOption) {
                            AiModelSelection.AUTO -> Icons.Filled.AutoAwesome
                            AiModelSelection.GEMINI_4_HYDROGEN -> Icons.Filled.Tune
                            AiModelSelection.GEMINI_3_8_FLASH -> Icons.Filled.Bolt
                            AiModelSelection.GEMINI_3_5_FLASH_LITE -> Icons.Filled.Speed
                            AiModelSelection.GEMINI_4_ARGON -> Icons.Filled.Psychology
                        }
                        AiModelOptionCard(
                            icon = optionIcon,
                            title = modelOption.labelBn,
                            badge = modelOption.badgeBn,
                            subtitle = modelOption.subtitleBn,
                            selected = isSelected,
                            onClick = { viewModel.setAiModelSelection(modelOption) },
                            testTag = "ai_model_option_${modelOption.name}",
                        )
                    }
                }
            }
        }

        item(key = "ai_ping_and_appcheck", contentType = "ping_card") {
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
                        text = "লাইভ AI সংযোগ পরীক্ষা",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    when (val ping = uiState.aiPingState) {
                        is AiTaskState.Idle -> {
                            Text(
                                text = "বর্তমানে নির্বাচিত AI ইঞ্জিন ও Gemini সার্ভিস সচল আছে কিনা তাৎক্ষণিক যাচাই করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        is AiTaskState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("সংযোগ যাচাই করা হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is AiTaskState.Success -> {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(ping.data, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                            }
                        }
                        is AiTaskState.Error -> {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(ping.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            enabled = uiState.aiPingState !is AiTaskState.Loading,
                            onClick = { viewModel.testServerAiConnection() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_ai_connection_button"),
                        ) {
                            Icon(Icons.Filled.NetworkCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("সংযোগ পরীক্ষা করুন")
                        }
                        if (uiState.aiPingState !is AiTaskState.Idle) {
                            TextButton(onClick = { viewModel.resetAiPingState() }) {
                                Text("রিসেট")
                            }
                        }
                    }

                    val appCheckDiag = uiState.appCheckDiagnostic
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_check_diagnostics_panel"),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Firebase App Check ডায়াগনস্টিকস",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "প্রোভাইডার: ${appCheckDiag.providerLabelBn}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (appCheckDiag.tokenCheckMessageBn.isNotBlank()) {
                                Text(
                                    text = appCheckDiag.tokenCheckMessageBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (appCheckDiag.tokenCheckSuccess == true) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    },
                                )
                            }
                            if (appCheckDiag.isDebugBuild && !appCheckDiag.storedDebugSecret.isNullOrBlank()) {
                                Text(
                                    text = "ডিভাইস Debug Token: ${appCheckDiag.storedDebugSecret}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    enabled = !uiState.isCheckingAppCheck,
                                    onClick = { viewModel.probeAppCheckDiagnostics(forceRefresh = true) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("probe_app_check_button"),
                                ) {
                                    if (uiState.isCheckingAppCheck) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(if (uiState.isCheckingAppCheck) "যাচাই হচ্ছে..." else "App Check যাচাই")
                                }
                                if (appCheckDiag.isDebugBuild && !appCheckDiag.storedDebugSecret.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(appCheckDiag.storedDebugSecret))
                                            copiedDebugToken = true
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (copiedDebugToken) "কপি হয়েছে" else "টোকেন কপি")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "ai_google_account", contentType = "account_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = studyCardColors(),
                border = studyCardBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .studyCardGlow(18.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(textMerge.cardPadding)) {
                    Text(
                        text = "Google অ্যাকাউন্ট (ঐচ্ছিক — ব্যাকআপ ও সিঙ্ক)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    val user = uiState.authUser
                    if (user != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val initial = user.displayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "G"
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.displayName ?: "Google ব্যবহারকারী",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                if (!user.email.isNullOrBlank()) {
                                    Text(
                                        text = user.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            enabled = !uiState.authActionBusy,
                            onClick = { viewModel.signOutAccount() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_signout_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Google অ্যাকাউন্ট থেকে সাইন-আউট")
                        }
                    } else {
                        Text(
                            text = "AI ফিচার ও লোকাল ফাইল ব্যাকআপের জন্য সাইন-ইন বাধ্যতামূলক নয়। চাইলে ভবিষ্যৎ অ্যাকাউন্ট সিঙ্কের জন্য Google দিয়ে সাইন-ইন করে রাখতে পারেন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = textMerge.bodyTextAlign,
                        )
                        AuthErrorBanner(
                            errorMessage = uiState.authError,
                            onDismiss = { viewModel.clearAuthError() },
                        )
                        OutlinedButton(
                            enabled = !uiState.authActionBusy,
                            onClick = { viewModel.signInWithGoogle(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_signin_button"),
                        ) {
                            if (uiState.authActionBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(if (uiState.authActionBusy) "সাইন-ইন হচ্ছে..." else "Google দিয়ে সাইন-ইন (ঐচ্ছিক)")
                        }
                    }
                    TextButton(
                        onClick = { showTroubleshootingDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("ai_settings_troubleshooting_button"),
                    ) {
                        Icon(Icons.Filled.BuildCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লগইন সমস্যা সমাধান (Troubleshooting)")
                    }
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        title = "লগইনহীন AI ও ক্যাশ নীতি",
        items = listOf(
            "Firebase AI Logic (লগইন ছাড়াই)" to "Google অ্যাকাউন্ট সাইন-ইন না করেই App Check-এর মাধ্যমে নিরাপদভাবে AI চলে।",
            "নিজস্ব Gemini API Key" to "কোনো ফোনে App Check (403) বা সার্ভার সমস্যা হলে Google AI Studio-এর ব্যক্তিগত Key ব্যবহার করে সরাসরি AI চালাতে পারবেন। Key কেবল আপনার ডিভাইসেই সংরক্ষিত থাকে।",
            "স্মার্ট ক্যাশ ও লোকাল ব্যাকআপ" to "আগে তৈরি AI উত্তর ৭ দিন ডিভাইসে ক্যাশ থাকে এবং সেটিংস থেকে যেকোনো সময় JSON ফাইল ব্যাকআপ/রিস্টোর করা যায়।",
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
private fun AiEngineOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.85.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "নির্বাচিত" else "নির্বাচন করুন",
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AiModelOptionCard(
    icon: ImageVector,
    title: String,
    badge: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.85.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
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
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                contentDescription = if (selected) "নির্বাচিত" else "নির্বাচন করুন",
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
