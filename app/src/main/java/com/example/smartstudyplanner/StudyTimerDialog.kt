package com.example.smartstudyplanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun StudyTimerDialog(
    initialSubject: String = "ریاضی",
    onDismiss: () -> Unit,
    onSaveSession: (subject: String, minutes: Int, isPartial: Boolean) -> Unit
) {
    var subject by remember { mutableStateOf(initialSubject) }
    var totalMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            onSaveSession(subject, totalMinutes, false)
            onDismiss()
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeFormatted = String.format(Locale.US, "%02d:%02d", mins, secs)
    val elapsedMinutes = ((totalMinutes * 60 - remainingSeconds) / 60).coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("تایمر هوشمند مطالعه (پومودورو)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("نام درس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 45, 60).forEach { preset ->
                        FilterChip(
                            selected = totalMinutes == preset,
                            onClick = {
                                isRunning = false
                                totalMinutes = preset
                                remainingSeconds = preset * 60
                            },
                            label = { Text("$preset دقیقه") }
                        )
                    }
                }

                Text(
                    text = timeFormatted,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { isRunning = !isRunning }) {
                        Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRunning) "توقف" else "شروع")
                    }
                    OutlinedButton(onClick = {
                        isRunning = false
                        remainingSeconds = totalMinutes * 60
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("ریست")
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            onSaveSession(subject, elapsedMinutes, true)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ثبت ناقص", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            isRunning = false
                            onSaveSession(subject, elapsedMinutes, false)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ثبت کامل", fontSize = 12.sp)
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("بستن")
                }
            }
        }
    }
}