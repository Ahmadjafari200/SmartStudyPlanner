package com.example.smartstudyplanner
import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@SuppressLint("DefaultLocale")
@Composable
fun ParentReportScreen(
    vm: StudyPlannerViewModel,
    state: PlannerUiState,
    modifier: Modifier = Modifier
) {
    val report = vm.buildParentReport()

    // محاسبه آمار واقعی مطالعه از تایمر پومودورو
    val totalActualMinutes = state.studySessions.sumOf { it.durationMinutes }
    val actualHoursText = String.format("%.1f", totalActualMinutes / 60f)
    val fullSessionsCount = state.studySessions.count { !it.isPartial }
    val partialSessionsCount = state.studySessions.count { it.isPartial }

    // گروه‌بندی دقایق مطالعه به تفکیک هر درس (مرتب‌شده از بیشترین به کمترین)
    val minutesBySubject = state.studySessions
        .groupBy { it.subjectName }
        .mapValues { entry -> entry.value.sumOf { it.durationMinutes } }
        .entries
        .sortedByDescending { it.value }
    val maxSubjectMinutes = minutesBySubject.firstOrNull()?.value?.coerceAtLeast(1) ?: 1

    // آمار تکالیف
    val totalHomeworks = state.homeworks.size
    val doneHomeworks = state.homeworks.count { it.isDone }
    val homeworkPercent = if (totalHomeworks > 0) (doneHomeworks * 100) / totalHomeworks else 0

    // آمار امتحانات و مرور
    val now = System.currentTimeMillis()
    val upcomingExamsCount = state.exams.count { it.examDateMillis >= now }
    val dueReviewsCount = state.spacedReviews.count { it.nextReviewMillis <= now && it.stage < 5 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudyStreakCard(state = state)

        // کارت ۱: گزارش جامع پایبندی به برنامه
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "گزارش جامع عملکرد برای والدین",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("دانش‌آموز: ${report.studentName} (پایه ${report.grade})", fontWeight = FontWeight.Bold)
                Text("میزان پایبندی به برنامه: ${report.adherencePercent}٪ (${report.completedSlots} از ${report.totalPlannedSlots} پارت)")
                LinearProgressIndicator(
                    progress = { report.adherencePercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))
                )
                HorizontalDivider()
                Text(report.weekTrendText, fontSize = 13.sp)
                Text(report.monthTrendText, fontSize = 13.sp)
                HorizontalDivider()
                Text("توصیه تحلیلی: ${report.parentAdvice}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            }
        }

        // کارت ۲: نمودار میله‌ای زمان واقعی مطالعه (پومودورو) به تفکیک درس
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "تحلیل زمان واقعی مطالعه (تایمر پومودورو)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge(
                        title = "مجموع مطالعه",
                        value = "$totalActualMinutes دقیقه ($actualHoursText ساعت)",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        title = "جلسات ثبت‌شده",
                        value = "$fullSessionsCount کامل • $partialSessionsCount ناقص",
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                if (minutesBySubject.isEmpty()) {
                    Text(
                        "هنوز جلسه‌ای با تایمر مطالعه ثبت نشده است. از تب «برنامه هفتگی» تایمر را شروع کنید تا نمودار دروس رسم شود.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                } else {
                    Text("نمودار تفکیک مطالعه بر اساس درس:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    val colorMap = state.settings.toColorMap()

                    minutesBySubject.forEach { (subject, mins) ->
                        val ratio = (mins.toFloat() / maxSubjectMinutes.toFloat()).coerceIn(0.05f, 1f)
                        val barColor = SubjectColorPalette.colorForName(subject, colorMap)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(subject, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("$mins دقیقه", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .height(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }

        // کارت ۳: وضعیت تکالیف، امتحانات و مرور هوشمند
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "خلاصه تکالیف، امتحانات و مرور هوشمند",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text("پیشرفت تکالیف: $homeworkPercent٪ ($doneHomeworks از $totalHomeworks مورد انجام شده)", fontSize = 13.sp)
                LinearProgressIndicator(
                    progress = { homeworkPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF43A047)
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge(
                        title = "امتحانات پیش‌رو",
                        value = "$upcomingExamsCount امتحان",
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        title = "مرورهای موعد امروز",
                        value = "$dueReviewsCount مبحث",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}