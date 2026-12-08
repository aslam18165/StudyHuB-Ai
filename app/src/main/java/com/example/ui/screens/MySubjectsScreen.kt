package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.example.data.local.GuidanceEngine
import com.example.data.local.SubjectEntity
import com.example.domain.AiSuggestionSurface
import com.example.domain.AiTaskState
import com.example.ui.StudyHubUiState
import com.example.ui.StudyHubViewModel
import com.example.ui.components.AddSubjectDialog
import com.example.ui.components.AiSuggestionButton
import com.example.ui.components.AiSuggestionPreviewCard
import com.example.ui.components.AiSuggestionSkeleton
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.PaperBadge
import com.example.ui.components.StudyInfoDialog
import com.example.ui.components.SubjectDifficultyBadge
import com.example.ui.components.SubjectDifficultySelectorRow
import com.example.ui.components.SubjectListSkeleton
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassCard
import com.example.ui.designsystem.StudyModernTopBar
import com.example.ui.designsystem.pressScaleFeedback

private val MY_SUBJECT_FILTERS = listOf("সবগুলো", "১ম পত্র", "২য় পত্র", "ব্যবসায় শিক্ষা", "আবশ্যিক")

@Composable
fun MySubjectsScreen(
    uiState: StudyHubUiState,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenSubject: (Long) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var subjectToDelete by remember { mutableStateOf<SubjectEntity?>(null) }
    var showInfoDialog by remember { mutableStateOf(false) }
    val subjectsSugState = uiState.suggestionStateFor(AiSuggestionSurface.SUBJECTS)

    val filtered = remember(uiState.subjectsWithStats, selectedFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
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
            val matchesQuery = q.isEmpty() || sub.nameBn.lowercase().contains(q) || sub.codeLabel.lowercase().contains(q)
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
                    .navigationBarsPadding()
                    .pressScaleFeedback(),
            )
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("my_subjects_screen"),
        ) {
            item(key = "my_subjects_header", contentType = "header") {
                StudyModernTopBar(
                    title = "আমার বিষয়সমূহ পরিচালনা",
                    subtitle = "কঠিনতা স্তর ও অতিরিক্ত বিষয় ব্যবস্থাপনা",
                    leading = { BackNavigationButton(onClick = onBack) },
                    trailing = { InfoIconButton(onClick = { showInfoDialog = true }) },
                )
            }

            if (!uiState.isSeeded) {
                item(key = "my_subjects_skeleton", contentType = "skeleton") {
                    SubjectListSkeleton()
                }
            } else {
                item(key = "my_subjects_search", contentType = "search_bar") {
                    StudyGlassCard(cornerRadius = 20.dp) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("বিষয়ের নাম বা কোড...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "my_subjects_filters", contentType = "filter_bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(
                                items = MY_SUBJECT_FILTERS,
                                key = { it },
                                contentType = { "my_subject_filter_chip" },
                            ) { filter ->
                                SelectableChoiceChip(
                                    label = filter,
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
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
                                    text = "সহজ/কঠিন সেট করুন বা নতুন বিষয় খুঁজুন",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                AiSuggestionButton(
                                    label = "AI Suggestion",
                                    isLoading = subjectsSugState is AiTaskState.Loading,
                                    onClick = { viewModel.requestContextualAiSuggestions(AiSuggestionSurface.SUBJECTS) },
                                    testTag = "my_subjects_ai_suggestion_button",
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
                                testTagPrefix = "my_subjects",
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "my_subjects_empty", contentType = "empty_card") {
                        EmptyStateCard(
                            icon = Icons.Outlined.MenuBook,
                            title = "কোনো বিষয় পাওয়া যায়নি",
                            subtitle = "ফিল্টার পরিবর্তন করুন অথবা নতুন বিষয় যুক্ত করুন।",
                        )
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.subject.id },
                        contentType = { "my_subject_card" },
                    ) { stat ->
                        val sub = stat.subject
                        StudyGlassCard(
                            cornerRadius = 22.dp,
                            elevatedDepth = false,
                            onClick = { onOpenSubject(sub.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            PaperBadge(label = sub.paperLabel)
                                            Text(
                                                text = "কোড: ${sub.codeLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            SubjectDifficultyBadge(
                                                difficulty = stat.effectiveDifficulty,
                                                autoAdjusted = stat.isDifficultyAutoAdjusted,
                                            )
                                        }
                                        Text(
                                            text = sub.nameBn,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "অধ্যায় ${GuidanceEngine.toBanglaDigits(stat.totalChapters)}টি • সম্পন্ন ${GuidanceEngine.toBanglaDigits(stat.progressPercent)}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = { subjectToDelete = sub },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_subject_${sub.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "বিষয় মুছুন",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                SubjectDifficultySelectorRow(
                                    manualDifficulty = stat.manualDifficulty,
                                    effectiveDifficulty = stat.effectiveDifficulty,
                                    autoReasonBn = stat.difficultyAutoNoteBn,
                                    onSelectDifficulty = { diff ->
                                        viewModel.setSubjectDifficulty(sub.id, diff)
                                    },
                                    subjectId = sub.id,
                                )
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
        onConfirm = { name, paper, cat, code ->
            viewModel.addSubject(name, paper, cat, code)
            showAddDialog = false
        },
        onConfirmWithDifficulty = { name, paper, cat, code, diff ->
            viewModel.addSubject(name, paper, cat, code, diff)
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

    ConfirmDestructiveDialog(
        open = subjectToDelete != null,
        title = "বিষয় মুছে ফেলবেন?",
        message = subjectToDelete?.let { "'${it.nameBn} (${it.paperLabel})' এবং এর সকল অধ্যায়, নোট ও প্রশ্ন স্থায়ীভাবে মুছে যাবে।" }.orEmpty(),
        confirmLabel = "মুছে ফেলুন",
        onDismiss = { subjectToDelete = null },
        onConfirm = {
            subjectToDelete?.let { viewModel.deleteSubject(it.id) }
            subjectToDelete = null
        },
    )

    StudyInfoDialog(
        open = showInfoDialog,
        title = "বিষয় পরিচালনা",
        items = listOf(
            "কাস্টম বিষয়" to "চতুর্থ বিষয় বা অতিরিক্ত পত্র যোগ করতে পারেন এবং অপ্রয়োজনীয় বিষয় মুছে ফেলতে পারেন।",
        ),
        onDismiss = { showInfoDialog = false },
    )
}
