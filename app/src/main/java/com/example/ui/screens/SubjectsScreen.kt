package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.domain.SubjectWithStats
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AddSubjectDialog
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectDifficultyBadge
import com.example.ui.components.SubjectListSkeleton
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyCircularGlassButton
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyMetricBentoTile
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.pressScaleFeedback
import com.example.ui.designsystem.studyCardBorder
import com.example.ui.designsystem.studyCardContainerColor
import com.example.ui.designsystem.studyInteractiveSurface
import com.example.ui.theme.LocalStudyTextMerge

private val SUBJECT_FILTERS = listOf("সবগুলো", "১ম পত্র", "২য় পত্র", "ব্যবসায় শিক্ষা", "আবশ্যিক")

@Composable
fun SubjectsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onOpenSubject: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMySubjects: () -> Unit,
    bottomContentPadding: Dp = 114.dp,
) {
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    val subjectsSugState = uiState.suggestionStateFor(AiSuggestionSurface.SUBJECTS)

    val filteredSubjects = remember(uiState.subjectsWithStats, selectedFilter, searchQuery) {
        val query = searchQuery.trim().lowercase()
        uiState.subjectsWithStats.filter { item ->
            val sub = item.subject
            val matchesFilter = when (selectedFilter) {
                "সবগুলো" -> true
                "১ম পত্র" -> sub.paperLabel.contains("১ম")
                "২য় পত্র" -> sub.paperLabel.contains("২য়")
                "ব্যবসায় শিক্ষা" -> sub.category == "ব্যবসায় শিক্ষা"
                "আবশ্যিক" -> sub.category == "আবশ্যিক" || sub.paperLabel == "আবশ্যিক"
                else -> true
            }
            val matchesQuery = query.isEmpty() ||
                sub.nameBn.lowercase().contains(query) ||
                sub.paperLabel.lowercase().contains(query) ||
                sub.codeLabel.lowercase().contains(query)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("নতুন বিষয়", fontWeight = FontWeight.Bold) },
                modifier = Modifier
                    .padding(bottom = maxOf(0.dp, bottomContentPadding - 18.dp))
                    .pressScaleFeedback()
                    .testTag("add_subject_fab"),
            )
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("subjects_screen"),
        ) {
            val twoColumns = maxWidth >= 580.dp
            val textMerge = LocalStudyTextMerge.current
            val rows = remember(filteredSubjects, twoColumns) {
                if (twoColumns) filteredSubjects.chunked(2) else filteredSubjects.map { listOf(it) }
            }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomContentPadding + 78.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(textMerge.cardSpacing),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "subjects_header", contentType = "header") {
                    StudyModernTopBar(
                        title = "বিষয়সমূহ",
                        subtitle = "${GuidanceEngine.toBanglaDigits(uiState.subjectsWithStats.size)}টি বিষয় সক্রিয়",
                        trailing = {
                            Surface(
                                shape = CircleShape,
                                color = studyCardContainerColor(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
                                border = studyCardBorder(fallbackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .studyInteractiveSurface(
                                        shape = CircleShape,
                                        onClick = onOpenMySubjects,
                                    )
                                    .testTag("manage_subjects_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "পরিচালনা",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            StudyCircularGlassButton(
                                icon = Icons.Outlined.Search,
                                contentDescription = "সার্চ",
                                onClick = onOpenSearch,
                            )
                            InfoIconButton(onClick = { showInfoDialog = true })
                        },
                    )
                }

                if (!uiState.isSeeded) {
                    item(key = "subjects_skeleton", contentType = "skeleton") {
                        SubjectListSkeleton()
                    }
                } else {
                    item(key = "subjects_bento_summary", contentType = "bento_metrics") {
                        val stats = uiState.summaryStats
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            StudyMetricBentoTile(
                                icon = Icons.Outlined.MenuBook,
                                value = GuidanceEngine.toBanglaDigits(stats.totalSubjects),
                                label = "মোট বই",
                                modifier = Modifier.weight(1f),
                            )
                            StudyMetricBentoTile(
                                icon = Icons.Outlined.CheckCircleOutline,
                                value = "${GuidanceEngine.toBanglaDigits(stats.completedChapters)}/${GuidanceEngine.toBanglaDigits(stats.totalChapters)}",
                                label = "সম্পন্ন অধ্যায়",
                                tint = MaterialTheme.colorScheme.secondary,
                                containerTint = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            StudyMetricBentoTile(
                                icon = Icons.Outlined.Timeline,
                                value = "${GuidanceEngine.toBanglaDigits(stats.overallPercent)}%",
                                label = "গড় প্রস্তুতি",
                                tint = MaterialTheme.colorScheme.tertiary,
                                containerTint = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "subjects_search", contentType = "search_bar") {
                        StudyGlassCard(cornerRadius = 20.dp) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("বিষয়ের নাম বা কোড লিখে খুঁজুন...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("subjects_search_input"),
                            )
                        }
                    }

                    item(key = "subjects_filters_and_ai", contentType = "filter_bar") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SUBJECT_FILTERS, key = { it }, contentType = { "subject_filter_chip" }) { filter ->
                                    SelectableChoiceChip(
                                        label = filter,
                                        selected = selectedFilter == filter,
                                        onClick = { selectedFilter = filter },
                                        modifier = Modifier.testTag("subject_filter_$filter"),
                                    )
                                }
                            }
                            StudyGlassCard(cornerRadius = 18.dp) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "বই বিশ্লেষণ করে বাকি বিষয় খুঁজুন",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AiSuggestionButton(
                                        label = "AI Suggestion",
                                        isLoading = subjectsSugState is AiTaskState.Loading,
                                        onClick = { viewModel.requestContextualAiSuggestions(AiSuggestionSurface.SUBJECTS) },
                                        testTag = "subjects_ai_suggestion_button",
                                    )
                                }
                            }
                            if (subjectsSugState is AiTaskState.Loading) {
                                AiSuggestionSkeleton(rowCount = 2)
                            } else {
                                AiSuggestionPreviewCard(
                                    state = subjectsSugState,
                                    onRefresh = {
                                        viewModel.requestContextualAiSuggestions(
                                            surface = AiSuggestionSurface.SUBJECTS,
                                            forceRefresh = true,
                                        )
                                    },
                                    onDismiss = { viewModel.dismissContextualAiSuggestions(AiSuggestionSurface.SUBJECTS) },
                                    onApplyItem = { item ->
                                        viewModel.applyContextualAiSuggestion(AiSuggestionSurface.SUBJECTS, item)
                                    },
                                    testTagPrefix = "subjects",
                                )
                            }
                        }
                    }

                    if (rows.isEmpty()) {
                        item(key = "subjects_empty", contentType = "empty_card") {
                            EmptyStateCard(
                                icon = Icons.Outlined.MenuBook,
                                title = "কোনো বিষয় পাওয়া যায়নি",
                                subtitle = "ফিল্টার পরিবর্তন করুন অথবা 'নতুন বিষয়' বাটনে চাপ দিয়ে যুক্ত করুন।",
                            )
                        }
                    } else {
                        items(
                            items = rows,
                            key = { it.first().subject.id },
                            contentType = { "subject_row" },
                        ) { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowItems.forEach { stat ->
                                    SubjectCardItem(
                                        stat = stat,
                                        onClick = { onOpenSubject(stat.subject.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (twoColumns && rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    AddSubjectDialog(
        open = showAddDialog,
        onDismiss = { showAddDialog = false },
        onConfirm = { name, paper, category, code ->
            viewModel.addSubject(name, paper, category, code)
            showAddDialog = false
        },
        onConfirmWithDifficulty = { name, paper, category, code, diff ->
            viewModel.addSubject(name, paper, category, code, diff)
            showAddDialog = false
        },
        aiSuggestionState = subjectsSugState,
        onRequestAiSuggestions = {
            viewModel.requestContextualAiSuggestions(AiSuggestionSurface.SUBJECTS)
        },
        onApplyAiSuggestion = { item ->
            viewModel.applyContextualAiSuggestion(AiSuggestionSurface.SUBJECTS, item)
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "বিষয় তালিকা নির্দেশিকা",
        items = listOf(
            "অগ্রগতি হিসাব" to "প্রতিটি বিষয়ের টপিক বা অধ্যায় সম্পন্ন করার সাথে সাথে অগ্রগতি শতকরা (%) আপডেট হয়।",
            "নতুন বিষয়" to "নিচের 'নতুন বিষয়' বাটনে ট্যাপ করে ঐচ্ছিক বা অতিরিক্ত বিষয় যোগ করতে পারবেন।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectCardItem(
    stat: SubjectWithStats,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sub = stat.subject
    val textMerge = LocalStudyTextMerge.current
    StudyGlassCard(
        cornerRadius = 22.dp,
        elevatedDepth = false,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("subject_card_${sub.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(textMerge.sectionSpacing),
            modifier = Modifier.padding(textMerge.cardPadding),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PaperBadge(label = sub.paperLabel)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = studyCardContainerColor(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "কোড: ${sub.codeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                SubjectDifficultyBadge(
                    difficulty = stat.effectiveDifficulty,
                    autoAdjusted = stat.isDifficultyAutoAdjusted,
                )
            }
            Text(
                text = sub.nameBn,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            LabeledProgressBar(
                progress = stat.progressFraction,
                percent = stat.progressPercent,
                label = "অধ্যায় ${GuidanceEngine.toBanglaDigits(stat.completedChapters)}/${GuidanceEngine.toBanglaDigits(stat.totalChapters)} • টপিক ${GuidanceEngine.toBanglaDigits(stat.completedTopics)}/${GuidanceEngine.toBanglaDigits(stat.totalTopics)}",
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "নোট ${GuidanceEngine.toBanglaDigits(stat.notesCount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "বুকমার্ক ${GuidanceEngine.toBanglaDigits(stat.bookmarkedChapters)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
