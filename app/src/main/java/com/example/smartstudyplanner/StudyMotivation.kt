package com.example.smartstudyplanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class StudyBadge(
    val title: String,
    val description: String,
    val isUnlocked: Boolean
)

data class StudyMotivationSummary(
    val currentStreakDays: Int,
    val totalActiveDays: Int,
    val studiedToday: Boolean,
    val badges: List<StudyBadge>
)

fun calculateStudyMotivation(state: PlannerUiState): StudyMotivationSummary {
    val activeDates = mutableSetOf<String>()
    state.studySessions.filter { it.durationMinutes > 0 }.forEach { activeDates.add(it.dateStr) }
    state.snapshots.filter { it.doneCount > 0 }.forEach { activeDates.add(it.dateStr) }

    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val todayStr = formatter.format(cal.time)
    val studiedToday = activeDates.contains(todayStr)

    var streak = 0
    if (studiedToday) {
        while (activeDates.contains(formatter.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
    } else {
        cal.add(Calendar.DAY_OF_YEAR, -1)
        while (activeDates.contains(formatter.format(cal.time))) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
    }

    val totalMinutes = state.studySessions.sumOf { it.durationMinutes }
    val doneHomeworks = state.homeworks.count { it.isDone }
    val hasAdvancedReview = state.spacedReviews.any { it.stage >= 3 }

    val badges = listOf(
        StudyBadge("شروع پرقدرت", "اولین روز مطالعه", activeDates.isNotEmpty()),
        StudyBadge("زنجیره ۳ روزه", "۳ روز مطالعه متوالی", streak >= 3),
        StudyBadge("قهرمان هفته", "۷ روز مطالعه متوالی", streak >= 7),
        StudyBadge("تمرکز طلایی", "۲ ساعت مطالعه با تایمر", totalMinutes >= 120),
        StudyBadge("منظم و دقیق", "انجام ۵ تکلیف درسی", doneHomeworks >= 5),
        StudyBadge("استاد مرور", "رسیدن به مرحله ۳ لایتنر", hasAdvancedReview)
    )

    return StudyMotivationSummary(
        currentStreakDays = streak,
        totalActiveDays = activeDates.size,
        studiedToday = studiedToday,
        badges = badges
    )
}

@Composable
fun StudyStreakCard(
    state: PlannerUiState,
    modifier: Modifier = Modifier
) {
    val motivation = calculateStudyMotivation(state)
    val fireColor = if (motivation.currentStreakDays > 0) Color(0xFFFF6D00) else Color.Gray

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = fireColor,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "زنجیره مطالعه: ${motivation.currentStreakDays} روز متوالی",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            if (motivation.studiedToday)
                                "آفرین! مطالعه امروز ثبت شده است."
                            else
                                "امروز یک پارت مطالعه ثبت کنید تا زنجیره حفظ شود.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            HorizontalDivider()

            val unlockedCount = motivation.badges.count { it.isUnlocked }
            Text(
                "نشان‌های تشویقی ($unlockedCount از ${motivation.badges.size} باز شده):",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(motivation.badges) { badge ->
                    val bgColor = if (badge.isUnlocked)
                        Color(0xFFFFC107).copy(alpha = 0.18f)
                    else
                        MaterialTheme.colorScheme.surfaceVariant

                    val iconTint = if (badge.isUnlocked) Color(0xFFFFA000) else Color.Gray

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (badge.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(badge.title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                badge.description,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}