package com.example.smartstudyplanner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun HomeworkAndSubjectsScreen(
    vm: StudyPlannerViewModel,
    state: PlannerUiState,
    modifier: Modifier = Modifier
) {
    var innerTab by remember { mutableIntStateOf(0) } // 0: تکالیف، 1: دروس، 2: امتحانات، 3: مرور هوشمند
    var showAddHomeworkDialog by remember { mutableStateOf(false) }
    var showAddMetaDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = innerTab == 0,
                    onClick = { innerTab = 0 },
                    label = { Text("تکالیف (${state.homeworks.count { !it.isDone }})") }
                )
            }
            item {
                FilterChip(
                    selected = innerTab == 1,
                    onClick = { innerTab = 1 },
                    label = { Text("دروس") }
                )
            }
            item {
                FilterChip(
                    selected = innerTab == 2,
                    onClick = { innerTab = 2 },
                    label = { Text("امتحانات (${state.exams.size})") }
                )
            }
            item {
                FilterChip(
                    selected = innerTab == 3,
                    onClick = { innerTab = 3 },
                    label = { Text("مرور هوشمند") }
                )
            }
        }

        when (innerTab) {
            0 -> {
                Button(
                    onClick = { showAddHomeworkDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ثبت تکلیف جدید")
                }

                if (state.homeworks.isEmpty()) {
                    Text(
                        "هنوز تکلیفی ثبت نشده است.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.homeworks, key = { it.id }) { hw ->
                            val (priorityText, priorityColor) = when (hw.priority) {
                                3 -> "فوری" to Color(0xFFE53935)
                                2 -> "متوسط" to Color(0xFFFB8C00)
                                else -> "عادی" to Color(0xFF43A047)
                            }
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.toggleHomeworkDone(hw) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = hw.isDone,
                                        onCheckedChange = { vm.toggleHomeworkDone(hw) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${hw.subjectName}: ${hw.title}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            textDecoration = if (hw.isDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(
                                            "موعد تحویل: ${hw.dueDay}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = priorityColor.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            priorityText,
                                            color = priorityColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(onClick = { vm.deleteHomework(hw) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                Button(
                    onClick = { showAddMetaDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ثبت سختی، تسلط و هدف درس")
                }

                if (state.subjectMetas.isEmpty()) {
                    Text(
                        "هنوز اطلاعاتی برای دروس ثبت نشده است.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.subjectMetas, key = { it.subjectName }) { meta ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(meta.subjectName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("سختی: ${meta.difficulty} از ۵", fontSize = 12.sp)
                                            IconButton(onClick = { vm.deleteSubjectMeta(meta) }) {
                                                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    Text("میزان تسلط: ${meta.masteryPercent}٪", fontSize = 12.sp)
                                    LinearProgressIndicator(
                                        progress = { meta.masteryPercent / 100f },
                                        modifier = Modifier.fillMaxWidth().height(8.dp)
                                    )
                                    if (meta.studyGoal.isNotBlank()) {
                                        Text("هدف مطالعاتی: ${meta.studyGoal}", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> ExamsTabContent(vm = vm, state = state)

            else -> SpacedReviewsTabContent(vm = vm, state = state)
        }
    }

    if (showAddHomeworkDialog) {
        AddHomeworkDialog(
            weekDays = vm.weekDays,
            onDismiss = { showAddHomeworkDialog = false },
            onSave = { subject, title, dueDay, priority ->
                vm.addHomework(subject, title, dueDay, priority)
                showAddHomeworkDialog = false
            }
        )
    }

    if (showAddMetaDialog) {
        AddSubjectMetaDialog(
            onDismiss = { showAddMetaDialog = false },
            onSave = { subject, diff, mastery, goal ->
                vm.saveSubjectMeta(subject, diff, mastery, goal)
                showAddMetaDialog = false
            }
        )
    }
}

@Composable
private fun AddHomeworkDialog(
    weekDays: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf(weekDays.first()) }
    var priority by remember { mutableIntStateOf(2) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ثبت تکلیف جدید", fontWeight = FontWeight.Bold, fontSize = 16.sp)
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
                    label = { Text("شرح تکلیف (مثلاً تمرین صفحه ۴۲)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("روز تحویل:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(weekDays) { day ->
                        FilterChip(selected = dueDay == day, onClick = { dueDay = day }, label = { Text(day, fontSize = 11.sp) })
                    }
                }
                Text("اولویت:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = priority == 1, onClick = { priority = 1 }, label = { Text("عادی") })
                    FilterChip(selected = priority == 2, onClick = { priority = 2 }, label = { Text("متوسط") })
                    FilterChip(selected = priority == 3, onClick = { priority = 3 }, label = { Text("فوری") })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (subject.isNotBlank() && title.isNotBlank()) {
                            onSave(subject, title, dueDay, priority)
                        }
                    }) { Text("ذخیره") }
                }
            }
        }
    }
}

@Composable
private fun AddSubjectMetaDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var difficulty by remember { mutableFloatStateOf(3f) }
    var mastery by remember { mutableFloatStateOf(50f) }
    var goal by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("وضعیت و هدف درس", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("نام درس (مثلاً فیزیک)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("میزان سختی درس: ${difficulty.toInt()} از ۵", fontSize = 13.sp)
                Slider(value = difficulty, onValueChange = { difficulty = it }, valueRange = 1f..5f, steps = 3)

                Text("میزان تسلط فعلی: ${mastery.toInt()}٪", fontSize = 13.sp)
                Slider(value = mastery, onValueChange = { mastery = it }, valueRange = 0f..100f)

                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("هدف مطالعاتی (مثلاً ۲۰ تست و مرور جزوه)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (subject.isNotBlank()) {
                            onSave(subject, difficulty.toInt(), mastery.toInt(), goal)
                        }
                    }) { Text("ذخیره") }
                }
            }
        }
    }
}