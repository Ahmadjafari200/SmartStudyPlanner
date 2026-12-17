package com.example.smartstudyplanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.ceil

@Composable
fun ExamsTabContent(
    vm: StudyPlannerViewModel,
    state: PlannerUiState
) {
    var showAddExamDialog by remember { mutableStateOf(false) }

    Button(
        onClick = { showAddExamDialog = true },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("ثبت امتحان جدید")
    }

    if (state.exams.isEmpty()) {
        Text(
            "هنوز امتحانی ثبت نشده است.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    } else {
        val now = System.currentTimeMillis()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.exams, key = { it.id }) { exam ->
                val diffMillis = exam.examDateMillis - now
                val daysLeft = ceil(diffMillis / (24.0 * 60.0 * 60.0 * 1000.0)).toInt()
                val countdownText = when {
                    daysLeft < 0 -> "برگزار شده"
                    daysLeft == 0 -> "امروز!"
                    else -> "$daysLeft روز مانده"
                }
                val badgeColor = when {
                    daysLeft <= 2 -> Color(0xFFE53935)
                    daysLeft <= 7 -> Color(0xFFFB8C00)
                    else -> Color(0xFF1E88E5)
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${exam.subjectName} — ${exam.title}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            if (exam.notes.isNotBlank()) {
                                Text("توضیحات: ${exam.notes}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                countdownText,
                                color = badgeColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(onClick = { vm.deleteExam(exam) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddExamDialog) {
        AddExamDialog(
            onDismiss = { showAddExamDialog = false },
            onSave = { subject, title, days, imp, notes ->
                vm.addExam(subject, title, days, imp, notes)
                showAddExamDialog = false
            }
        )
    }
}

@Composable
fun SpacedReviewsTabContent(
    vm: StudyPlannerViewModel,
    state: PlannerUiState
) {
    var showAddReviewDialog by remember { mutableStateOf(false) }

    Button(
        onClick = { showAddReviewDialog = true },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("افزودن مبحث به مرور هوشمند (لایتنر)")
    }

    if (state.spacedReviews.isEmpty()) {
        Text(
            "هنوز مبحثی در چرخه مرور فاصله‌دار ثبت نشده است.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    } else {
        val now = System.currentTimeMillis()
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.spacedReviews, key = { it.id }) { rev ->
                val isDue = rev.nextReviewMillis <= now && rev.stage < 5
                val daysToNext = ceil((rev.nextReviewMillis - now) / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(0)
                val statusText = when {
                    rev.stage >= 5 -> "تثبیت‌شده"
                    isDue -> "موعد مرور امروز"
                    else -> "مرور بعدی: $daysToNext روز دیگر"
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${rev.subjectName}: ${rev.topic}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                "مرحله ${rev.stage} از ۵ • $statusText",
                                fontSize = 12.sp,
                                color = if (isDue) Color(0xFFE53935) else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (rev.stage < 5) {
                            IconButton(onClick = { vm.advanceSpacedReview(rev) }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "انجام مرور", tint = Color(0xFF43A047))
                            }
                        }
                        IconButton(onClick = { vm.deleteSpacedReview(rev) }) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddReviewDialog) {
        AddSpacedReviewDialog(
            onDismiss = { showAddReviewDialog = false },
            onSave = { subject, topic ->
                vm.addSpacedReview(subject, topic)
                showAddReviewDialog = false
            }
        )
    }
}

@Composable
private fun AddExamDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var daysFromNow by remember { mutableStateOf("7") }
    var importance by remember { mutableIntStateOf(2) }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ثبت امتحان جدید", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("نام درس (مثلاً ریاضی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان (مثلاً میان‌ترم فصل ۱ و ۲)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = daysFromNow,
                    onValueChange = { if (it.length <= 3) daysFromNow = it.filter { c -> c.isDigit() } },
                    label = { Text("چند روز دیگر برگزار می‌شود؟") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = importance == 1, onClick = { importance = 1 }, label = { Text("عادی") })
                    FilterChip(selected = importance == 2, onClick = { importance = 2 }, label = { Text("مهم") })
                    FilterChip(selected = importance == 3, onClick = { importance = 3 }, label = { Text("نهایی") })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت یا بودجه‌بندی (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (subject.isNotBlank() && title.isNotBlank()) {
                            onSave(subject, title, daysFromNow.toIntOrNull() ?: 7, importance, notes)
                        }
                    }) { Text("ذخیره") }
                }
            }
        }
    }
}

@Composable
private fun AddSpacedReviewDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("افزودن به مرور هوشمند", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("نام درس (مثلاً زیست)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("مبحث (مثلاً فصل ۳ - گردش مواد)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (subject.isNotBlank() && topic.isNotBlank()) {
                            onSave(subject, topic)
                        }
                    }) { Text("افزودن") }
                }
            }
        }
    }
}