package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.StudyHubUiState
import com.example.ui.designsystem.LocalStudyMotionConfig
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.springSpec
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.designsystem.tweenSpec
import com.example.ui.formatStudyMinutesBn
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge
import kotlin.math.roundToInt

private val QUICK_TIME_PRESETS_MIN = listOf(60, 120, 180, 240)
private val CHAT_QUICK_PROMPTS = listOf(
    "আজ শুধু ২টি বিষয় পড়তে চাই",
    "বোর্ড ফোকাস অধ্যায় আগে দাও",
    "আজ হালকা রিভিশন রুটিন দাও",
    "হিসাববিজ্ঞান ও ব্যবস্থাপনা বেশি রাখো",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyTargetPlannerCard(
    uiState: StudyHubUiState,
    onApplyStudyMinutes: (Int) -> Unit,
    onSendChatMessage: (String) -> Unit,
    onResetCustomPlan: () -> Unit,
    onDismissError: () -> Unit,
    onSignIn: () -> Unit = {},
    onDismissAuthError: () -> Unit = {},
    onOpenAiSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val planner = uiState.dailyTargetPlanner
    val guidance = uiState.dailyStudyGuidance
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current
    val savedMinutes = uiState.preferences.dailyStudyMinutes ?: 120

    var sliderMinutes by remember { mutableIntStateOf(savedMinutes) }
    var cardExpanded by rememberSaveable { mutableStateOf(false) }
    var chatExpanded by rememberSaveable { mutableStateOf(false) }
    var chatInput by remember { mutableStateOf("") }

    LaunchedEffect(savedMinutes) {
        sliderMinutes = savedMinutes
    }

    LaunchedEffect(planner.errorMessage, planner.isPlanning) {
        if (planner.errorMessage != null || planner.isPlanning) {
            cardExpanded = true
        }
    }

    val motion = LocalStudyMotionConfig.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_target_planner_card"),
    ) {
        StudyGlassCard(
            cornerRadius = 24.dp,
            onClick = { cardExpanded = !cardExpanded },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (cardExpanded) textMerge.sectionSpacing else 0.dp),
                modifier = Modifier.padding(
                    horizontal = textMerge.cardPadding,
                    vertical = if (cardExpanded) textMerge.cardPadding else 14.dp,
                ),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (guidance.isAiPlanned) semantic.aiBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (guidance.isAiPlanned) semantic.aiFg else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "প্রতিদিনের টার্গেট ও AI প্ল্যানার",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (cardExpanded) {
                                    "পড়ার সময় ঠিক করুন বা AI-এর সাথে কথা বলে বদলান"
                                } else {
                                    guidance.headlineBn
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cardExpanded) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (guidance.isAiPlanned) semantic.aiBg else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = if (guidance.isAiPlanned) {
                                    "AI • ${formatStudyMinutesBn(savedMinutes)}"
                                } else {
                                    formatStudyMinutesBn(savedMinutes)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (guidance.isAiPlanned) semantic.aiFg else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                        val plannerChevronRotation by animateFloatAsState(
                            targetValue = if (cardExpanded) 180f else 0f,
                            animationSpec = motion.springSpec(),
                            label = "planner_chevron",
                        )
                        IconButton(
                            onClick = { cardExpanded = !cardExpanded },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("toggle_daily_target_expand_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = if (cardExpanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = plannerChevronRotation },
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = cardExpanded,
                    enter = studyExpandTransition(),
                    exit = studyCollapseTransition(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (guidance.isAiPlanned) {
                                TextButton(
                                    onClick = onResetCustomPlan,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reset_ai_daily_plan_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("স্বাভাবিক রুটিন")
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (chatExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .studyInteractiveSurface(
                                        shape = CircleShape,
                                        pressedScale = 0.96f,
                                        onClick = { chatExpanded = !chatExpanded },
                                    )
                                    .testTag("toggle_daily_planner_chat_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Icon(
                                        imageVector = if (chatExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.Chat,
                                        contentDescription = "AI চ্যাট খুলুন",
                                        tint = if (chatExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = if (chatExpanded) "চ্যাট বন্ধ" else "AI চ্যাট",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (chatExpanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)),
                            border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = guidance.headlineBn,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = guidance.summaryBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = textMerge.bodyTextAlign,
                                )
                                if (guidance.dailyPaceNoteBn.isNotBlank() && guidance.dailyPaceNoteBn != guidance.summaryBn) {
                                    Text(
                                        text = guidance.dailyPaceNoteBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = textMerge.bodyTextAlign,
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "আজ আমি পড়তে পারব",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = formatStudyMinutesBn(sliderMinutes),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                QUICK_TIME_PRESETS_MIN.forEach { presetMin ->
                                    val selected = sliderMinutes == presetMin
                                    SelectableChoiceChip(
                                        label = formatStudyMinutesBn(presetMin),
                                        selected = selected,
                                        onClick = {
                                            sliderMinutes = presetMin
                                            onApplyStudyMinutes(presetMin)
                                        },
                                        modifier = Modifier.testTag("daily_time_preset_$presetMin"),
                                    )
                                }
                            }

                            Slider(
                                value = sliderMinutes.toFloat().coerceIn(30f, 480f),
                                onValueChange = { raw ->
                                    val snapped = ((raw / 30f).roundToInt() * 30).coerceIn(30, 480)
                                    sliderMinutes = snapped
                                },
                                onValueChangeFinished = {
                                    onApplyStudyMinutes(sliderMinutes)
                                },
                                valueRange = 30f..480f,
                                steps = 14,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_study_time_slider"),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "৩০ মিনিট – ৮ ঘণ্টা",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    enabled = !planner.isPlanning,
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { onApplyStudyMinutes(sliderMinutes) },
                                    modifier = Modifier
                                        .pressScaleFeedback()
                                        .testTag("apply_daily_time_ai_button"),
                                ) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI দিয়ে টার্গেট সেট")
                                }
                            }
                        }

                        if (planner.errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Text(
                                            text = planner.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = onDismissError,
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "বন্ধ করুন",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    if (!uiState.aiModeStatus.isAiActive) {
                                        OutlinedButton(
                                            onClick = onOpenAiSettings,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text("AI ও অফলাইন মোড সেটিংস")
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = chatExpanded,
                            enter = studyExpandTransition(),
                            exit = studyCollapseTransition(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Text(
                                    text = "AI-কে বলুন আজ কী পড়তে চান বা বাদ দিতে চান",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        items = CHAT_QUICK_PROMPTS,
                                        key = { it },
                                        contentType = { "planner_quick_prompt" },
                                    ) { prompt ->
                                        SelectableChoiceChip(
                                            label = prompt,
                                            selected = false,
                                            onClick = { onSendChatMessage(prompt) },
                                        )
                                    }
                                }

                                if (planner.chatMessages.isNotEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        planner.chatMessages.takeLast(6).forEach { msg ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = if (msg.isUser) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        semantic.aiBg
                                                    },
                                                    modifier = Modifier.fillMaxWidth(0.88f),
                                                ) {
                                                    Text(
                                                        text = msg.text,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (msg.isUser) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            semantic.aiFg
                                                        },
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    OutlinedTextField(
                                        value = chatInput,
                                        onValueChange = { chatInput = it },
                                        placeholder = { Text("যেমন: আজ শুধু ২টি বই পড়তে চাই...") },
                                        singleLine = true,
                                        enabled = !planner.isPlanning,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                val msg = chatInput.trim()
                                                if (msg.isNotEmpty()) {
                                                    chatInput = ""
                                                    onSendChatMessage(msg)
                                                }
                                            },
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("daily_planner_chat_input"),
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .studyInteractiveSurface(
                                                shape = CircleShape,
                                                enabled = !planner.isPlanning && chatInput.isNotBlank(),
                                                onClick = {
                                                    val msg = chatInput.trim()
                                                    if (msg.isNotEmpty()) {
                                                        chatInput = ""
                                                        onSendChatMessage(msg)
                                                    }
                                                },
                                            )
                                            .testTag("daily_planner_chat_send_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                                contentDescription = "পাঠান",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp),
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

        AnimatedVisibility(
            visible = planner.isPlanning,
            enter = fadeIn(motion.tweenSpec(180)),
            exit = fadeOut(motion.tweenSpec(180)),
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(24.dp))
                .testTag("daily_target_in_card_loading"),
        ) {
            DailyTargetCardLoadingScreen(statusText = planner.planningStatusBn)
        }
    }
}

@Composable
private fun DailyTargetCardLoadingScreen(statusText: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
            .clickable(enabled = false) {}
            .padding(24.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(60.dp),
                    strokeWidth = 3.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Text(
                text = "AI ডেইলি টার্গেট সেট করছে...",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = statusText.ifBlank { "আপনার নির্ধারিত সময় অনুযায়ী আজকের অধ্যায় সাজানো হচ্ছে..." },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
