package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SyllabusDraftItem
import com.example.data.local.VerificationStatus
import com.example.data.repository.OfflineStudyGuidanceEngine.toBanglaDigits
import com.example.ui.components.BackNavigationButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.StudyHubViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyllabusScreen(
    initialSubjectId: Long?,
    viewModel: StudyHubViewModel,
    onBack: () -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val subjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val allChapters by viewModel.allChapters.collectAsStateWithLifecycle()
    val allTopics by viewModel.allTopics.collectAsStateWithLifecycle()
    val apiKeyStatus by viewModel.apiKeyStatus.collectAsStateWithLifecycle()
    val syllabusDraftScoped by viewModel.syllabusAiDraftState.collectAsStateWithLifecycle()

    var selectedSubjectId by remember { mutableLongStateOf(initialSubjectId ?: 0L) }
    var selectedChapterId by remember { mutableLongStateOf(0L) }
    var verificationFilter by remember { mutableStateOf("সবগুলো") }
    var chapterHintInput by remember { mutableStateOf("") }
    var showManualTopicDialog by remember { mutableStateOf(false) }

    val syllabusDraftState = syllabusDraftScoped.stateFor(selectedSubjectId)

    LaunchedEffect(subjects) {
        if (subjects.isEmpty()) {
            selectedSubjectId = 0L
        } else if (subjects.none { it.id == selectedSubjectId }) {
            selectedSubjectId = subjects.first().id
        }
    }

    val subjectChapters = remember(allChapters, selectedSubjectId) {
        allChapters.filter { it.subjectId == selectedSubjectId }
    }

    LaunchedEffect(subjectChapters) {
        if (subjectChapters.isNotEmpty() && subjectChapters.none { it.id == selectedChapterId }) {
            selectedChapterId = subjectChapters.first().id
        } else if (subjectChapters.isEmpty()) {
            selectedChapterId = 0L
        }
    }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId }
    val selectedChapter = subjectChapters.firstOrNull { it.id == selectedChapterId }

    val filteredTopics = remember(allTopics, subjectChapters, verificationFilter) {
        val chapterIds = subjectChapters.map { it.id }.toSet()
        allTopics.filter { topic ->
            val inSubject = topic.chapterId in chapterIds
            val matchesFilter = when (verificationFilter) {
                "যাচাইকৃত" -> topic.verificationStatus == VerificationStatus.USER_VERIFIED
                "অযাচাইকৃত" -> topic.verificationStatus != VerificationStatus.USER_VERIFIED
                else -> true
            }
            inSubject && matchesFilter
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = { BackNavigationButton(onClick = onBack) },
                title = { Text("বিস্তারিত সিলেবাস ও যাচাই") }
            )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Honest NCTB Verification Banner
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "সিলেবাস স্বচ্ছতা: প্রি-লোডেড আইটেম ও AI খসড়া 'অযাচাইকৃত' হিসেবে চিহ্নিত থাকে। আপনার NCTB পাঠ্যবই বা বোর্ড সার্কুলারের সাথে মিলিয়ে যাচাই ও অনুমোদন করলে তবেই সেটি 'যাচাইকৃত' হিসেবে সংরক্ষিত হয়।",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Subject Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("বিষয় নির্বাচন করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (subjects.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = "কোনো বিষয় তালিকাভুক্ত নেই",
                                subtitle = "হোম বা বিষয় তালিকা থেকে আপনার HSC বিষয় যোগ করুন।"
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjects.forEach { subject ->
                                    FilterChip(
                                        selected = subject.id == selectedSubjectId,
                                        onClick = { selectedSubjectId = subject.id },
                                        label = { Text("${subject.nameBn} (${subject.paperLabel})") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Chapter Selector for adding/saving
                if (subjectChapters.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("অধ্যায় নির্বাচন করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjectChapters.forEach { ch ->
                                    FilterChip(
                                        selected = ch.id == selectedChapterId,
                                        onClick = { selectedChapterId = ch.id },
                                        label = { Text("অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Manual Add + AI Syllabus Drafting Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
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
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "সিলেবাস সেটআপ ও খসড়া",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedButton(
                                    onClick = { showManualTopicDialog = true },
                                    enabled = selectedChapterId != 0L,
                                    modifier = Modifier.testTag("manual_add_syllabus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("নিজে যোগ করুন")
                                }
                            }

                            OutlinedTextField(
                                value = chapterHintInput,
                                onValueChange = { chapterHintInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("syllabus_ai_hint_input"),
                                label = { Text("AI খসড়ার জন্য অধ্যায় বা টপিক লিখুন") },
                                placeholder = {
                                    Text(selectedChapter?.titleBn ?: "যেমন: ব্যাংক সমন্বয় বিবরণী")
                                },
                                singleLine = true
                            )

                            if (!apiKeyStatus.isSaved || apiKeyStatus.preferOfflineMode) {
                                OutlinedButton(
                                    onClick = onOpenApiKeySettings,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI খসড়ার জন্য API কী সেট করুন (অফলাইনে নিজে যোগ করা যাবে)")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val sub = selectedSubject ?: return@Button
                                        val hint = chapterHintInput.ifBlank { selectedChapter?.titleBn ?: sub.nameBn }
                                        viewModel.requestSyllabusAiDraft(sub, hint)
                                    },
                                    enabled = selectedSubject != null && syllabusDraftState !is AiTaskState.Loading,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("generate_syllabus_draft_button")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("AI সিলেবাস খসড়া তৈরি করুন (রিভিউ-সহ)")
                                }
                            }

                            when (val state = syllabusDraftState) {
                                is AiTaskState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("AI খসড়া তৈরি হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is AiTaskState.Success -> {
                                    SyllabusDraftReviewBox(
                                        drafts = state.data,
                                        canSave = selectedChapterId != 0L,
                                        onToggleSelect = { viewModel.toggleDraftItemSelection(selectedSubjectId, it) },
                                        onApproveAndSave = {
                                            viewModel.approveAndSaveSyllabusDrafts(selectedSubjectId, selectedChapterId)
                                        },
                                        onDiscard = { viewModel.clearSyllabusAiDraft() }
                                    )
                                }
                                is AiTaskState.Error -> {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                AiTaskState.Idle -> Unit
                            }
                        }
                    }
                }

                // Filter Tabs for Existing Topics
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("সবগুলো", "যাচাইকৃত", "অযাচাইকৃত").forEach { tab ->
                            FilterChip(
                                selected = verificationFilter == tab,
                                onClick = { verificationFilter = tab },
                                label = { Text(tab) }
                            )
                        }
                    }
                }

                if (filteredTopics.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Filled.ListAlt,
                            title = "এই ফিল্টারে কোনো সিলেবাস আইটেম নেই",
                            subtitle = "'নিজে যোগ করুন' অথবা AI খসড়া অনুমোদন করে সিলেবাস আইটেম যুক্ত করুন।"
                        )
                    }
                } else {
                    items(filteredTopics, key = { it.id }) { topic ->
                        val ch = subjectChapters.firstOrNull { it.id == topic.chapterId }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (ch != null) {
                                    Text(
                                        text = "অধ্যায় ${toBanglaDigits(ch.chapterNumber)}: ${ch.titleBn}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = topic.titleBn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (topic.subtopicsText.isNotBlank()) {
                                    Text(
                                        text = topic.subtopicsText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VerificationBadge(status = topic.verificationStatus)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (topic.verificationStatus != VerificationStatus.USER_VERIFIED) {
                                            TextButton(
                                                onClick = { viewModel.markTopicVerified(topic.id, true) }
                                            ) {
                                                Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("যাচাইকৃত করুন")
                                            }
                                        }
                                        IconButton(onClick = { viewModel.deleteTopic(topic.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "টপিক মুছুন",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showManualTopicDialog && selectedChapterId != 0L) {
        AddVerifiedSyllabusDialog(
            chapterTitle = selectedChapter?.titleBn ?: "",
            onDismiss = { showManualTopicDialog = false },
            onConfirm = { title, subtopics ->
                viewModel.addVerifiedTopic(selectedChapterId, title, subtopics)
                showManualTopicDialog = false
            }
        )
    }
}

@Composable
private fun SyllabusDraftReviewBox(
    drafts: List<SyllabusDraftItem>,
    canSave: Boolean,
    onToggleSelect: (String) -> Unit,
    onApproveAndSave: () -> Unit,
    onDiscard: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "পর্যালোচনা স্টেজিং (অযাচাইকৃত AI খসড়া) — SQLite-এ সংরক্ষণের আগে নির্বাচন করুন:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            drafts.forEach { draft ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = draft.isSelected,
                            onCheckedChange = { onToggleSelect(draft.id) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = draft.titleBn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (draft.subtopicsText.isNotBlank()) {
                                Text(
                                    text = draft.subtopicsText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDiscard,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("বাতিল করুন")
                }
                Button(
                    onClick = onApproveAndSave,
                    enabled = canSave && drafts.any { it.isSelected },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("approve_syllabus_drafts_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("অনুমোদন ও সংরক্ষণ")
                }
            }
        }
    }
}

@Composable
private fun AddVerifiedSyllabusDialog(
    chapterTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, subtopics: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subtopics by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("যাচাইকৃত সিলেবাস টপিক যোগ করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (chapterTitle.isNotBlank()) {
                    Text("অধ্যায়: $chapterTitle", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("মূল টপিকের নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtopics,
                    onValueChange = { subtopics = it },
                    label = { Text("উপ-টপিক বিবরণ") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title, subtopics) },
                enabled = title.isNotBlank()
            ) {
                Text("সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল") }
        }
    )
}
