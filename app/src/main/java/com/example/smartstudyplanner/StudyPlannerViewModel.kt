package com.example.smartstudyplanner

import android.app.Application
import android.content.Context
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

data class ParentReportSummary(
    val studentName: String,
    val grade: String,
    val totalPlannedSlots: Int,
    val completedSlots: Int,
    val adherencePercent: Int,
    val estimatedStudyHours: Float,
    val weekTrendText: String,
    val monthTrendText: String,
    val parentAdvice: String
)

data class PlannerUiState(
    val profiles: List<StudentProfile> = emptyList(),
    val activeProfile: StudentProfile? = null,
    val settings: AppSettingsState = AppSettingsState(),
    val subjectsByDay: Map<String, String> = defaultSubjectsMap(false),
    val extraClasses: List<ExtraClassEntity> = emptyList(),
    val snapshots: List<ProgressSnapshotEntity> = emptyList(),
    val homeworks: List<HomeworkEntity> = emptyList(),
    val subjectMetas: List<SubjectMetaEntity> = emptyList(),
    val studySessions: List<StudySessionEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val spacedReviews: List<SpacedReviewEntity> = emptyList(),
    val completedKeys: Set<String> = emptySet(),
    val scheduleByDay: Map<String, List<DailyScheduleItem>> = emptyMap(),
    val statusMessage: String? = null
)

private fun defaultSubjectsMap(isGifted: Boolean): Map<String, String> {
    return if (isGifted) {
        mapOf(
            "شنبه" to "ریاضی، فیزیک، شیمی، ادبیات",
            "یکشنبه" to "هندسه، زیست، عربی، زبان انگلیسی",
            "دوشنبه" to "حسابان، فیزیک، مطالعات، تفکر",
            "سه‌شنبه" to "شیمی، ریاضی، ادبیات، هنر",
            "چهارشنبه" to "زیست، هندسه، آمادگی دفاعی، زبان",
            "پنج‌شنبه" to "ریاضی پیشرفته، فیزیک پیشرفته، آزمون، تحلیل",
            "جمعه" to "استراحت و مرور سبک"
        )
    } else {
        mapOf(
            "شنبه" to "ریاضی، فارسی، علوم",
            "یکشنبه" to "عربی، مطالعات اجتماعی، زبان",
            "دوشنبه" to "علوم، ریاضی، پیام‌های آسمان",
            "سه‌شنبه" to "فارسی، زبان انگلیسی، هنر",
            "چهارشنبه" to "ریاضی، علوم، آمادگی دفاعی",
            "پنج‌شنبه" to "تعطیل",
            "جمعه" to "تعطیل"
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudyPlannerViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val dao = db.dao()
    private val prefsStore = UserPreferencesStore(application)
    private val legacyPrefs = application.getSharedPreferences("secure_completion_prefs", Context.MODE_PRIVATE)

    val weekDays: List<String> = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه")

    private fun getTodayWeekDayIndex(): Int {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun getCurrentAcademicWeekNumber(): Int {
        val now = Calendar.getInstance()
        val termStart = Calendar.getInstance().apply {
            val year = if (now.get(Calendar.MONTH) >= Calendar.SEPTEMBER) now.get(Calendar.YEAR) else now.get(Calendar.YEAR) - 1
            set(year, Calendar.SEPTEMBER, 22, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMillis = (now.timeInMillis - termStart.timeInMillis).coerceAtLeast(0L)
        val weekNum = (diffMillis / (7L * 24L * 60L * 60L * 1000L)).toInt() + 1
        return weekNum.coerceAtLeast(1)
    }

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedDayIndex = MutableStateFlow(getTodayWeekDayIndex())
    val selectedDayIndex: StateFlow<Int> = _selectedDayIndex.asStateFlow()

    private val _completedKeysFlow = MutableStateFlow<Set<String>>(emptySet())
    private val _carriedOverByDay = MutableStateFlow(emptyMap<String, List<String>>())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getProfilesOnce()
            if (existing.isEmpty()) {
                val firstId = dao.insertProfile(
                    StudentProfile(
                        name = "دانش‌آموز اول",
                        grade = "نهم",
                        isMorningShift = true,
                        isGiftedSchool = false,
                        periodsPerDay = 3,
                        includeThursday = false
                    )
                )
                seedDefaultSubjects(firstId, isGifted = false)
                prefsStore.setActiveProfileId(firstId)
                _completedKeysFlow.value = legacyPrefs.getStringSet("completed_p_$firstId", emptySet()).orEmpty()
            } else {
                val firstId = existing.first().id
                _completedKeysFlow.value = legacyPrefs.getStringSet("completed_p_$firstId", emptySet()).orEmpty()
            }
        }
    }

    private suspend fun seedDefaultSubjects(profileId: Long, isGifted: Boolean) {
        val defaults = defaultSubjectsMap(isGifted)
        defaults.forEach { (day, text) ->
            dao.upsertSubjectPlan(DailySubjectPlan(profileId = profileId, dayName = day, subjectsText = text))
        }
    }

    private val activeProfileFlow: StateFlow<StudentProfile?> =
        combine(dao.observeProfiles(), prefsStore.settingsFlow) { profiles, settings ->
            profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val subjectPlansFlow: StateFlow<List<DailySubjectPlan>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeSubjectPlans(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val extraClassesFlow: StateFlow<List<ExtraClassEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeExtraClasses(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val snapshotsFlow: StateFlow<List<ProgressSnapshotEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeProgressSnapshots(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val homeworksFlow: StateFlow<List<HomeworkEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeHomeworks(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val subjectMetasFlow: StateFlow<List<SubjectMetaEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeSubjectMetas(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val studySessionsFlow: StateFlow<List<StudySessionEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeStudySessions(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val examsFlow: StateFlow<List<ExamEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeExams(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val spacedReviewsFlow: StateFlow<List<SpacedReviewEntity>> =
        activeProfileFlow.flatMapLatest { profile ->
            if (profile == null) flowOf(emptyList()) else dao.observeSpacedReviews(profile.id)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val settingsAndCarryOverFlow = combine(
        prefsStore.settingsFlow,
        _carriedOverByDay
    ) { settings, carriedOver -> settings to carriedOver }

    val uiState: StateFlow<PlannerUiState> = combine(
        dao.observeProfiles(),
        activeProfileFlow,
        settingsAndCarryOverFlow,
        subjectPlansFlow,
        extraClassesFlow
    ) { profiles, activeProfile, (settings, _), plans, extras ->
        val subjectsMap = weekDays.associateWith { day ->
            plans.firstOrNull { it.dayName == day }?.subjectsText
                ?: defaultSubjectsMap(activeProfile?.isGiftedSchool == true)[day].orEmpty()
        }

        PlannerUiState(
            profiles = profiles,
            activeProfile = activeProfile,
            settings = settings,
            subjectsByDay = subjectsMap,
            extraClasses = extras
        )
    }.combine(snapshotsFlow) { base, snaps ->
        base.copy(snapshots = snaps)
    }.combine(_completedKeysFlow) { base, comp ->
        base.copy(completedKeys = comp)
    }.combine(_statusMessage) { base, msg ->
        base.copy(statusMessage = msg)
    }.combine(homeworksFlow) { base, hw ->
        base.copy(homeworks = hw)
    }.combine(subjectMetasFlow) { base, metas ->
        base.copy(subjectMetas = metas)
    }.combine(studySessionsFlow) { base, sessions ->
        base.copy(studySessions = sessions)
    }.combine(examsFlow) { base, ex ->
        base.copy(exams = ex)
    }.combine(spacedReviewsFlow) { base, rev ->
        val profile = base.activeProfile
        val smartSchedule = if (profile != null) {
            generateScheduleForProfile(
                profile = profile,
                subjectsByDay = base.subjectsByDay,
                extraClasses = base.extraClasses,
                dinnerHour = base.settings.dinnerHour,
                studyStartHour = base.settings.studyStartHour,
                breakMinutes = base.settings.breakMinutes,
                sleepHour = base.settings.sleepHour,
                carriedOverByDay = _carriedOverByDay.value,
                customColorMap = base.settings.toColorMap(),
                subjectMetas = base.subjectMetas,
                exams = base.exams
            )
        } else emptyMap()
        base.copy(spacedReviews = rev, scheduleByDay = smartSchedule)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlannerUiState())

    fun selectDay(index: Int) {
        _selectedDayIndex.value = index.coerceIn(0, weekDays.lastIndex)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleDarkTheme(isDark: Boolean) {
        viewModelScope.launch { prefsStore.setDarkTheme(isDark) }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch {
            prefsStore.setActiveProfileId(profileId)
            val savedSet = legacyPrefs.getStringSet("completed_p_$profileId", emptySet()).orEmpty()
            _completedKeysFlow.value = savedSet
            _carriedOverByDay.value = emptyMap()
            _statusMessage.value = "پروفایل فعال تغییر کرد."
        }
    }

    fun createProfile(name: String, grade: String, isMorningShift: Boolean, isGiftedSchool: Boolean, periodsPerDay: Int) {
        if (name.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val newId = dao.insertProfile(
                StudentProfile(
                    name = name.trim(),
                    grade = grade,
                    isMorningShift = isMorningShift,
                    isGiftedSchool = isGiftedSchool,
                    periodsPerDay = periodsPerDay.coerceIn(1, 8),
                    includeThursday = isGiftedSchool
                )
            )
            seedDefaultSubjects(newId, isGiftedSchool)
            prefsStore.setActiveProfileId(newId)
            _completedKeysFlow.value = emptySet()
            _carriedOverByDay.value = emptyMap()
            _statusMessage.value = "پروفایل «${name.trim()}» اضافه شد."
        }
    }

    fun deleteProfile(profile: StudentProfile) {
        if (uiState.value.profiles.size <= 1) {
            _statusMessage.value = "حداقل باید یک پروفایل دانش‌آموز باقی بماند."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val wasActive = uiState.value.activeProfile?.id == profile.id
            dao.deleteProfile(profile)
            if (wasActive) {
                val remaining = dao.getProfilesOnce()
                remaining.firstOrNull()?.let { prefsStore.setActiveProfileId(it.id) }
            }
            _statusMessage.value = "پروفایل «${profile.name}» حذف شد."
        }
    }

    fun updateActiveProfileConfig(isMorningShift: Boolean, isGiftedSchool: Boolean, periodsPerDay: Int, includeThursday: Boolean) {
        val current = uiState.value.activeProfile ?: return
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateProfile(
                current.copy(
                    isMorningShift = isMorningShift,
                    isGiftedSchool = isGiftedSchool,
                    periodsPerDay = periodsPerDay.coerceIn(1, 8),
                    includeThursday = includeThursday || isGiftedSchool
                )
            )
            _statusMessage.value = "تنظیمات زنگ‌ها و شیفت مدرسه ذخیره شد."
        }
    }

    fun updateStudentProfile(
        profile: StudentProfile,
        newName: String,
        newGrade: String,
        isMorningShift: Boolean,
        isGiftedSchool: Boolean,
        periodsPerDay: Int,
        includeThursday: Boolean
    ) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateProfile(
                profile.copy(
                    name = cleanName,
                    grade = newGrade,
                    isMorningShift = isMorningShift,
                    isGiftedSchool = isGiftedSchool,
                    periodsPerDay = periodsPerDay.coerceIn(1, 8),
                    includeThursday = includeThursday || isGiftedSchool
                )
            )
            _statusMessage.value = "اطلاعات «$cleanName» با موفقیت ویرایش شد."
        }
    }

    fun updateSubjectForDay(dayName: String, text: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSubjectPlan(
                DailySubjectPlan(
                    profileId = profileId,
                    dayName = dayName,
                    subjectsText = text
                )
            )
        }
    }

    fun replaceSubjectInDay(dayName: String, oldSubject: String, newSubject: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        val cleanNew = newSubject.trim()
        if (cleanNew.isEmpty()) return

        val currentText = uiState.value.subjectsByDay[dayName].orEmpty()
        val parts = currentText
            .split("،", ",", "-")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toMutableList()

        val idx = parts.indexOfFirst { it == oldSubject.trim() || it.contains(oldSubject.trim()) }
        if (idx >= 0) {
            parts[idx] = cleanNew
        } else {
            parts.add(cleanNew)
        }

        val updatedText = parts.joinToString("، ")
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSubjectPlan(
                DailySubjectPlan(
                    profileId = profileId,
                    dayName = dayName,
                    subjectsText = updatedText
                )
            )
            _statusMessage.value = "درس روز $dayName به «$cleanNew» تغییر یافت."
        }
    }

    fun setSubjectColor(subjectName: String, colorHex: Long) {
        if (subjectName.isBlank()) return
        viewModelScope.launch {
            prefsStore.setSubjectColor(subjectName, colorHex)
            _statusMessage.value = "رنگ درس «${subjectName.trim()}» ذخیره شد."
        }
    }

    fun addExtraClass(
        name: String,
        days: List<String>,
        startHour: Int,
        durationMinutes: Int,
        hasCommute: Boolean,
        commuteHours: Float
    ) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (name.isBlank() || days.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertExtraClass(
                ExtraClassEntity(
                    profileId = profileId,
                    name = name.trim(),
                    daysCsv = days.joinToString(","),
                    startHour = startHour.coerceIn(6, 22),
                    durationMinutes = durationMinutes.coerceIn(15, 300),
                    hasCommute = hasCommute,
                    commuteHours = commuteHours.coerceIn(0f, 6f)
                )
            )
            _statusMessage.value = "کلاس فوق‌برنامه «${name.trim()}» ثبت شد."
        }
    }

    fun deleteExtraClass(extra: ExtraClassEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteExtraClass(extra)
        }
    }

    fun addHomework(subjectName: String, title: String, dueDay: String, priority: Int) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (subjectName.isBlank() || title.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertHomework(
                HomeworkEntity(
                    profileId = profileId,
                    subjectName = subjectName.trim(),
                    title = title.trim(),
                    dueDay = dueDay,
                    priority = priority.coerceIn(1, 3),
                    isDone = false
                )
            )
            _statusMessage.value = "تکلیف درس «${subjectName.trim()}» ثبت شد."
        }
    }

    fun toggleHomeworkDone(homework: HomeworkEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateHomework(homework.copy(isDone = !homework.isDone))
        }
    }

    fun deleteHomework(homework: HomeworkEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteHomework(homework)
        }
    }

    fun saveSubjectMeta(subjectName: String, difficulty: Int, masteryPercent: Int, studyGoal: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (subjectName.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertSubjectMeta(
                SubjectMetaEntity(
                    profileId = profileId,
                    subjectName = subjectName.trim(),
                    difficulty = difficulty.coerceIn(1, 5),
                    masteryPercent = masteryPercent.coerceIn(0, 100),
                    studyGoal = studyGoal.trim()
                )
            )
            _statusMessage.value = "اطلاعات درس «${subjectName.trim()}» ذخیره شد."
        }
    }

    fun deleteSubjectMeta(meta: SubjectMetaEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSubjectMeta(meta)
        }
    }

    fun recordStudySession(subjectName: String, durationMinutes: Int, isPartial: Boolean) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (durationMinutes <= 0) return
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertStudySession(
                StudySessionEntity(
                    profileId = profileId,
                    subjectName = subjectName.ifBlank { "مطالعه عمومی" },
                    durationMinutes = durationMinutes,
                    dateStr = dateStr,
                    isPartial = isPartial
                )
            )
            val status = if (isPartial) "ناقص" else "کامل"
            _statusMessage.value = "$durationMinutes دقیقه مطالعه ($status) برای «$subjectName» ثبت شد."
        }
    }

    fun addExam(subjectName: String, title: String, daysFromNow: Int, importance: Int, notes: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (subjectName.isBlank() || title.isBlank()) return
        val examMillis = System.currentTimeMillis() + (daysFromNow.coerceAtLeast(0) * 24L * 60L * 60L * 1000L)
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertExam(
                ExamEntity(
                    profileId = profileId,
                    subjectName = subjectName.trim(),
                    title = title.trim(),
                    examDateMillis = examMillis,
                    importance = importance.coerceIn(1, 3),
                    notes = notes.trim()
                )
            )
            _statusMessage.value = "امتحان «${subjectName.trim()}» برای $daysFromNow روز دیگر ثبت شد."
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteExam(exam)
        }
    }

    fun addSpacedReview(subjectName: String, topic: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        if (subjectName.isBlank() || topic.isBlank()) return
        val tomorrowMillis = System.currentTimeMillis() + (24L * 60L * 60L * 1000L)
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertSpacedReview(
                SpacedReviewEntity(
                    profileId = profileId,
                    subjectName = subjectName.trim(),
                    topic = topic.trim(),
                    stage = 0,
                    nextReviewMillis = tomorrowMillis
                )
            )
            _statusMessage.value = "مبحث «${topic.trim()}» به چرخه مرور هوشمند اضافه شد."
        }
    }

    fun advanceSpacedReview(review: SpacedReviewEntity) {
        val intervalsDays = listOf(1, 3, 7, 15, 30)
        val nextStage = (review.stage + 1).coerceAtMost(5)
        val addDays = if (nextStage < intervalsDays.size) intervalsDays[nextStage] else 30
        val nextMillis = System.currentTimeMillis() + (addDays * 24L * 60L * 60L * 1000L)
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateSpacedReview(
                review.copy(stage = nextStage, nextReviewMillis = nextMillis)
            )
            _statusMessage.value = if (nextStage >= 5) {
                "مبحث «${review.topic}» کاملاً تثبیت شد!"
            } else {
                "مرور ثبت شد؛ مرور بعدی $addDays روز دیگر است."
            }
        }
    }

    fun deleteSpacedReview(review: SpacedReviewEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteSpacedReview(review)
        }
    }

    fun saveScheduleSettings(dinnerHour: Int, studyStartHour: Int, breakMinutes: Int, sleepHour: Int) {
        viewModelScope.launch {
            prefsStore.updateScheduleTimes(
                dinnerHour = dinnerHour.coerceIn(18, 23),
                studyStartHour = studyStartHour.coerceIn(6, 20),
                breakMinutes = breakMinutes.coerceIn(5, 30),
                sleepHour = sleepHour.coerceIn(20, 24)
            )
            _statusMessage.value = "تنظیمات ساعت شام، مطالعه، استراحت و خواب ذخیره شد."
        }
    }

    fun rescheduleMissedItemsToNextDay(currentDay: String) {
        val currentIndex = weekDays.indexOf(currentDay)
        if (currentIndex == -1) return
        val nextDay = weekDays[(currentIndex + 1) % weekDays.size]

        val todayItems = uiState.value.scheduleByDay[currentDay].orEmpty()
        val missedSubjects = todayItems
            .filter { it.category == "مطالعه" && !uiState.value.completedKeys.contains(it.key) }
            .map { it.subjectName }
            .distinct()

        if (missedSubjects.isEmpty()) {
            _statusMessage.value = "همه پارت‌های مطالعه امروز انجام شده‌اند."
            return
        }

        val updatedMap = _carriedOverByDay.value.toMutableMap()
        val existingForNext = updatedMap[nextDay].orEmpty()
        updatedMap[nextDay] = (existingForNext + missedSubjects).distinct()
        _carriedOverByDay.value = updatedMap
        _statusMessage.value = "${missedSubjects.size} درس انجام‌نشده به برنامه $nextDay منتقل شد."
    }

    fun toggleCompleted(key: String) {
        val profileId = uiState.value.activeProfile?.id ?: return
        val currentSet = _completedKeysFlow.value.toMutableSet()
        if (currentSet.contains(key)) currentSet.remove(key) else currentSet.add(key)
        _completedKeysFlow.value = currentSet
        legacyPrefs.edit().putStringSet("completed_p_$profileId", currentSet).apply()

        viewModelScope.launch(Dispatchers.IO) {
            saveSnapshotForToday(profileId, uiState.value.scheduleByDay, currentSet)
        }
    }

    private suspend fun saveSnapshotForToday(
        profileId: Long,
        scheduleMap: Map<String, List<DailyScheduleItem>>,
        doneSet: Set<String>
    ) {
        val trackable = scheduleMap.values.flatten().filter {
            it.category == "مطالعه" || it.category == "فوق‌برنامه" || it.category == "پیشخوانی"
        }
        if (trackable.isEmpty()) return
        val done = trackable.count { doneSet.contains(it.key) }
        val now = Calendar.getInstance()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now.time)
        val weekId = "${now.get(Calendar.YEAR)}-W${now.get(Calendar.WEEK_OF_YEAR)}"
        val monthId = "${now.get(Calendar.YEAR)}-M${now.get(Calendar.MONTH) + 1}"

        dao.deleteSnapshotForDate(profileId, dateStr)
        dao.insertProgressSnapshot(
            ProgressSnapshotEntity(
                profileId = profileId,
                dateStr = dateStr,
                weekId = weekId,
                monthId = monthId,
                doneCount = done,
                totalCount = trackable.size
            )
        )
    }

    fun buildParentReport(): ParentReportSummary {
        val state = uiState.value
        val profile = state.activeProfile
        val name = profile?.name ?: "پروفایل"
        val grade = profile?.grade ?: "نامشخص"

        val trackable = state.scheduleByDay.values.flatten().filter {
            it.category == "مطالعه" || it.category == "فوق‌برنامه" || it.category == "پیشخوانی"
        }
        val total = trackable.size
        val done = trackable.count { state.completedKeys.contains(it.key) }
        val percent = if (total > 0) ((done * 100f) / total).toInt() else 0
        val hours = done * 1.0f

        val now = Calendar.getInstance()
        val currWeek = "${now.get(Calendar.YEAR)}-W${now.get(Calendar.WEEK_OF_YEAR)}"
        val prevWeekCal = (now.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -1) }
        val prevWeek = "${prevWeekCal.get(Calendar.YEAR)}-W${prevWeekCal.get(Calendar.WEEK_OF_YEAR)}"

        val currMonth = "${now.get(Calendar.YEAR)}-M${now.get(Calendar.MONTH) + 1}"
        val prevMonthCal = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val prevMonth = "${prevMonthCal.get(Calendar.YEAR)}-M${prevMonthCal.get(Calendar.MONTH) + 1}"

        val thisWeekAvg = state.snapshots.filter { it.weekId == currWeek }.map { it.percent }.average().takeIf { !it.isNaN() }?.toInt() ?: percent
        val lastWeekAvg = state.snapshots.filter { it.weekId == prevWeek }.map { it.percent }.average().takeIf { !it.isNaN() }?.toInt()
        val weekTrend = if (lastWeekAvg != null) {
            val diff = thisWeekAvg - lastWeekAvg
            val sign = if (diff >= 0) "+" else ""
            "این هفته: $thisWeekAvg٪ | هفته قبل: $lastWeekAvg٪ ($sign$diff٪)"
        } else {
            "این هفته: $thisWeekAvg٪ (هنوز سابقه هفته قبل ثبت نشده است)"
        }

        val thisMonthAvg = state.snapshots.filter { it.monthId == currMonth }.map { it.percent }.average().takeIf { !it.isNaN() }?.toInt() ?: percent
        val lastMonthAvg = state.snapshots.filter { it.monthId == prevMonth }.map { it.percent }.average().takeIf { !it.isNaN() }?.toInt()
        val monthTrend = if (lastMonthAvg != null) {
            val diff = thisMonthAvg - lastMonthAvg
            val sign = if (diff >= 0) "+" else ""
            "این ماه: $thisMonthAvg٪ | ماه قبل: $lastMonthAvg٪ ($sign$diff٪)"
        } else {
            "این ماه: $thisMonthAvg٪ (هنوز سابقه ماه قبل ثبت نشده است)"
        }

        val advice = when {
            percent >= 80 -> "عملکرد بسیار منظم و مطلوب است؛ حفظ استراحت کوتاه بین دروس را ادامه دهید."
            percent >= 50 -> "روند قابل قبول است؛ تمرکز بر پارت‌های ناتمام و پیشخوانی شب قبل نتیجه بهتری می‌دهد."
            else -> "میزان انجام پارت‌ها کمتر از انتظار است؛ حجم ساعات مطالعه روزانه یا ساعت شروع را واقع‌بینانه‌تر تنظیم کنید."
        }

        return ParentReportSummary(
            studentName = name,
            grade = grade,
            totalPlannedSlots = total,
            completedSlots = done,
            adherencePercent = percent,
            estimatedStudyHours = hours,
            weekTrendText = weekTrend,
            monthTrendText = monthTrend,
            parentAdvice = advice
        )
    }

    fun exportBackupJson() {
        val state = uiState.value
        val profile = state.activeProfile ?: state.profiles.firstOrNull()
        if (profile == null) {
            _statusMessage.value = "ابتدا یک پروفایل ایجاد یا انتخاب کنید."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val root = JSONObject().apply {
                    put("exportedAt", System.currentTimeMillis())
                    put("profile", JSONObject().apply {
                        put("name", profile.name)
                        put("grade", profile.grade)
                        put("isMorningShift", profile.isMorningShift)
                        put("isGiftedSchool", profile.isGiftedSchool)
                        put("periodsPerDay", profile.periodsPerDay)
                        put("includeThursday", profile.includeThursday)
                    })
                    put("subjects", JSONObject(state.subjectsByDay))
                    put("extras", JSONArray().apply {
                        state.extraClasses.forEach { ex ->
                            put(JSONObject().apply {
                                put("name", ex.name)
                                put("daysCsv", ex.daysCsv)
                                put("startHour", ex.startHour)
                                put("durationMinutes", ex.durationMinutes)
                                put("hasCommute", ex.hasCommute)
                                put("commuteHours", ex.commuteHours)
                            })
                        }
                    })
                }

                val jsonString = root.toString(2)
                val appContext = getApplication<Application>()

                // ذخیره در حافظه داخلی برنامه
                File(appContext.filesDir, "backup_profile_${profile.id}.json")
                    .writeText(jsonString, Charsets.UTF_8)

                // ذخیره در پوشه عمومی Downloads از طریق MediaStore (اندروید 10 به بالا)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val resolver = appContext.contentResolver
                    val existingUri = findBackupUriInDownloads(resolver)
                    if (existingUri != null) {
                        resolver.delete(existingUri, null, null)
                    }
                    val values = android.content.ContentValues().apply {
                        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, "SmartStudy_Backup.json")
                        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IllegalStateException("امکان ایجاد فایل در Downloads وجود ندارد.")
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonString.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("امکان باز کردن جریان نوشتن فایل وجود ندارد.")
                } else {
                    @Suppress("DEPRECATION")
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) downloadsDir.mkdirs()
                    File(downloadsDir, "SmartStudy_Backup.json").writeText(jsonString, Charsets.UTF_8)
                }

                withContext(Dispatchers.Main) {
                    _statusMessage.value = "پشتیبان در پوشه Downloads ذخیره شد (SmartStudy_Backup.json)."
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "خطا در پشتیبان‌گیری: ${e.message}"
                }
            }
        }
    }

    private fun findBackupUriInDownloads(resolver: android.content.ContentResolver): android.net.Uri? {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) return null
        val projection = arrayOf(android.provider.MediaStore.MediaColumns._ID)
        val selection = "${android.provider.MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        val selectionArgs = arrayOf("SmartStudy_Backup.json")
        resolver.query(
            android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(android.provider.MediaStore.MediaColumns._ID))
                return android.content.ContentUris.withAppendedId(
                    android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    id
                )
            }
        }
        return null
    }

    fun restoreBackupJson() {
        val state = uiState.value
        val profile = state.activeProfile ?: state.profiles.firstOrNull()
        if (profile == null) {
            _statusMessage.value = "ابتدا یک پروفایل ایجاد یا انتخاب کنید."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val appContext = getApplication<Application>()
                val jsonText: String? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    val uri = findBackupUriInDownloads(appContext.contentResolver)
                    if (uri != null) {
                        appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    } else {
                        val internalFile = File(appContext.filesDir, "backup_profile_${profile.id}.json")
                        if (internalFile.exists()) internalFile.readText(Charsets.UTF_8) else null
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val downloadsFile = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "SmartStudy_Backup.json"
                    )
                    val internalFile = File(appContext.filesDir, "backup_profile_${profile.id}.json")
                    val targetFile = when {
                        downloadsFile.exists() -> downloadsFile
                        internalFile.exists() -> internalFile
                        else -> null
                    }
                    targetFile?.readText(Charsets.UTF_8)
                }

                if (jsonText.isNullOrBlank()) {
                    withContext(Dispatchers.Main) {
                        _statusMessage.value = "فایل پشتیبان پیدا نشد؛ ابتدا دکمه پشتیبان‌گیری را بزنید."
                    }
                    return@launch
                }

                val root = JSONObject(jsonText)
                val pObj = root.optJSONObject("profile")
                if (pObj != null) {
                    dao.updateProfile(
                        profile.copy(
                            name = pObj.optString("name", profile.name),
                            grade = pObj.optString("grade", profile.grade),
                            isMorningShift = pObj.optBoolean("isMorningShift", profile.isMorningShift),
                            isGiftedSchool = pObj.optBoolean("isGiftedSchool", profile.isGiftedSchool),
                            periodsPerDay = pObj.optInt("periodsPerDay", profile.periodsPerDay),
                            includeThursday = pObj.optBoolean("includeThursday", profile.includeThursday)
                        )
                    )
                }

                val subjObj = root.optJSONObject("subjects")
                if (subjObj != null) {
                    weekDays.forEach { day ->
                        if (subjObj.has(day)) {
                            dao.upsertSubjectPlan(
                                DailySubjectPlan(
                                    profileId = profile.id,
                                    dayName = day,
                                    subjectsText = subjObj.optString(day, "")
                                )
                            )
                        }
                    }
                }

                val extrasArr = root.optJSONArray("extras")
                if (extrasArr != null) {
                    val currentExtras = dao.getExtraClassesOnce(profile.id)
                    currentExtras.forEach { dao.deleteExtraClass(it) }
                    for (i in 0 until extrasArr.length()) {
                        val exObj = extrasArr.optJSONObject(i) ?: continue
                        dao.insertExtraClass(
                            ExtraClassEntity(
                                profileId = profile.id,
                                name = exObj.optString("name", "کلاس"),
                                daysCsv = exObj.optString("daysCsv", "شنبه"),
                                startHour = exObj.optInt("startHour", 17),
                                durationMinutes = exObj.optInt("durationMinutes", 60),
                                hasCommute = exObj.optBoolean("hasCommute", false),
                                commuteHours = exObj.optDouble("commuteHours", 0.0).toFloat()
                            )
                        )
                    }
                }

                withContext(Dispatchers.Main) {
                    _statusMessage.value = "اطلاعات پشتیبان با موفقیت بازیابی شد."
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _statusMessage.value = "خطا در بازیابی: ${e.message}"
                }
            }
        }
    }
    private fun isSpecializedSubject(subject: String): Boolean {
        val keywords = listOf("ریاضی", "فیزیک", "شیمی", "زیست", "هندسه", "حسابان", "علوم", "کامپیوتر")
        return keywords.any { subject.contains(it) }
    }

    private fun arrangeAlternatingSubjects(rawSubjects: List<String>): List<String> {
        if (rawSubjects.size <= 1) return rawSubjects
        val specialized = rawSubjects.filter { isSpecializedSubject(it) }.toMutableList()
        val general = rawSubjects.filterNot { isSpecializedSubject(it) }.toMutableList()
        if (specialized.isEmpty() || general.isEmpty()) return rawSubjects

        val result = mutableListOf<String>()
        var lastWasSpecialized = false
        while (specialized.isNotEmpty() || general.isNotEmpty()) {
            if (!lastWasSpecialized && specialized.isNotEmpty()) {
                result.add(specialized.removeAt(0))
                lastWasSpecialized = true
            } else if (general.isNotEmpty()) {
                result.add(general.removeAt(0))
                lastWasSpecialized = false
            } else {
                result.add(specialized.removeAt(0))
                lastWasSpecialized = true
            }
        }
        return result
    }

    private fun generateScheduleForProfile(
        profile: StudentProfile,
        subjectsByDay: Map<String, String>,
        extraClasses: List<ExtraClassEntity>,
        dinnerHour: Int,
        studyStartHour: Int,
        breakMinutes: Int,
        sleepHour: Int,
        carriedOverByDay: Map<String, List<String>>,
        customColorMap: Map<String, Long>,
        subjectMetas: List<SubjectMetaEntity> = emptyList(),
        exams: List<ExamEntity> = emptyList()
    ): Map<String, List<DailyScheduleItem>> {
        val out = mutableMapOf<String, List<DailyScheduleItem>>()
        val nowMillis = System.currentTimeMillis()
        val todayIdx = getTodayWeekDayIndex()
        val metaBySubject = subjectMetas.associateBy { it.subjectName.trim() }

        for (i in weekDays.indices) {
            val day = weekDays[i]
            val nextDay = weekDays[(i + 1) % weekDays.size]
            val dayItems = mutableListOf<DailyScheduleItem>()

            val daysOffsetFromToday = (i - todayIdx + 7) % 7
            val urgentExamSubjects = exams.filter { exam ->
                val totalDaysLeft = ceil(
                    (exam.examDateMillis - nowMillis) / (24.0 * 60.0 * 60.0 * 1000.0)
                ).toInt()
                val daysUntilExamOnThisDay = totalDaysLeft - daysOffsetFromToday
                daysUntilExamOnThisDay in 1..7
            }.map { it.subjectName.trim() }.toSet()

            val isSchoolDay = when (day) {
                "جمعه" -> false
                "پنج‌شنبه" -> profile.includeThursday || profile.isGiftedSchool
                else -> true
            }

            val dayRawList = subjectsByDay[day]
                .orEmpty()
                .split("،", ",", "-")
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "تعطیل" }

            val limitedSchoolSubjects = if (isSchoolDay) {
                val baseList = dayRawList.ifEmpty { listOf("درس ۱", "درس ۲", "درس ۳", "درس ۴") }
                baseList.take(profile.periodsPerDay)
            } else emptyList()

            if (isSchoolDay) {
                val periodText = limitedSchoolSubjects.joinToString(" | ")
                val range = if (profile.isMorningShift) "07:30 تا 13:00" else "13:00 تا 18:00"
                val title = "مدرسه (${profile.periodsPerDay} زنگ): $periodText"
                dayItems.add(
                    DailyScheduleItem(
                        key = "p${profile.id}|$day|$range|$title",
                        day = day,
                        timeRange = range,
                        title = title,
                        subjectName = limitedSchoolSubjects.firstOrNull() ?: "مدرسه",
                        category = "مدرسه",
                        colorHex = SubjectColorPalette.colorForName("مدرسه", customColorMap).value.toLong()
                    )
                )
            }

            val busyHours = mutableSetOf<Int>()
            if (isSchoolDay) {
                if (profile.isMorningShift) busyHours.addAll(7..13) else busyHours.addAll(13..18)
            }
            busyHours.add(dinnerHour)

            val todayExtras = extraClasses.filter { it.days.contains(day) }
            for (extra in todayExtras) {
                val commuteHoursRounded = if (extra.hasCommute) extra.commuteHours.toInt().coerceAtLeast(1) else 0
                val classHours = (extra.durationMinutes / 60.0).coerceAtLeast(1.0).toInt()
                val totalHours = (classHours + commuteHoursRounded).coerceAtLeast(1)
                val range = "${extra.startHour}:00 تا ${extra.startHour + totalHours}:00"
                val commuteNote = if (extra.hasCommute) " (+${extra.commuteHours} ساعت رفت‌وآمد)" else ""
                val title = "${extra.name}$commuteNote"
                dayItems.add(
                    DailyScheduleItem(
                        key = "p${profile.id}|$day|$range|$title",
                        day = day,
                        timeRange = range,
                        title = title,
                        subjectName = extra.name,
                        category = "فوق‌برنامه",
                        colorHex = SubjectColorPalette.colorForName(extra.name, customColorMap).value.toLong()
                    )
                )
                for (h in extra.startHour until (extra.startHour + totalHours)) {
                    busyHours.add(h)
                }
            }

            val carriedOver = carriedOverByDay[day].orEmpty()
            val basePool = (carriedOver + limitedSchoolSubjects).ifEmpty {
                subjectsByDay[day].orEmpty()
                    .split("،", ",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && it != "تعطیل" }
                    .ifEmpty { listOf("مرور و تست‌زنی", "ادبیات و زبان") }
            }

            val prioritizedPool = (urgentExamSubjects.toList() + basePool).distinct().sortedByDescending { subj ->
                var score = 0
                if (urgentExamSubjects.any { subj.contains(it) || it.contains(subj) }) score += 100
                val meta = metaBySubject.entries.firstOrNull { subj.contains(it.key) || it.key.contains(subj) }?.value
                if (meta != null) {
                    if (meta.difficulty >= 4) score += 30
                    if (meta.masteryPercent < 50) score += 25
                }
                if (carriedOver.contains(subj)) score += 40
                score
            }
            val studyPool = if (urgentExamSubjects.isEmpty() && subjectMetas.isEmpty()) {
                arrangeAlternatingSubjects(basePool)
            } else {
                prioritizedPool
            }

            val nextDayPool = subjectsByDay[nextDay]
                .orEmpty()
                .split("،", ",", "-")
                .map { it.trim() }
                .filter { it.isNotBlank() && it != "تعطیل" }
                .ifEmpty { listOf("دروس فردا") }

            var subjIdx = 0
            var previewAdded = false
            val startH = if (day == "جمعه" && studyStartHour > 12) 9 else studyStartHour
            val lastStudyHour = (sleepHour - 1).coerceAtLeast(startH)

            for (hour in startH..lastStudyHour) {
                if (hour !in busyHours) {
                    val isLastSlot = (hour == lastStudyHour || (hour + 1) in busyHours)
                    if (!previewAdded && isLastSlot) {
                        val previewTitle = "پیشخوانی روز بعد ($nextDay): ${nextDayPool.joinToString("، ")}"
                        val previewRange = "$hour:00 تا ${hour + 1}:00"
                        dayItems.add(
                            DailyScheduleItem(
                                key = "p${profile.id}|$day|$previewRange|$previewTitle",
                                day = day,
                                timeRange = previewRange,
                                title = previewTitle,
                                subjectName = nextDayPool.firstOrNull() ?: "پیشخوانی",
                                category = "پیشخوانی",
                                colorHex = SubjectColorPalette.colorForName(nextDayPool.firstOrNull() ?: "", customColorMap).value.toLong()
                            )
                        )
                        previewAdded = true
                    } else {
                        val currentSubject = studyPool[subjIdx % studyPool.size]
                        val tag = if (isSpecializedSubject(currentSubject)) "تخصصی" else "عمومی"
                        val carriedTag = if (carriedOver.contains(currentSubject)) " [جبرانی]" else ""
                        val isUrgentExam = urgentExamSubjects.any { currentSubject.contains(it) || it.contains(currentSubject) }
                        val meta = metaBySubject.entries.firstOrNull { currentSubject.contains(it.key) || it.key.contains(currentSubject) }?.value
                        val smartTag = when {
                            isUrgentExam -> " [امتحان نزدیک]"
                            meta != null && (meta.difficulty >= 4 || meta.masteryPercent < 50) -> " [اولویت بالا]"
                            else -> ""
                        }
                        val range = "$hour:00 تا ${hour + 1}:00"
                        val title = "مطالعه ($tag)$carriedTag$smartTag: $currentSubject"
                        val cHex = SubjectColorPalette.colorForName(currentSubject, customColorMap).value.toLong()
                        dayItems.add(
                            DailyScheduleItem(
                                key = "p${profile.id}|$day|$range|$title",
                                day = day,
                                timeRange = range,
                                title = title,
                                subjectName = currentSubject,
                                category = "مطالعه",
                                colorHex = cHex
                            )
                        )
                        subjIdx++

                        if ((hour + 1) <= lastStudyHour && (hour + 1) !in busyHours) {
                            val breakRange = "$hour:${60 - breakMinutes} تا ${hour + 1}:00"
                            val breakTitle = "استراحت کوتاه بین دروس ($breakMinutes دقیقه)"
                            dayItems.add(
                                DailyScheduleItem(
                                    key = "p${profile.id}|$day|$breakRange|$breakTitle",
                                    day = day,
                                    timeRange = breakRange,
                                    title = breakTitle,
                                    subjectName = "استراحت",
                                    category = "استراحت",
                                    colorHex = 0xFF78909CL
                                )
                            )
                        }
                    }
                }
            }

            val dinnerRange = "$dinnerHour:00 تا ${dinnerHour + 1}:00"
            val dinnerTitle = "صرف شام و استراحت"
            dayItems.add(
                DailyScheduleItem(
                    key = "p${profile.id}|$day|$dinnerRange|$dinnerTitle",
                    day = day,
                    timeRange = dinnerRange,
                    title = dinnerTitle,
                    subjectName = "شام",
                    category = "شام",
                    colorHex = 0xFF8D6E63L
                )
            )

            dayItems.add(
                DailyScheduleItem(
                    key = "p${profile.id}|$day|$sleepHour:00|sleep",
                    day = day,
                    timeRange = "$sleepHour:00 به بعد",
                    title = "زمان خواب و استراحت شبانه",
                    subjectName = "خواب",
                    category = "خواب",
                    colorHex = 0xFF5C6BC0L
                )
            )

            out[day] = dayItems.sortedBy {
                it.timeRange.substringBefore(":").trim().toIntOrNull() ?: 0
            }
        }

        return out
    }
}

