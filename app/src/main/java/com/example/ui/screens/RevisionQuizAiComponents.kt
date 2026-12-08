package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiModeStatus
import com.example.domain.AiTaskState
import com.example.domain.PracticeQuestionDraftItem
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.theme.LocalStudyTextMerge

@Composable
fun AiQuizGeneratorCard(
    scopeLabel: String,
    selectedCount: Int,
    hintText: String,
    aiModeStatus: AiModeStatus,
    authActionBusy: Boolean,
    authError: String? = null,
    liveQuizState: AiTaskState<List<PracticeQuestionDraftItem>>,
    onSelectCount: (Int) -> Unit,
    onHintChange: (String) -> Unit,
    onGenerateQuiz: (Boolean) -> Unit,
    onSignIn: () -> Unit,
    onDismissAuthError: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
) {
    val isLoading = liveQuizState is AiTaskState.Loading
    val textMerge = LocalStudyTextMerge.current

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_quiz_generator_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI লাইভ কুইজ তৈরি করুন",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "পরিধি: $scopeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectableChoiceChip(
                    label = "৫টি প্রশ্ন",
                    selected = selectedCount == 5,
                    onClick = { onSelectCount(5) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_quiz_count_5"),
                )
                SelectableChoiceChip(
                    label = "১০টি প্রশ্ন",
                    selected = selectedCount == 10,
                    onClick = { onSelectCount(10) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_quiz_count_10"),
                )
            }

            OutlinedTextField(
                value = hintText,
                onValueChange = onHintChange,
                label = { Text("বিশেষ নির্দেশনা (ঐচ্ছিক, যেমন: জাবেদা বা কঠিন প্রশ্ন)") },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_quiz_hint_input"),
            )

            if (!aiModeStatus.isAiActive) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = if (aiModeStatus.preferOfflineMode) {
                                "অফলাইন মোড চালু আছে। লাইভ AI কুইজ তৈরি করতে অনলাইন মোড সক্রিয় করুন।"
                            } else {
                                "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে API Key যুক্ত করুন অথবা Firebase AI চালু করুন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = textMerge.bodyTextAlign,
                        )
                        OutlinedButton(
                            onClick = onOpenAiSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback(),
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI মোড সেটিংস খুলুন")
                        }
                    }
                }
            } else {
                if (liveQuizState is AiTaskState.Error) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = liveQuizState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                if (isLoading) {
                    AiSuggestionSkeleton(rowCount = 3)
                } else {
                    Button(
                        onClick = { onGenerateQuiz(liveQuizState is AiTaskState.Success || liveQuizState is AiTaskState.Error) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback()
                            .testTag("generate_live_ai_quiz_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (liveQuizState is AiTaskState.Success) {
                                "নতুন ${GuidanceEngine.toBanglaDigits(selectedCount)}টি AI কুইজ তৈরি করুন"
                            } else {
                                "${GuidanceEngine.toBanglaDigits(selectedCount)}টি প্রশ্নের AI কুইজ শুরু করুন"
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuizWeaknessAnalysisCard(
    answeredCount: Int,
    totalCount: Int,
    aiModeStatus: AiModeStatus,
    authActionBusy: Boolean,
    authError: String? = null,
    analysisState: AiTaskState<String>,
    onRequestAnalysis: (Boolean) -> Unit,
    onDismissAnalysis: () -> Unit,
    onSignIn: () -> Unit,
    onDismissAuthError: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
) {
    if (answeredCount == 0 || totalCount == 0) return
    val textMerge = LocalStudyTextMerge.current

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quiz_weakness_analysis_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "কুইজ-পরবর্তী AI দুর্বলতা বিশ্লেষণ",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (!aiModeStatus.isAiActive) {
                Text(
                    text = if (aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। দুর্বলতা বিশ্লেষণ ও পরামর্শ পেতে অনলাইন মোড চালু করুন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত আছে। সেটিংস থেকে Key যোগ করুন অথবা Firebase AI চালু করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
                OutlinedButton(
                    onClick = onOpenAiSettings,
                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                    Text("AI মোড সেটিংস")
                }
            } else {
                when (analysisState) {
                    is AiTaskState.Idle -> {
                        Text(
                            text = if (answeredCount < totalCount) {
                                "এখন পর্যন্ত ${GuidanceEngine.toBanglaDigits(answeredCount)}টি উত্তর দেওয়া হয়েছে—চাইলে এখনি অথবা পুরো কুইজ শেষে AI বিশ্লেষণ দেখতে পারেন।"
                            } else {
                                "আপনার ভুল ও সঠিক উত্তরের ভিত্তিতে AI থেকে দুর্বলতা ও পরবর্তী রিভিশন পরামর্শ নিন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onRequestAnalysis(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("analyze_quiz_weakness_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI দুর্বলতা বিশ্লেষণ দেখুন")
                        }
                    }
                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 2)
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = analysisState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onRequestAnalysis(true) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("আবার চেষ্টা করুন")
                            }
                            TextButton(
                                onClick = onDismissAnalysis,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("বন্ধ করুন")
                            }
                        }
                    }
                    is AiTaskState.Success -> {
                        AnimatedVisibility(
                            visible = true,
                            enter = studyExpandTransition(),
                            exit = studyCollapseTransition(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = analysisState.data,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = textMerge.bodyTextAlign,
                                    modifier = Modifier.padding(textMerge.cardPadding),
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { onRequestAnalysis(true) }) {
                                Text("নতুন বিশ্লেষণ")
                            }
                            TextButton(onClick = onDismissAnalysis) {
                                Text("লুকান")
                            }
                        }
                    }
                }
            }
        }
    }
}
