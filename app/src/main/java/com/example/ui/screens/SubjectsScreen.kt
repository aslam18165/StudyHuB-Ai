package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SubjectWithStats
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.AddSubjectDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoIconButton
import com.example.ui.components.LabeledProgressBar
import com.example.ui.components.PaperBadge
import com.example.ui.components.StudyInfoDialog
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsScreen(
    viewModel: StudyHubViewModel,
    onOpenSubject: (Long) -> Unit,
    onOpenMySubjects: () -> Unit,
    onOpenSearch: () -> Unit,
    contentWindowInsets: WindowInsets = WindowInsets.statusBars
) {
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }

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
        contentWindowInsets = contentWindowInsets,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column {
                        Text(
                            text = "HSC বিষয়সমূহ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${toBanglaDigits(subjectsWithStats.size)}টি সক্রিয় বিষয়",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("subjects_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "গ্লোবাল সার্চ"
                        )
                    }
                    TextButton(
                        onClick = onOpenMySubjects,
                        modifier = Modifier.testTag("subjects_manage_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("যোগ/বাদ")
                    }
                    InfoIconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("subjects_info_button")
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSubjectDialog = true },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp)
                    .testTag("add_subject_fab")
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "subjects_search_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    item(key = "subjects_empty") {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = "কোনো বিষয় পাওয়া যায়নি",
                            subtitle = "অন্য নাম দিয়ে খুঁজুন অথবা নিচের '+' বোতাম থেকে নতুন বিষয় যোগ করুন।"
                        )
                    }
                } else {
                    items(filteredSubjects, key = { it.subject.id }) { item ->
                        SubjectProgressCard(
                            item = item,
                            onClick = { onOpenSubject(item.subject.id) }
                        )
                    }
                }

                item(key = "subjects_bottom_spacer") {
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(104.dp)
                    )
                }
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

    if (showInfoDialog) {
        val totalChapters = subjectsWithStats.sumOf { it.totalChapters }
        val completedChapters = subjectsWithStats.sumOf { it.completedChapters }
        val totalNotes = subjectsWithStats.sumOf { it.notesCount }
        val totalBookmarks = subjectsWithStats.sumOf { it.bookmarkedChapters }
        StudyInfoDialog(
            title = "HSC বিষয়সমূহ (বিস্তারিত)",
            items = listOf(
                "সক্রিয় বিষয়" to "${toBanglaDigits(subjectsWithStats.size)}টি বিষয় সক্রিয় রয়েছে।",
                "মোট অধ্যায় অগ্রগতি" to "${toBanglaDigits(completedChapters)}/${toBanglaDigits(totalChapters)}টি অধ্যায় সম্পন্ন হয়েছে।",
                "নোট ও বুকমার্ক" to "সংরক্ষিত নোট ${toBanglaDigits(totalNotes)}টি এবং বুকমার্ক করা অধ্যায় ${toBanglaDigits(totalBookmarks)}টি।"
            ),
            footerNote = "কোনো বিষয় তালিকা থেকে বাদ দিতে বা যোগ করতে উপরের 'যোগ/বাদ' বোতামে ট্যাপ করুন।",
            onDismiss = { showInfoDialog = false }
        )
    }
}

@Composable
private fun SubjectProgressCard(
    item: SubjectWithStats,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("subject_card_${item.subject.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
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
