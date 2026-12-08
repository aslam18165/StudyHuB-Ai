package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.QuestionType
import com.example.ui.designsystem.SelectableChoiceChip
import com.example.ui.designsystem.StudyGlassDialogFrame
import com.example.ui.designsystem.StudySegmentedPillBar

@Composable
fun AddFlashcardDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (front: String, back: String) -> Unit,
) {
    if (!open) return
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    LaunchedEffect(open) {
        if (open) {
            front = ""
            back = ""
        }
    }
    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = "নতুন ফ্ল্যাশকার্ড যোগ করুন",
        subtitle = "সংক্ষিপ্ত প্রশ্ন ও পরিষ্কার উত্তর লিখুন",
        icon = Icons.Outlined.Layers,
        actions = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("বাতিল")
            }
            Button(
                enabled = front.trim().isNotEmpty() && back.trim().isNotEmpty(),
                onClick = { onConfirm(front.trim(), back.trim()) },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("সংরক্ষণ")
            }
        },
    ) {
        OutlinedTextField(
            value = front,
            onValueChange = { front = it },
            label = { Text("সামনের অংশ (প্রশ্ন / ধারণা)") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = back,
            onValueChange = { back = it },
            label = { Text("পিছনের অংশ (উত্তর / সংজ্ঞা)") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun AddPracticeQuestionDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        type: QuestionType,
        prompt: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correct: String,
        explanation: String,
    ) -> Unit,
) {
    if (!open) return
    var type by remember { mutableStateOf(QuestionType.MCQ) }
    var prompt by remember { mutableStateOf("") }
    var optA by remember { mutableStateOf("") }
    var optB by remember { mutableStateOf("") }
    var optC by remember { mutableStateOf("") }
    var optD by remember { mutableStateOf("") }
    var correct by remember { mutableStateOf("A") }
    var explanation by remember { mutableStateOf("") }

    LaunchedEffect(open) {
        if (open) {
            type = QuestionType.MCQ
            prompt = ""
            optA = ""
            optB = ""
            optC = ""
            optD = ""
            correct = "A"
            explanation = ""
        }
    }

    StudyGlassDialogFrame(
        open = open,
        onDismissRequest = onDismiss,
        title = "নতুন অনুশীলন প্রশ্ন",
        subtitle = "MCQ অথবা সৃজনশীল (CQ) প্রশ্ন সংরক্ষণ করুন",
        icon = Icons.Outlined.Quiz,
        actions = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("বাতিল")
            }
            Button(
                enabled = prompt.trim().isNotEmpty(),
                onClick = {
                    onConfirm(type, prompt.trim(), optA, optB, optC, optD, correct, explanation)
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("সংরক্ষণ")
            }
        },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()),
        ) {
            StudySegmentedPillBar(
                items = listOf(QuestionType.MCQ, QuestionType.CQ),
                selectedItem = type,
                labelProvider = { if (it == QuestionType.MCQ) "MCQ" else "CQ / সৃজনশীল" },
                onSelect = { type = it },
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text(if (type == QuestionType.MCQ) "প্রশ্ন লিখুন" else "উদ্দীপক ও প্রশ্ন লিখুন") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (type == QuestionType.MCQ) {
                OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("অপশন A") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("অপশন B") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("অপশন C") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("অপশন D") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                Text("সঠিক উত্তর", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("A", "B", "C", "D").forEach { letter ->
                        SelectableChoiceChip(
                            label = letter,
                            selected = correct == letter,
                            onClick = { correct = letter },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = correct,
                    onValueChange = { correct = it },
                    label = { Text("মূল উত্তর সংকেত") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = explanation,
                onValueChange = { explanation = it },
                label = { Text("ব্যাখ্যা (ঐচ্ছিক)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
