package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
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
    val textMerge = LocalStudyTextMerge.current
    var showInfoDialog by remember { mutableStateOf(false) }
    var showTroubleshootingDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("ai_mode_settings_screen"),
    ) {
        item {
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

        item {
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
                        text = "Google অ্যাকাউন্ট ও AI অ্যাক্সেস",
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
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                enabled = !uiState.authActionBusy && uiState.cachedAiCount > 0,
                                onClick = { viewModel.clearMyAiCache() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ক্যাশ (${GuidanceEngine.toBanglaDigits(uiState.cachedAiCount)})")
                            }
                            OutlinedButton(
                                enabled = !uiState.authActionBusy,
                                onClick = { viewModel.signOutAccount() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_signout_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সাইন-আউট")
                            }
                        }
                    } else {
                        Text(
                            text = "অফলাইন ট্র্যাকিং সাইন-ইন ছাড়াই চলে। Firebase AI Logic দিয়ে নোট খসড়া, ফ্ল্যাশকার্ড ও প্রশ্ন তৈরি করতে Google দিয়ে সাইন-ইন করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = textMerge.bodyTextAlign,
                        )
                        AuthErrorBanner(
                            errorMessage = uiState.authError,
                            onDismiss = { viewModel.clearAuthError() },
                        )
                        Button(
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
                            Text(if (uiState.authActionBusy) "সাইন-ইন হচ্ছে..." else "Google দিয়ে সাইন-ইন করুন")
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

        item {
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
                        text = "মোড ও মডেল কনফিগারেশন",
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
                                text = "Gemini 4 Hydrogen (প্রাথমিক) এবং সংযোগ ধীর হলে স্বয়ংক্রিয়ভাবে Gemini 3.5 Flash Lite ফলব্যাক সক্রিয় থাকে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("অনলাইন AI মোড", style = MaterialTheme.typography.bodyMedium)
                                Text("নোট খসড়া, অধ্যায় ও প্রশ্ন জেনারেশন চালু", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = !uiState.preferences.preferOfflineMode,
                            onCheckedChange = { checked -> viewModel.setOnlineMode(checked, context) },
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
                                Text("সম্পূর্ণ অফলাইন মোড", style = MaterialTheme.typography.bodyMedium)
                                Text("কোনো AI রিকোয়েস্ট পাঠানো হবে না", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = uiState.preferences.preferOfflineMode,
                            onCheckedChange = { checked -> viewModel.setOfflineMode(checked) },
                        )
                    }
                }
            }
        }

        item {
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
                                text = "Firebase AI Logic ও Gemini সার্ভিস সচল আছে কিনা তাৎক্ষণিক যাচাই করুন।",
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
                }
            }
        }
    }

    StudyInfoDialog(
        open = showInfoDialog,
        title = "নিরাপদ AI ও ক্যাশ নীতি",
        items = listOf(
            "Firebase App Check ও Google Auth" to "অ্যাপটি সরাসরি নিরাপদ Firebase AI Logic ব্যবহার করে, কোনো ঝুঁকিপূর্ণ API Key ফোনে রাখে না।",
            "স্মার্ট ক্যাশ" to "আগে তৈরি করা AI পরামর্শ ও খসড়া ৭ দিন পর্যন্ত ডিভাইসে ক্যাশ থাকে যাতে অপ্রয়োজনীয় নেটওয়ার্ক খরচ না হয়।",
        ),
        onDismiss = { showInfoDialog = false },
    )

    SignInTroubleshootingDialog(
        open = showTroubleshootingDialog,
        onDismiss = { showTroubleshootingDialog = false },
        lastErrorMessage = uiState.authError,
    )
}
