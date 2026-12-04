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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PaperBadge
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MySubjectsScreen(
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenSubject: (Long) -> Unit
) {
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("সবগুলো") }
    var subjectToRemove by remember { mutableStateOf<SubjectWithStats?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filterOptions = listOf("সবগুলো", "ব্যবসায় শিক্ষা", "আবশ্যিক", "১ম পত্র", "২য় পত্র")

    val filteredSubjects = remember(subjectsWithStats, searchQuery, selectedFilter) {
        subjectsWithStats.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.subject.nameBn.contains(searchQuery.trim(), ignoreCase = true) ||
                item.subject.paperLabel.contains(searchQuery.trim(), ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "ব্যবসায় শিক্ষা" -> item.subject.category == "ব্যবসায় শিক্ষা"
                "আবশ্যিক" -> item.subject.category == "আবশ্যিক"
                "১ম পত্র" -> item.subject.paperLabel.contains("১ম")
                "২য় পত্র" -> item.subject.paperLabel.contains("২য়")
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = {
                    Column {
                        Text(
                            text = "আমার বিষয় তালিকা",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "মোট ${toBanglaDigits(subjectsWithStats.size)}টি বিষয় সক্রিয়",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("my_subjects_add_fab")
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "আপনার HSC সিলেবাসে যেসব বিষয় নেই (যেমন ঐচ্ছিক বা চতুর্থ বিষয় বাদ দিতে চাইলে), ডানপাশের মুছুন আইকনে ট্যাপ করে তালিকা থেকে বাদ দিতে পারেন। বাদ দেওয়া বিষয় অফলাইন SQLite থেকে মুছে যাবে।",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("my_subjects_search_input"),
                            placeholder = { Text("বিষয় খুঁজুন...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "বিষয় খুঁজুন") },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "মুছুন")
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
                            title = "তালিকায় কোনো বিষয় নেই",
                            subtitle = "নিচের '+' বোতাম থেকে আপনার সিলেবাসের বিষয় যোগ করুন।"
                        )
                    }
                } else {
                    items(filteredSubjects, key = { it.subject.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onOpenSubject(item.subject.id) }
                                .testTag("my_subject_row_${item.subject.id}"),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.subject.nameBn,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PaperBadge(label = item.subject.paperLabel)
                                        Text(
                                            text = "${item.subject.category} • অধ্যায় ${toBanglaDigits(item.totalChapters)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = { subjectToRemove = item },
                                    modifier = Modifier.testTag("remove_subject_button_${item.subject.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "তালিকা থেকে বিষয় বাদ দিন",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    subjectToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { subjectToRemove = null },
            title = { Text("বিষয়টি তালিকা থেকে বাদ দেবেন?") },
            text = {
                Text(
                    "\"${target.subject.nameBn} (${target.subject.paperLabel})\" এবং এর অধীনস্থ ${toBanglaDigits(target.totalChapters)}টি অধ্যায়, টপিক ও নোট স্থায়ীভাবে মুছে যাবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSubject(target.subject.id)
                        subjectToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_remove_subject_button")
                ) {
                    Text("বাদ দিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { subjectToRemove = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var paper by remember { mutableStateOf("১ম পত্র") }
        var category by remember { mutableStateOf("ব্যবসায় শিক্ষা") }
        var code by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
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
                        label = { Text("বিষয় কোড (ঐচ্ছিক)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addSubject(name, paper, category, code.ifBlank { "কাস্টম" })
                            showAddDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("বাতিল") }
            }
        )
    }
}
