package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiEngineMode
import com.example.domain.AiModeStatus
import com.example.domain.AiModelSelection
import com.example.domain.AiTaskState
import com.example.domain.ChapterTopicAuditResult
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChapterTopicAiCard(
    chapterId: Long,
    existingTopicCount: Int,
    aiModeStatus: AiModeStatus,
    auditState: AiTaskState<ChapterTopicAuditResult>,
    onSelectEngineMode: (AiEngineMode) -> Unit,
    onSetOfflineMode: (Boolean) -> Unit,
    onSelectModel: (AiModelSelection) -> Unit,
    onRunTopicAudit: (hint: String, forceRefresh: Boolean) -> Unit,
    onToggleExistingReview: (topicId: Long) -> Unit,
    onToggleMissingTopic: (draftId: String) -> Unit,
    onApproveAndSave: () -> Unit,
    onClearAudit: () -> Unit,
    onOpenAiSettings: () -> Unit,
) {
    val textMerge = LocalStudyTextMerge.current
    val semantic = LocalStudySemanticColors.current
    var showModeControls by rememberSaveable(chapterId) { mutableStateOf(false) }
    var focusHint by rememberSaveable(chapterId) { mutableStateOf("") }

    val modePillLabel = when {
        aiModeStatus.preferOfflineMode -> "অফলাইন মোড"
        aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY ->
            "API Key • ${aiModeStatus.modelSelection.shortLabelBn()}"
        else ->
            "Firebase AI • ${aiModeStatus.modelSelection.shortLabelBn()}"
    }

    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chapter_topic_ai_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FactCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "টপিক AI রিচেক ও সাজেশন",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "বিদ্যমান টপিক যাচাই এবং প্রয়োজনীয় নতুন টপিক যোগ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = { showModeControls = !showModeControls },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback()
                        .testTag("topic_ai_mode_toggle_chip"),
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
                            overflow = TextOverflow.Ellipsis,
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
                        .testTag("topic_ai_inline_mode_panel"),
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
                                modifier = Modifier.testTag("topic_ai_open_full_settings"),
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
                                modifier = Modifier.testTag("topic_ai_engine_firebase"),
                            )
                            SelectableChoiceChip(
                                label = "নিজস্ব API Key",
                                selected = !aiModeStatus.preferOfflineMode &&
                                    aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY,
                                onClick = { onSelectEngineMode(AiEngineMode.CUSTOM_API_KEY) },
                                modifier = Modifier.testTag("topic_ai_engine_custom_key"),
                            )
                            SelectableChoiceChip(
                                label = "অফলাইন",
                                selected = aiModeStatus.preferOfflineMode,
                                onClick = { onSetOfflineMode(true) },
                                modifier = Modifier.testTag("topic_ai_engine_offline"),
                            )
                        }

                        if (!aiModeStatus.preferOfflineMode &&
                            aiModeStatus.engineMode == AiEngineMode.CUSTOM_API_KEY &&
                            !aiModeStatus.hasCustomApiKey
                        ) {
                            Text(
                                text = "নিজস্ব Gemini API Key এখনো যোগ করা হয়নি। 'সব সেটিংস' থেকে Key যোগ করুন।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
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
                                    modifier = Modifier.testTag("topic_ai_model_${selection.name}"),
                                )
                            }
                        }
                    }
                }
            }

            if (!aiModeStatus.isAiActive) {
                Text(
                    text = if (aiModeStatus.preferOfflineMode) {
                        "অফলাইন মোড চালু আছে। টপিক রিচেক বা নতুন টপিক যোগ করতে Firebase AI বা নিজস্ব API Key চালু করুন।"
                    } else {
                        "নিজস্ব Gemini API Key মোড নির্বাচিত আছে, তবে Key দেওয়া নেই। উপরের 'সব সেটিংস' থেকে Key যোগ করুন।"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = textMerge.bodyTextAlign,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (aiModeStatus.preferOfflineMode) {
                        Button(
                            onClick = { onSetOfflineMode(false) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("topic_ai_enable_online_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI চালু করুন")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAiSettings,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("AI সেটিংস")
                    }
                }
            } else {
                when (auditState) {
                    is AiTaskState.Idle -> {
                        OutlinedTextField(
                            value = focusHint,
                            onValueChange = { focusHint = it },
                            label = { Text("বিশেষ ফোকাস বা নির্দেশনা (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: বোর্ড সৃজনশীলের জন্য জরুরি টপিক দেখো") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("topic_ai_hint_input"),
                        )
                        Button(
                            onClick = { onRunTopicAudit(focusHint, false) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pressScaleFeedback()
                                .testTag("run_topic_ai_audit_button"),
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (existingTopicCount > 0) {
                                    "টপিক রিচেক ও নতুন টপিক খুঁজুন"
                                } else {
                                    "AI দিয়ে অধ্যায়ের টপিক সাজান"
                                }
                            )
                        }
                    }

                    is AiTaskState.Loading -> {
                        AiSuggestionSkeleton(rowCount = 3)
                    }

                    is AiTaskState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = auditState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = { onRunTopicAudit(focusHint, true) },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("আবার চেষ্টা")
                            }
                            if (!showModeControls) {
                                OutlinedButton(
                                    onClick = { showModeControls = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topic_ai_error_switch_mode_button"),
                                ) {
                                    Text("ইঞ্জিন / মডেল বদলান")
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenAiSettings,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("AI মোড / Key সেটিংস")
                            }
                            TextButton(
                                onClick = onClearAudit,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("বাতিল")
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        val result = auditState.data
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = result.overallSummaryBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = textMerge.bodyTextAlign,
                                modifier = Modifier.padding(10.dp),
                            )
                        }

                        if (result.existingReviews.isNotEmpty()) {
                            Text(
                                text = "বিদ্যমান টপিক রিচেক (${GuidanceEngine.toBanglaDigits(result.existingReviews.size)}টি)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            result.existingReviews.forEach { review ->
                                val canImprove = review.suggestedSubtopicsText.isNotBlank()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (review.applyUpdate) 1.4.dp else 0.85.dp,
                                        color = if (review.applyUpdate) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .pressScaleFeedback(enabled = canImprove)
                                        .clickable(enabled = canImprove) {
                                            onToggleExistingReview(review.topicId)
                                        }
                                        .testTag("topic_audit_review_${review.topicId}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        if (canImprove) {
                                            Checkbox(
                                                checked = review.applyUpdate,
                                                onCheckedChange = { onToggleExistingReview(review.topicId) },
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "সঠিক",
                                                tint = semantic.verifiedFg,
                                                modifier = Modifier
                                                    .padding(top = 4.dp, end = 10.dp, start = 4.dp)
                                                    .size(20.dp),
                                            )
                                        }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = review.originalTitleBn,
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (review.isComplete) {
                                                        semantic.verifiedBg
                                                    } else {
                                                        MaterialTheme.colorScheme.tertiaryContainer
                                                    },
                                                ) {
                                                    Text(
                                                        text = review.statusLabelBn,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (review.isComplete) {
                                                            semantic.verifiedFg
                                                        } else {
                                                            MaterialTheme.colorScheme.onTertiaryContainer
                                                        },
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = review.feedbackBn,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (canImprove) {
                                                Text(
                                                    text = "প্রস্তাবিত উপ-টপিক: ${review.suggestedSubtopicsText}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (result.missingTopics.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.verifiedBg.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "এই অধ্যায়ের মূল টপিকগুলো ইতিমধ্যে তালিকাভুক্ত আছে ✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = semantic.verifiedFg,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        } else {
                            Text(
                                text = "প্রয়োজনীয় নতুন টপিক সাজেশন (${GuidanceEngine.toBanglaDigits(result.missingTopics.size)}টি)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            result.missingTopics.forEach { draft ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = studyCardContainerColor(MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(
                                        width = if (draft.isSelected) 1.4.dp else 0.85.dp,
                                        color = if (draft.isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .pressScaleFeedback()
                                        .clickable { onToggleMissingTopic(draft.id) }
                                        .testTag("topic_audit_missing_${draft.id}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier.padding(10.dp),
                                    ) {
                                        Checkbox(
                                            checked = draft.isSelected,
                                            onCheckedChange = { onToggleMissingTopic(draft.id) },
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = draft.titleBn,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (draft.subtopicsText.isNotBlank()) {
                                                Text(
                                                    text = draft.subtopicsText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (draft.rationaleBn.isNotBlank()) {
                                                Text(
                                                    text = draft.rationaleBn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val selectedChangesCount = remember(result) {
                            result.existingReviews.count { it.applyUpdate } +
                                result.missingTopics.count { it.isSelected }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = onClearAudit,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("বাতিল")
                            }
                            OutlinedButton(
                                onClick = { onRunTopicAudit(focusHint, true) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(),
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "পুনরায় যাচাই", modifier = Modifier.size(16.dp))
                            }
                            Button(
                                enabled = selectedChangesCount > 0,
                                onClick = onApproveAndSave,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .pressScaleFeedback(enabled = selectedChangesCount > 0)
                                    .testTag("approve_topic_audit_button"),
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("সংরক্ষণ (${GuidanceEngine.toBanglaDigits(selectedChangesCount)})")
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
