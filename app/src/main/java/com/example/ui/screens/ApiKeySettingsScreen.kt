package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AiProvider
import com.example.data.security.SecureApiKeyManager
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.InfoIconButton
import com.example.ui.components.StudyInfoDialog
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeySettingsScreen(
    viewModel: StudyHubViewModel,
    onBack: () -> Unit
) {
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val keyTestState by viewModel.keyTestState.collectAsStateWithLifecycle()

    var keyInput by remember { mutableStateOf("") }
    var showRawKey by remember { mutableStateOf(false) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

    val cleanedInput = remember(keyInput) { SecureApiKeyManager.sanitizeKey(keyInput) }
    val detectedLabel = remember(cleanedInput, apiKeyStatus.selectedProvider) {
        if (cleanedInput.isEmpty()) null
        else when (apiKeyStatus.selectedProvider) {
            AiProvider.OPENAI -> "OpenAI (ChatGPT)"
            AiProvider.GEMINI -> "Google Gemini"
            AiProvider.AUTO -> SecureApiKeyManager.detectProviderFromKey(cleanedInput).shortLabel
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = { Text("API কী ও AI সেটিংস") },
                actions = {
                    InfoIconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("api_info_button")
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Merged Card 1: Status + Offline Mode Switch
                item {
                    val isAiActive = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAiActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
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
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = if (isAiActive) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Text(
                                    text = if (apiKeyStatus.isSaved) {
                                        "API কী সংরক্ষিত (${apiKeyStatus.activeProviderLabel})"
                                    } else {
                                        "কোনো API কী সংরক্ষিত নেই"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "মাস্ক করা অবস্থা: ${apiKeyStatus.maskedPreview}",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "সম্পূর্ণ অফলাইন মোড",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "চালু থাকলে কোনো AI বা নেটওয়ার্ক কল হবে না।",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Switch(
                                    checked = apiKeyStatus.preferOfflineMode,
                                    onCheckedChange = {
                                        feedbackBanner = null
                                        viewModel.setPreferOfflineMode(it)
                                    },
                                    modifier = Modifier.testTag("offline_mode_switch")
                                )
                            }
                        }
                    }
                }

                // Merged Card 2: AI Provider Selector + Add / Update / Test API Key Form
                item {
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
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (apiKeyStatus.isSaved) "AI প্রোভাইডার ও কী আপডেট" else "AI প্রোভাইডার ও কী যোগ করুন",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AiProvider.entries.forEach { provider ->
                                    FilterChip(
                                        selected = apiKeyStatus.selectedProvider == provider,
                                        onClick = {
                                            viewModel.setAiProvider(provider)
                                            viewModel.resetKeyTestState()
                                        },
                                        label = { Text(provider.labelBn) },
                                        modifier = Modifier.testTag("provider_chip_${provider.name}")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = keyInput,
                                onValueChange = {
                                    keyInput = it
                                    feedbackBanner = null
                                    viewModel.resetKeyTestState()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_key_input"),
                                label = { Text("OpenAI (sk-...) বা Gemini (AIza...) API কী") },
                                placeholder = { Text("sk-... অথবা AIza...") },
                                singleLine = true,
                                visualTransformation = if (showRawKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showRawKey = !showRawKey }) {
                                        Icon(
                                            imageVector = if (showRawKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = if (showRawKey) "লুকান" else "দেখুন"
                                        )
                                    }
                                }
                            )

                            if (detectedLabel != null) {
                                Text(
                                    text = "ব্যবহৃত প্রোভাইডার: $detectedLabel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.saveApiKey(keyInput)
                                        keyInput = ""
                                        feedbackBanner = "API কী নিরাপদ এনক্রিপ্টেড স্টোরেজে সংরক্ষিত এবং সক্রিয় হয়েছে।"
                                    },
                                    enabled = cleanedInput.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_api_key_button")
                                ) {
                                    Text(if (apiKeyStatus.isSaved) "আপডেট ও সক্রিয়" else "সংরক্ষণ ও সক্রিয়")
                                }

                                OutlinedButton(
                                    onClick = {
                                        feedbackBanner = null
                                        viewModel.testApiKey(
                                            inputKey = keyInput.takeIf { cleanedInput.isNotEmpty() },
                                            providerOverride = apiKeyStatus.selectedProvider
                                        )
                                    },
                                    enabled = (cleanedInput.isNotEmpty() || apiKeyStatus.isSaved) &&
                                        keyTestState !is AiTaskState.Loading,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("test_api_key_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WifiTethering,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("পরীক্ষা করুন")
                                }
                            }

                            if (apiKeyStatus.isSaved) {
                                OutlinedButton(
                                    onClick = { showClearConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("clear_api_key_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteForever,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("সংরক্ষিত API কী মুছে ফেলুন")
                                }
                            }

                            feedbackBanner?.let { msg ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(msg, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            when (val state = keyTestState) {
                                is AiTaskState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("API সংযোগ যাচাই করা হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is AiTaskState.Success -> {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(state.data, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                is AiTaskState.Error -> {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.ErrorOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                            Text(
                                                state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                                AiTaskState.Idle -> Unit
                            }
                        }
                    }
                }

                // Clean Return to Offline Mode Button
                item {
                    OutlinedButton(
                        onClick = {
                            viewModel.setPreferOfflineMode(true)
                            onBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fallback_offline_button")
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("অফলাইন মোডে ফিরে যান")
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showInfoDialog) {
        StudyInfoDialog(
            title = "API নিরাপত্তা ও গোপনীয়তা তথ্য",
            items = listOf(
                "ডিভাইস-কেন্দ্রিক এনক্রিপশন" to "আপনার দেওয়া কী সরাসরি ডিভাইসে Android Keystore AES-256-GCM এনক্রিপশনে সংরক্ষিত থাকে। অ্যাপে কোনো ব্যাকএন্ড সার্ভার বা ক্লাউড সিঙ্ক নেই।",
                "সমর্থিত প্রোভাইডার" to "Google Gemini (AIza...) এবং OpenAI (sk-...) — উভয় কী সমর্থিত। স্বয়ংক্রিয় মোডে কী দেখে প্রোভাইডার শনাক্ত করা হয়।",
                "ক্লায়েন্ট-সাইড সতর্কতা" to "সরাসরি ডিভাইস থেকে API কল করলে ব্যক্তিগত কী ক্লায়েন্ট-সাইডে ব্যবহৃত হয়—তাই কী কারো সাথে শেয়ার করবেন না।"
            ),
            footerNote = "সর্বজনীন বা বাণিজ্যিক রিলিজের জন্য নিজস্ব কীয়ের বদলে সুরক্ষিত ব্যাকএন্ড প্রক্সি ব্যবহার করা উত্তম।",
            onDismiss = { showInfoDialog = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("API কী মুছে ফেলবেন?") },
            text = { Text("কী মুছে ফেললেও আপনার সব SQLite অধ্যায়, নোট ও বুকমার্ক অফলাইনে সম্পূর্ণ অক্ষত থাকবে।") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearApiKey()
                        keyInput = ""
                        feedbackBanner = "API কী এনক্রিপ্টেড স্টোরেজ থেকে মুছে ফেলা হয়েছে।"
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}
