package com.example.smartstudyplanner

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey

object SubjectColorPalette {
    val options: List<Pair<String, Long>> = listOf(
        "آبی آسمانی" to 0xFF4FC3F7L,
        "سبز زمردی" to 0xFF26A69AL,
        "بنفش یاسی" to 0xFFAB47BCL,
        "نارنجی گرم" to 0xFFFF7043L,
        "زرد کهربایی" to 0xFFFFCA28L,
        "صورتی ملایم" to 0xFFEC407AL,
        "فیروزه‌ای" to 0xFF00ACC1L
    )

    fun colorForName(name: String, customMap: Map<String, Long>): Color {
        customMap[name]?.let { return Color(it) }
        val lower = name.trim()
        return when {
            lower.contains("ریاضی") || lower.contains("هندسه") || lower.contains("حسابان") -> Color(0xFF4FC3F7L)
            lower.contains("فیزیک") || lower.contains("علوم") -> Color(0xFF26A69AL)
            lower.contains("شیمی") || lower.contains("زیست") -> Color(0xFFAB47BCL)
            lower.contains("فارسی") || lower.contains("ادبیات") -> Color(0xFFFF7043L)
            lower.contains("زبان") || lower.contains("عربی") -> Color(0xFFFFCA28L)
            else -> Color(0xFF00ACC1L)
        }
    }
}

@Entity(tableName = "student_profiles")
data class StudentProfile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val grade: String,
    val isMorningShift: Boolean = true,
    val isGiftedSchool: Boolean = false, // مدارس تیزهوشان / سمپاد
    val periodsPerDay: Int = 3, // پشتیبانی از ۳ یا ۴ زنگ یا بیشتر در روز
    val includeThursday: Boolean = false
)

@Entity(tableName = "daily_subject_plans")
data class DailySubjectPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val dayName: String,
    val subjectsText: String
)

@Entity(tableName = "extra_classes")
data class ExtraClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val daysCsv: String,
    val startHour: Int,
    val durationMinutes: Int,
    val hasCommute: Boolean,
    val commuteHours: Float
) {
    val days: List<String>
        get() = daysCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "progress_snapshots")
data class ProgressSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val dateStr: String,
    val weekId: String,
    val monthId: String,
    val doneCount: Int,
    val totalCount: Int
) {
    val percent: Int
        get() = if (totalCount > 0) ((doneCount * 100f) / totalCount).toInt().coerceIn(0, 100) else 0
}

data class DailyScheduleItem(
    val key: String,
    val day: String,
    val timeRange: String,
    val title: String,
    val subjectName: String,
    val category: String, // "مدرسه", "فوق‌برنامه", "مطالعه", "استراحت", "پیشخوانی", "شام"
    val colorHex: Long
)
@Entity(tableName = "homeworks")
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val subjectName: String,
    val title: String,
    val dueDay: String,          // مثلاً "شنبه" یا "فردا"
    val priority: Int = 2,       // 1: عادی، 2: متوسط، 3: فوری
    val isDone: Boolean = false
)
@Entity(tableName = "subject_meta", primaryKeys = ["profileId", "subjectName"])
data class SubjectMetaEntity(
    val profileId: Long,
    val subjectName: String,
    val difficulty: Int = 3,     // میزان سختی: 1 (آسان) تا 5 (بسیار سخت)
    val masteryPercent: Int = 50,// میزان تسلط دانش‌آموز: 0 تا 100 درصد
    val studyGoal: String = ""   // هدف مطالعاتی: مثلاً "۲۰ تست و مرور جزوه"
)
@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val subjectName: String,
    val durationMinutes: Int,    // زمان واقعی مطالعه به دقیقه
    val dateStr: String,         // تاریخ به فرمت yyyy-MM-dd
    val isPartial: Boolean = false // true اگر پارت ناقص مانده باشد
)
@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val subjectName: String,
    val title: String,             // مثلاً "امتحان میان‌ترم فصل ۱ و ۲"
    val examDateMillis: Long,      // تاریخ امتحان به میلی‌ثانیه برای محاسبه شمارش معکوس
    val importance: Int = 2,       // 1: عادی، 2: مهم، 3: نهایی/حیاتی
    val notes: String = ""
)

@Entity(tableName = "spaced_reviews")
data class SpacedReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val subjectName: String,
    val topic: String,             // مبحث یا عنوان درس برای مرور
    val stage: Int = 0,            // مرحله مرور: 0(فردا)، 1(۳ روز)، 2(۷ روز)، 3(۱۵ روز)، 4(۳۰ روز)، 5(تثبیت‌شده)
    val nextReviewMillis: Long     // زمان مرور بعدی
)