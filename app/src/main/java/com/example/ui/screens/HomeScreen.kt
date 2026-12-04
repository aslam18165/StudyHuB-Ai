package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DailyIntensity
import com.example.data.local.DailyStudyGuidance
import com.example.data.local.SubjectWithStats
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.ModeStatusPill
import com.example.ui.components.PaperBadge
import com.example.ui.components.ThemeCycleButton
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: StudyHubViewModel,
    onOpenSubject: (Long) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onOpenMySubjects: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    onOpenSyllabus: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val summaryStats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val dailyGuidance by viewModel.dailyStudyGuidance.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val dailyAiInsightState by viewModel.dailyAiInsightState.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    var showAddSubjectDialog by remember { mutableStateOf(false) }

    val filterOptions = listOf("সবগুলো", "১ম পত্র", "২য় পত্র", "ব্যবসায় শিক্ষা", "আবশ্যিক")

    val filteredSubjects = remember(subjectsWithStats, searchQuery, selectedFilter) {
        subjectsWithStats.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.subject.nameBn.contains(searchQuery.trim(), ignoreCase = true) ||
                item.subject.paperLabel.contains(searchQuery.trim(), ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "১ম পত্র" -> item.subject.paperLabel.contains("১ম")
                "২য় পত্র" -> item.subject.paperLabel.contains("২য়")
                "ব্যবসায় শিক্ষা" -> item.subject.category == "ব্যবসায় শিক্ষা"
                "আবশ্যিক" -> item.subject.category == "আবশ্যিক"
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "StudyHub",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "HSC ব্যবসায় শিক্ষা • অফলাইন প্রথম",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    ThemeCycleButton(
                        themeMode = themeMode,
                        onCycle = { viewModel.cycleThemeMode() }
                    )
                    IconButton(
                        onClick = onOpenApiKeySettings,
                        modifier = Modifier.testTag("home_api_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "API কী সেটিংস"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSubjectDialog = true },
                modifier = Modifier.testTag("add_subject_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "নতুন বিষয় যোগ করুন")
            }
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
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Dashboard Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_studyhub_banner_1796400596809),
                                    contentDescription = "StudyHub পড়াশোনার ড্যাশবোর্ড ব্যানার",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                ) {
                                    ModeStatusPill(
                                        isAiReady = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
                                        preferOffline = apiKeyStatus.preferOfflineMode
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            LabeledProgressBar(
                                progress = summaryStats.overallProgressFraction,
                                percent = summaryStats.overallPercent,
                                label = "সামগ্রিক HSC প্রস্তুতি অগ্রগতি"
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniPill(
                                    label = "অধ্যায় সম্পন্ন",
                                    value = "${toBanglaDigits(summaryStats.completedChapters)}/${toBanglaDigits(summaryStats.totalChapters)}",
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "নোট সংরক্ষিত",
                                    value = toBanglaDigits(summaryStats.savedNotesCount),
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniPill(
                                    label = "বুকমার্ক",
                                    value = toBanglaDigits(summaryStats.bookmarkedCount),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Quick Navigation 2x2 Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickNavTile(
                                icon = Icons.Filled.Tune,
                                title = "আমার বিষয় তালিকা",
                                subtitle = "${toBanglaDigits(subjectsWithStats.size)}টি বিষয় (বাদ/যোগ)",
                                onClick = onOpenMySubjects,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_nav_my_subjects")
                            )
                            QuickNavTile(
                                icon = Icons.Filled.ListAlt,
                                title = "সিলেবাস রিভিউ",
                                subtitle = "${toBanglaDigits(summaryStats.verifiedItemsCount)} যাচাইকৃত",
                                onClick = onOpenSyllabus,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_nav_syllabus")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickNavTile(
                                icon = Icons.Filled.Description,
                                title = "নোট ও বুকমার্ক",
                                subtitle = "অফলাইন সংগ্রহ",
                                onClick = onOpenMaterials,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_nav_materials")
                            )
                            QuickNavTile(
                                icon = Icons.Filled.Key,
                                title = "API কী সেটিংস",
                                subtitle = if (apiKeyStatus.isSaved) "সংরক্ষিত" else "সেট করুন",
                                onClick = onOpenApiKeySettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_nav_api")
                            )
                        }
                    }
                }

                // Daily Study Guidance ("আজ কতটুকু পড়তে হবে")
                item {
                    DailyGuidanceCard(
                        guidance = dailyGuidance,
                        isAiAvailable = apiKeyStatus.isSaved && !apiKeyStatus.preferOfflineMode,
                        dailyAiInsightState = dailyAiInsightState,
                        onSelectIntensity = { viewModel.setDailyIntensity(it) },
                        onOpenChapter = onOpenChapter,
                        onRequestAiInsight = { viewModel.requestDailyAiInsight() },
                        onDismissAiInsight = { viewModel.dismissDailyAiInsight() },
                        onOpenApiKeySettings = onOpenApiKeySettings
                    )
                }

                // Subject List Section Header + Search + Paper Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "HSC বিষয়সমূহ (${toBanglaDigits(filteredSubjects.size)})",
                                style = MaterialTheme.typography.titleLarge
                            )
                            TextButton(
                                onClick = onOpenMySubjects,
                                modifier = Modifier.testTag("edit_subject_list_button")
                            ) {
                                Text("বিষয় তালিকা সম্পাদনা")
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subject_search_input"),
                            placeholder = { Text("বিষয় বা পত্র খুঁজুন (যেমন: হিসাববিজ্ঞান, ফিন্যান্স)") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = "বিষয় খুঁজুন")
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filterOptions.forEach { option ->
                                FilterChip(
                                    selected = selectedFilter == option,
                                    onClick = { selectedFilter = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                    }
                }

                if (filteredSubjects.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "কোনো বিষয় পাওয়া যায়নি",
                            subtitle = "অন্য নাম দিয়ে খুঁজুন অথবা নিচের '+' বোতাম থেকে নতুন বিষয় যোগ করুন।"
                        )
                    }
                } else {
                    items(filteredSubjects, key = { it.subject.id }) { item ->
                        SubjectCard(
                            item = item,
                            onClick = { onOpenSubject(item.subject.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showAddSubjectDialog) {
        AddSubjectDialog(
            onDismiss = { showAddSubjectDialog = false },
            onConfirm = { name, paper, category, code ->
                viewModel.addSubject(name, paper, category, code)
                showAddSubjectDialog = false
            }
        )
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickNavTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyGuidanceCard(
    guidance: DailyStudyGuidance,
    isAiAvailable: Boolean,
    dailyAiInsightState: AiTaskState<String>,
    onSelectIntensity: (DailyIntensity) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onRequestAiInsight: () -> Unit,
    onDismissAiInsight: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "আজ কতটুকু পড়তে হবে",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Daily intensity selector (no timers — chapter/topic scope only)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyIntensity.entries.forEach { level ->
                    FilterChip(
                        selected = guidance.intensity == level,
                        onClick = { onSelectIntensity(level) },
                        label = { Text(level.labelBn) }
                    )
                }
            }

            Text(
                text = guidance.headlineBn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (guidance.summaryBn.isNotBlank()) {
                Text(
                    text = guidance.summaryBn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            guidance.recommendations.forEach { rec ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onOpenChapter(rec.chapterId) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${rec.subjectNameBn} (${rec.paperLabel})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (rec.isBookmarked) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = "বুকমার্ক করা",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "অধ্যায় ${toBanglaDigits(rec.chapterNumber)}: ${rec.chapterTitleBn}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (rec.pendingTopicTitles.isNotEmpty()) {
                            Text(
                                text = "আজকের টপিক: ${rec.pendingTopicTitles.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = rec.reasonBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isAiAvailable) {
                    OutlinedButton(
                        onClick = onRequestAiInsight,
                        modifier = Modifier.testTag("daily_ai_insight_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI পরামর্শ দেখুন (ঐচ্ছিক)")
                    }
                } else {
                    TextButton(onClick = onOpenApiKeySettings) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ঐচ্ছিক AI পরামর্শের জন্য API কী সেট করুন")
                    }
                }
            }

            AnimatedVisibility(visible = dailyAiInsightState !is AiTaskState.Idle) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI-প্রস্তাবিত পড়ার পরামর্শ (অযাচাইকৃত)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = onDismissAiInsight,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", modifier = Modifier.size(16.dp))
                            }
                        }
                        when (dailyAiInsightState) {
                            is AiTaskState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("পরামর্শ তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AiTaskState.Success -> {
                                Text(
                                    text = dailyAiInsightState.data,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            is AiTaskState.Error -> {
                                Text(
                                    text = dailyAiInsightState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            AiTaskState.Idle -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(
    item: SubjectWithStats,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("subject_card_${item.subject.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.subject.nameBn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PaperBadge(label = item.subject.paperLabel)
                        Text(
                            text = "${item.subject.category} • ${item.subject.codeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${toBanglaDigits(item.progressPercent)}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LabeledProgressBar(
                progress = item.progressFraction,
                percent = item.progressPercent,
                label = "অধ্যায়: ${toBanglaDigits(item.completedChapters)}/${toBanglaDigits(item.totalChapters)} • টপিক: ${toBanglaDigits(item.completedTopics)}/${toBanglaDigits(item.totalTopics)}"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "বুকমার্ক ${toBanglaDigits(item.bookmarkedChapters)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "নোট ${toBanglaDigits(item.notesCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.verifiedChapters > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "যাচাইকৃত ${toBanglaDigits(item.verifiedChapters)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSubjectDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, paper: String, category: String, code: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var paper by remember { mutableStateOf("১ম পত্র") }
    var category by remember { mutableStateOf("ব্যবসায় শিক্ষা") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন বিষয় যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("বিষয়ের নাম (যেমন: অর্থনীতি)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("১ম পত্র", "২য় পত্র", "আবশ্যিক").forEach { option ->
                        FilterChip(
                            selected = paper == option,
                            onClick = { paper = option },
                            label = { Text(option) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ব্যবসায় শিক্ষা", "আবশ্যিক").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("বিষয় কোড (ঐচ্ছিক, যেমন: ১০৯)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name, paper, category, code.ifBlank { "কাস্টম" })
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
