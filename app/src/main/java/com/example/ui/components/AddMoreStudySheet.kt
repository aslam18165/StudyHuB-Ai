package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.ui.StudyHubUiState
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassBottomSheet
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudySegmentedPillBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyCollapseTransition
import com.example.ui.designsystem.studyExpandTransition
import com.example.ui.formatStudyMinutesBn
import com.example.ui.theme.LocalStudySemanticColors

private val EXTRA_MINUTES_PRESETS = listOf(30, 60, 90, 120)
private val EXTRA_QUICK_PROMPTS = listOf(
    "সহজ ও হালকা ১টি টপিক দাও",
    "বোর্ড ফোকাস অধ্যায়ের বাকি টপিক দাও",
    "বিভিন্ন বিষয় থেকে ১-২টি টপিক যোগ করো",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMoreStudySheet(
    uiState: StudyHubUiState,
    onDismiss: () -> Unit,
    onDismissError: () -> Unit,
    onRequestAiExtra: (extraMinutes: Int, customInstruction: String?) -> Unit,
    onConfirmManualExtra: (wholeChapterIds: Set<Long>, topicIdsByChapter: Map<Long, List<Long>>) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalStudySemanticColors.current
    val planner = uiState.dailyTargetPlanner

    var selectedTab by remember { mutableIntStateOf(0) }
    var extraMinutes by remember { mutableIntStateOf(60) }
    var customInstruction by remember { mutableStateOf("") }

    var selectedSubjectId by remember { mutableStateOf<Long?>(null) }
    val expandedChapterIds = remember { mutableStateMapOf<Long, Boolean>() }
    val selectedWholeChapterIds = remember { mutableStateMapOf<Long, Boolean>() }
    val selectedTopicIds = remember { mutableStateMapOf<Long, Long>() }

    val todayKey = remember { GuidanceEngine.todayDateKey() }
    val activePlan = planner.activePlan?.takeIf { it.dateKey == todayKey }
    val alreadyTargetedTopicIds = remember(activePlan) {
        activePlan?.plannedChapters.orEmpty().flatMap { it.targetTopicIds }.toSet()
    }
    val alreadyPlannedChapterIds = remember(activePlan) {
        activePlan?.plannedChapters.orEmpty().map { it.chapterId }.toSet()
    }
    val topicsByChapter = remember(uiState.topics) { uiState.topics.groupBy { it.chapterId } }
    val subjectsById = remember(uiState.subjects) { uiState.subjects.associateBy { it.id } }
    val incompleteChapters = remember(uiState.chapters, selectedSubjectId) {
        uiState.chapters.filter { ch ->
            !ch.isCompleted && (selectedSubjectId == null || ch.subjectId == selectedSubjectId)
        }
    }

    StudyGlassBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("add_more_study_sheet"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "আজকে আমি আরো পড়তে চাই",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "AI দিয়ে নতুন পড়া যোগ করুন অথবা নিজে বিষয়-টপিক বেছে নিন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন")
                }
            }

            StudySegmentedPillBar(
                items = listOf(0, 1),
                selectedItem = selectedTab,
                labelProvider = { tab ->
                    if (tab == 0) {
                        if (uiState.aiModeStatus.isAiActive) "AI দিয়ে সাজান" else "স্মার্ট সাজেশন"
                    } else {
                        "নিজে বাছাই করুন"
                    }
                },
                testTagProvider = { tab ->
                    if (tab == 0) "extra_study_tab_ai" else "extra_study_tab_manual"
                },
                onSelect = { selectedTab = it },
            )

            if (selectedTab == 0) {
                StudyGlassCard(
                    cornerRadius = 20.dp,
                    baseColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Text(
                            text = "আরও কত সময় পড়তে চান?",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EXTRA_MINUTES_PRESETS.forEach { mins ->
                                SelectableChoiceChip(
                                    label = "+${formatStudyMinutesBn(mins)}",
                                    selected = extraMinutes == mins,
                                    onClick = { extraMinutes = mins },
                                    modifier = Modifier.testTag("extra_minutes_$mins"),
                                )
                            }
                        }

                        if (uiState.aiModeStatus.isAiActive) {
                            Text(
                                text = "পছন্দ অনুযায়ী নির্দেশ (ঐচ্ছিক)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(
                                    items = EXTRA_QUICK_PROMPTS,
                                    key = { it },
                                    contentType = { "extra_prompt_chip" },
                                ) { prompt ->
                                    SelectableChoiceChip(
                                        label = prompt,
                                        selected = customInstruction == prompt,
                                        onClick = { customInstruction = prompt },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = customInstruction,
                                onValueChange = { customInstruction = it },
                                placeholder = { Text("যেমন: হিসাববিজ্ঞান ২য় অধ্যায়ের বাকি টপিক দাও...") },
                                singleLine = true,
                                enabled = !planner.isGeneratingExtra,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("extra_ai_instruction_input"),
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = semantic.aiBg.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    text = "অফলাইন মোডেও আপনার বাকি অধ্যায় ও টপিক থেকে ১–২টি উপযোগী অংশ স্বয়ংক্রিয়ভাবে যোগ হবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.aiFg,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                if (planner.isGeneratingExtra) {
                    AiSuggestionSkeleton(rowCount = 2)
                }

                if (planner.extraErrorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = planner.extraErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "বন্ধ করুন",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Button(
                    enabled = !planner.isGeneratingExtra,
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        onRequestAiExtra(extraMinutes, customInstruction.ifBlank { null })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(enabled = !planner.isGeneratingExtra)
                        .testTag("confirm_extra_ai_study_button"),
                ) {
                    if (planner.isGeneratingExtra) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("নতুন পড়া খোঁজা হচ্ছে...")
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("আজকের টার্গেটে নতুন পড়া যোগ করুন")
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item(key = "all_subjects_chip", contentType = "subject_chip") {
                        SelectableChoiceChip(
                            label = "সব বিষয়",
                            selected = selectedSubjectId == null,
                            onClick = { selectedSubjectId = null },
                        )
                    }
                    items(
                        items = uiState.subjects,
                        key = { it.id },
                        contentType = { "subject_chip" },
                    ) { sub ->
                        SelectableChoiceChip(
                            label = "${sub.nameBn} (${sub.paperLabel})",
                            selected = selectedSubjectId == sub.id,
                            onClick = { selectedSubjectId = sub.id },
                        )
                    }
                }

                if (incompleteChapters.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.CheckCircle,
                        title = "অসমাপ্ত অধ্যায় বাকি নেই",
                        subtitle = "এই বিষয়ের সব অধ্যায় ইতিমধ্যে সম্পন্ন হয়েছে।",
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                    ) {
                        items(
                            items = incompleteChapters,
                            key = { it.id },
                            contentType = { "manual_chapter_item" },
                        ) { ch ->
                            val sub = subjectsById[ch.subjectId]
                            val pendingTopics = remember(topicsByChapter, ch.id) {
                                topicsByChapter[ch.id].orEmpty().filter { !it.isCompleted }
                            }
                            val isExpanded = expandedChapterIds[ch.id] == true
                            val isWholeSelected = selectedWholeChapterIds[ch.id] == true
                            val chosenTopicsInCh = pendingTopics.count { selectedTopicIds.containsKey(it.id) }
                            val alreadyInToday = ch.id in alreadyPlannedChapterIds

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isWholeSelected || chosenTopicsInCh > 0) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                },
                                border = BorderStroke(
                                    if (isWholeSelected || chosenTopicsInCh > 0) 1.2.dp else 0.85.dp,
                                    if (isWholeSelected || chosenTopicsInCh > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Checkbox(
                                            checked = isWholeSelected,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    selectedWholeChapterIds[ch.id] = true
                                                } else {
                                                    selectedWholeChapterIds.remove(ch.id)
                                                }
                                            },
                                            modifier = Modifier.testTag("manual_chapter_check_${ch.id}"),
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    if (pendingTopics.isNotEmpty()) {
                                                        expandedChapterIds[ch.id] = !isExpanded
                                                    } else if (isWholeSelected) {
                                                        selectedWholeChapterIds.remove(ch.id)
                                                    } else {
                                                        selectedWholeChapterIds[ch.id] = true
                                                    }
                                                }
                                                .padding(horizontal = 4.dp),
                                        ) {
                                            Text(
                                                text = "${sub?.nameBn ?: ""} • অধ্যায় ${GuidanceEngine.toBanglaDigits(ch.chapterNumber)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = ch.titleBn,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val metaText = buildString {
                                                if (pendingTopics.isNotEmpty()) {
                                                    append("বাকি ${GuidanceEngine.toBanglaDigits(pendingTopics.size)}টি টপিক")
                                                } else {
                                                    append("মূল অধ্যায়")
                                                }
                                                if (alreadyInToday) append(" • আজকের তালিকায় আছে")
                                            }
                                            Text(
                                                text = metaText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (pendingTopics.isNotEmpty()) {
                                            IconButton(
                                                onClick = { expandedChapterIds[ch.id] = !isExpanded },
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                    contentDescription = "টপিক তালিকা দেখুন",
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = isExpanded && pendingTopics.isNotEmpty(),
                                        enter = studyExpandTransition(),
                                        exit = studyCollapseTransition(),
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 4.dp),
                                        ) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            pendingTopics.forEach { topic ->
                                                val topicChecked = selectedTopicIds.containsKey(topic.id)
                                                val topicInToday = topic.id in alreadyTargetedTopicIds
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            if (topicChecked) {
                                                                selectedTopicIds.remove(topic.id)
                                                            } else {
                                                                selectedTopicIds[topic.id] = ch.id
                                                            }
                                                        }
                                                        .padding(vertical = 2.dp),
                                                ) {
                                                    Checkbox(
                                                        checked = topicChecked,
                                                        onCheckedChange = { checked ->
                                                            if (checked) {
                                                                selectedTopicIds[topic.id] = ch.id
                                                            } else {
                                                                selectedTopicIds.remove(topic.id)
                                                            }
                                                        },
                                                    )
                                                    Text(
                                                        text = if (topicInToday) "${topic.titleBn} (তালিকায় আছে)" else topic.titleBn,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        modifier = Modifier.weight(1f),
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

                val selectedChaptersCount = selectedWholeChapterIds.size
                val selectedTopicsCount = selectedTopicIds.size
                val hasSelection = selectedChaptersCount > 0 || selectedTopicsCount > 0

                Button(
                    enabled = hasSelection,
                    shape = RoundedCornerShape(16.dp),
                    onClick = {
                        val groupedTopics = mutableMapOf<Long, MutableList<Long>>()
                        selectedTopicIds.forEach { (tid, chId) ->
                            groupedTopics.getOrPut(chId) { mutableListOf() }.add(tid)
                        }
                        onConfirmManualExtra(selectedWholeChapterIds.keys.toSet(), groupedTopics)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .pressScaleFeedback(enabled = hasSelection)
                        .testTag("confirm_extra_manual_study_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (!hasSelection) {
                            "অধ্যায় বা টপিক নির্বাচন করুন"
                        } else {
                            "নির্বাচিত পড়া যোগ করুন (${GuidanceEngine.toBanglaDigits(selectedChaptersCount)} অধ্যায়, ${GuidanceEngine.toBanglaDigits(selectedTopicsCount)} টপিক)"
                        },
                    )
                }
            }
        }
    }
}
