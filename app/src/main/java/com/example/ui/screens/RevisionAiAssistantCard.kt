package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ChapterEntity
import com.example.data.local.GuidanceEngine
import com.example.domain.AiEngineMode
import com.example.domain.AiModeStatus
import com.example.domain.AiModelSelection
import com.example.domain.AiTaskState
import com.example.domain.RevisionAiGuideResult
import com.example.domain.RevisionScopeMode
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevisionAiAssistantCard(
    scopeMode: RevisionScopeMode,
    targetScopeLabel: String,
    availableChapters: List<ChapterEntity>,
    selectedChapterId: Long?,
    onSelectChapterForAi: (Long) -> Unit,
    aiModeStatus: AiModeStatus,
    guideState: AiTaskState<RevisionAiGuideResult>,
    onSelectEngineMode: (AiEngineMode) -> Unit,
    onSetOfflineMode: (Boolean) -> Unit,
    onSelectModel: (AiModelSelection) -> Unit,
    onGenerateGuide: (hint: String, forceRefresh: Boolean) -> Unit,
    onClearGuide: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    var showModeControls by rememberSaveable { mutableStateOf(false) }
    var showChapterPicker by rememberSaveable { mutableStateOf(false) }
    var focusHint by rememberSaveable(scopeMode) { mutableStateOf("") }
    val revealedAnswers = remember { mutableStateMapOf<Int, Boolean>() }

    val modePillLabel = when {
        aiModeStatus.preferOfflineMode -> "অফলাইন"
        aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY ->
            "API Key • ${aiModeStatus.modelSelection.shortLabelBn()}"
        else ->
            "Firebase AI • ${aiModeStatus.modelSelection.shortLabelBn()}"
    }

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("revision_ai_assistant_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                "অধ্যায়ভিত্তিক AI রিভিশন"
                            } else {
                                "বই ভিত্তিক AI রিভিশন"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = targetScopeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    onClick = { showModeControls = !showModeControls },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("revision_ai_mode_toggle_chip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = modePillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = if (showModeControls) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showModeControls) "AI মোড লুকান" else "AI মোড দেখুন",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (scopeMode == RevisionScopeMode.CHAPTER_WISE && availableChapters.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "লক্ষ্য অধ্যায় পরিবর্তন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { showChapterPicker = !showChapterPicker },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("revision_ai_pick_chapter_toggle"),
                    ) {
                        Text(
                            text = if (showChapterPicker) "তালিকা বন্ধ" else "অধ্যায় বাছুন",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showChapterPicker,
                    enter = studyExpandTransition(),
                    exit = studyCollapseTransition(),
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(
                            items = availableChapters,
                            key = { "ai_pick_${it.id}" },
                            contentType = { "ai_pick_chapter_chip" },
                        ) { ch ->
                            SelectableChoiceChip(
                                label = "${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}. ${ch.titleBn}",
                                selected = ch.id == selectedChapterId,
                                onClick = {
                                    onSelectChapterForAi(ch.id)
                                    showChapterPicker = false
                                },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showModeControls,
                enter = studyExpandTransition(),
                exit = studyCollapseTransition(),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("revision_ai_inline_mode_panel"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "AI ইঞ্জিন ও মোড",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(
                                onClick = onOpenAiSettings,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("revision_ai_open_settings"),
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সব সেটিংস", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SelectableChoiceChip(
                                label = "Firebase AI",
                                selected = !aiModeStatus.preferOfflineMode &&
                                    aiModeStatus.engineMode == AiEngineMode.FIREBASE_AI_LOGIC,
                                onClick = { onSelectEngineMode(AiEngineMode.FIREBASE_AI_LOGIC) },
                            )
                            SelectableChoiceChip(
                                label = "নিজস্ব API Key",
                                selected = !aiModeStatus.preferOfflineMode &&
                                    aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY,
                                onClick = { onSelectEngineMode(AiEngineMode.CUSTOM_API_KEY) },
                            )
                            SelectableChoiceChip(
                                label = "অফলাইন",
                                selected = aiModeStatus.preferOfflineMode,
                                onClick = { onSetOfflineMode(true) },
                            )
                        }

                        Text(
                            text = "মডেল নির্বাচন",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AiModelSelection.entries.forEach { selection ->
                                SelectableChoiceChip(
                                    label = selection.shortLabelBn(),
                                    selected = aiModeStatus.modelSelection == selection,
                                    onClick = { onSelectModel(selection) },
                                )
                            }
                        }
                    }
                }
            }

            if (!aiModeStatus.isAiActive) {
                Text(
                    text = if (aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। AI রিভিশন শিট ও রিকল প্রশ্নোত্তর পেতে অনলাইন মোড চালু করুন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত, তবে Key দেওয়া নেই। 'সব সেটিংস' থেকে Key দিন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (aiModeStatus.preferOfflineMode) {
                        Button(
                            onClick = { onSetOfflineMode(false) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("revision_ai_enable_online"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI চালু করুন")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAiSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .pressScaleFeedback(),
                    ) {
                        Text("AI সেটিংস")
                    }
                }
            } else {
                when (guideState) {
                    is AiTaskState.Idle -> {
                        OutlinedTextField(
                            value = focusHint,
                            onValueChange = { focusHint = it },
                            label = { Text("রিভিশন ফোকাস বা নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = {
                                Text(
                                    if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                        "যেমন: মূল সূত্র ও সৃজনশীল অংশ দ্রুত ঝালাই করো"
                                    } else {
                                        "যেমন: পরীক্ষার আগে ২ দিনের বই রিভিশন ক্রম সাজাও"
                                    },
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("revision_ai_hint_input"),
                        )
                        Button(
                            onClick = {
                                revealedAnswers.clear()
                                onGenerateGuide(focusHint, false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("revision_ai_generate_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (scopeMode == RevisionScopeMode.CHAPTER_WISE) {
                                    "AI অধ্যায় রিভিশন শিট তৈরি করুন"
                                } else {
                                    "AI বই ভিত্তিক রিভিশন গাইড তৈরি করুন"
                                },
                            )
                        }
                    }

                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 3)
                    }

                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = guideState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onGenerateGuide(focusHint, true) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("আবার চেষ্টা")
                                    }
                                    OutlinedButton(
                                        onClick = { showModeControls = true },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text("ইঞ্জিন / মডেল বদলান")
                                    }
                                }
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        val guide = guideState.data
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.testTag("revision_ai_result_box"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Text(
                                        text = guide.headlineBn,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = guide.priorityFocusBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = textMerge.bodyTextAlign,
                                    )
                                }
                            }

                            if (guide.keyTakeaways.isNotEmpty()) {
                                Text(
                                    text = "মূল রিভিশন পয়েন্টসমূহ",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    guide.keyTakeaways.forEachIndexed { index, point ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(10.dp),
                                            ) {
                                                Text(
                                                    text = "${GuidanceEngine.toBanglaDigits(index + 1)}.",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = point,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    textAlign = textMerge.bodyTextAlign,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (guide.selfCheckPrompts.isNotEmpty()) {
                                Text(
                                    text = "অ্যাক্টিভ রিকল যাচাই (ট্যাপ করে উত্তর দেখুন)",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                guide.selfCheckPrompts.forEachIndexed { idx, item ->
                                    val isRevealed = revealedAnswers[idx] == true
                                    val itemShape = RoundedCornerShape(14.dp)
                                    Surface(
                                        shape = itemShape,
                                        color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .studyInteractiveSurface(
                                                shape = itemShape,
                                                onClick = { revealedAnswers[idx] = !isRevealed },
                                            )
                                            .testTag("revision_recall_item_$idx"),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "প্রশ্ন ${GuidanceEngine.toBanglaDigits(idx + 1)}: ${item.questionBn}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = if (isRevealed) "উত্তর লুকান" else "উত্তর দেখুন",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            AnimatedVisibility(
                                                visible = isRevealed,
                                                enter = studyExpandTransition(),
                                                exit = studyCollapseTransition(),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    Text(
                                                        text = "উত্তর: ${item.answerBn}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(8.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (guide.examTrapTipBn.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "পরীক্ষার সতর্কতা: ${guide.examTrapTipBn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        revealedAnswers.clear()
                                        onGenerateGuide(focusHint, true)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .pressScaleFeedback(),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("নতুন করে সাজান")
                                }
                                TextButton(
                                    onClick = onClearGuide,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("বন্ধ করুন")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun AiModelSelection.shortLabelBn(): String = when (this) {
    AiModelSelection.AUTO -> "অটো"
    AiModelSelection.GEMINI_4_HYDROGEN -> "4 Hydrogen"
    AiModelSelection.GEMINI_3_8_FLASH -> "3.8 Flash"
    AiModelSelection.GEMINI_3_5_FLASH_LITE -> "3.5 Lite"
    AiModelSelection.GEMINI_4_ARGON -> "4 Argon"
}
