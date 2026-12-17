package com.example.smartstudyplanner

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.AudioManager
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.Calendar

val VazirFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: StudyPlannerViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val isDarkTheme = state.settings.isDarkTheme

            val colorScheme = if (isDarkTheme) {
                darkColorScheme(
                    primary = Color(0xFF4FC3F7),
                    onPrimary = Color(0xFF003549),
                    background = Color(0xFF0F1419),
                    surface = Color(0xFF1A222B),
                    surfaceVariant = Color(0xFF232D38),
                    onBackground = Color(0xFFE6E1E5),
                    onSurface = Color(0xFFE6E1E5)
                )
            } else {
                lightColorScheme(
                    primary = Color(0xFF0277BD),
                    onPrimary = Color.White,
                    background = Color(0xFFF4F7FA),
                    surface = Color.White,
                    surfaceVariant = Color(0xFFE8EEF5),
                    onBackground = Color(0xFF1A1C1E),
                    onSurface = Color(0xFF1A1C1E)
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = Typography(
                        bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = VazirFontFamily),
                        bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = VazirFontFamily),
                        titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = VazirFontFamily, fontWeight = FontWeight.Bold),
                        titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = VazirFontFamily, fontWeight = FontWeight.Bold),
                        labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = VazirFontFamily, fontWeight = FontWeight.Bold)
                    )
                ) {
                    SmartStudyPlannerScreen(
                        vm = vm,
                        state = state,
                        onToggleTheme = { vm.toggleDarkTheme(!isDarkTheme) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartStudyPlannerScreen(
    vm: StudyPlannerViewModel,
    state: PlannerUiState,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val grades = listOf("هفتم", "هشتم", "نهم", "دهم", "یازدهم", "دوازدهم")

    var selectedTab by remember { mutableIntStateOf(0) } // 0: ساخت برنامه, 1: برنامه هفتگی, 2: گزارش والدین, 3: پروفایل‌ها, 4: تکالیف
    val selectedDayIndex by vm.selectedDayIndex.collectAsState()

    var showAboutDialog by remember { mutableStateOf(false) }
    var showFocusModeDialog by remember { mutableStateOf(false) }
    var showCreateProfileDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<StudentProfile?>(null) }
    var showTimerDialog by remember { mutableStateOf(false) }

    var askHasExtraClassDialog by remember { mutableStateOf(false) }
    var showAddExtraClassDialog by remember { mutableStateOf(false) }
    var askAnotherExtraClassDialog by remember { mutableStateOf(false) }

    val activeProfile = state.activeProfile
    val academicWeek = remember(activeProfile?.id) { vm.getCurrentAcademicWeekNumber() }
    val todayDayName = vm.weekDays.getOrElse(selectedDayIndex) { "شنبه" }

    // وضعیت محلی پایدار برای جلوگیری از برگشت مقادیر هنگام تایپ یا ذخیره
    var isMorningDraft by remember(activeProfile?.id) { mutableStateOf(activeProfile?.isMorningShift ?: true) }
    var periodsPerDay by remember(activeProfile?.id) { mutableStateOf((activeProfile?.periodsPerDay ?: 3).toString()) }
    var includeThursday by remember(activeProfile?.id) { mutableStateOf(activeProfile?.includeThursday ?: false) }
    var isGiftedSchool by remember(activeProfile?.id) { mutableStateOf(activeProfile?.isGiftedSchool ?: false) }

    val draftSubjectsByDay = remember(activeProfile?.id) {
        mutableStateMapOf<String, String>().apply {
            vm.weekDays.forEach { d -> put(d, state.subjectsByDay[d] ?: "") }
        }
    }
    LaunchedEffect(activeProfile?.id) {
        vm.weekDays.forEach { d ->
            draftSubjectsByDay[d] = state.subjectsByDay[d] ?: ""
        }
    }

    var dinnerHour by remember(activeProfile?.id) { mutableStateOf(state.settings.dinnerHour.toString()) }
    var studyStartHour by remember(activeProfile?.id) { mutableStateOf(state.settings.studyStartHour.toString()) }
    var breakMinutes by remember(activeProfile?.id) { mutableStateOf(state.settings.breakMinutes.toString()) }
    var sleepHour by remember(activeProfile?.id) { mutableStateOf(state.settings.sleepHour.toString()) }
    val activeDays = if (includeThursday || isGiftedSchool) vm.weekDays.take(6) else vm.weekDays.take(5)

    var colorSubjectInput by remember { mutableStateOf("ریاضی") }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.clearStatusMessage()
        }
    }

    fun activateFocusAndSilencePhone() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (!notificationManager.isNotificationPolicyAccessGranted) {
            Toast.makeText(
                context,
                "برای سایلنت کامل گوشی، مجوز دسترسی به مزاحم‌نشدن را فعال کنید.",
                Toast.LENGTH_LONG
            ).show()
            try {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            } catch (_: Exception) {
            }
        }

        try {
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        } catch (_: SecurityException) {
            try {
                audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            } catch (_: Exception) {
            }
        }
        showFocusModeDialog = true
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(context, "مجوز اعلان برای نمایش یادآور لازم است.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("برنامه‌ریز هوشمند درسی • هفته $academicWeek", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "امروز: $todayDayName | ${activeProfile?.name ?: "پروفایل"} (${activeProfile?.grade ?: "-"})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { activateFocusAndSilencePhone() }) {
                        Icon(Icons.Default.DoNotDisturbOn, contentDescription = "حالت تمرکز و سایلنت")
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (state.settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "تغییر تم"
                        )
                    }
                    IconButton(onClick = { showAboutDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "درباره برنامه")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    label = { Text("ساخت برنامه", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    label = { Text("برنامه هفتگی", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null) },
                    label = { Text("گزارش والدین", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.School, contentDescription = null) },
                    label = { Text("پروفایل‌ها", fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                    label = { Text("تکالیف", fontSize = 11.sp) }
                )
            }
        }
    ) { paddingValues ->
        when (selectedTab) {
            0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.profiles.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.profiles, key = { it.id }) { student ->
                                FilterChip(
                                    selected = student.id == activeProfile?.id,
                                    onClick = { vm.switchProfile(student.id) },
                                    label = { Text("${student.name} (${student.grade})", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    // کارت ۱: شیفت، تعداد زنگ در روز و پنج‌شنبه تیزهوشان
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("۱. شیفت مدرسه، تعداد زنگ و پنج‌شنبه", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = isMorningDraft,
                                    onClick = { isMorningDraft = true },
                                    label = { Text("شیفت صبح") }
                                )
                                FilterChip(
                                    selected = !isMorningDraft,
                                    onClick = { isMorningDraft = false },
                                    label = { Text("شیفت بعدازظهر") }
                                )
                            }

                            OutlinedTextField(
                                value = periodsPerDay,
                                onValueChange = { if (it.length <= 1) periodsPerDay = it.filter { c -> c.isDigit() } },
                                label = { Text("تعداد زنگ در روز (مثلاً 3 یا 4 زنگ)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("دانش‌آموز تیزهوشان / کلاس پنج‌شنبه", fontSize = 13.sp)
                                Switch(
                                    checked = includeThursday || isGiftedSchool,
                                    onCheckedChange = { checked ->
                                        includeThursday = checked
                                        isGiftedSchool = checked
                                    }
                                )
                            }

                            Button(
                                onClick = {
                                    vm.updateActiveProfileConfig(
                                        isMorningShift = isMorningDraft,
                                        isGiftedSchool = isGiftedSchool,
                                        periodsPerDay = periodsPerDay.toIntOrNull() ?: 3,
                                        includeThursday = includeThursday || isGiftedSchool
                                    )
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("ذخیره تنظیمات مدرسه")
                            }
                        }
                    }

                    // کارت ۲: دروس هفتگی
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("۲. برنامه هفتگی دروس مدرسه", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "نام درس‌ها را با کاما (،) جدا کنید؛ مثلاً: ریاضی، فیزیک، شیمی، ادبیات",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                            val activeDays = if (includeThursday || isGiftedSchool) vm.weekDays.take(6) else vm.weekDays.take(5)
                            activeDays.forEach { day ->
                                OutlinedTextField(
                                    value = draftSubjectsByDay[day] ?: "",
                                    onValueChange = { updated ->
                                        draftSubjectsByDay[day] = updated
                                        vm.updateSubjectForDay(day, updated)
                                    },
                                    label = { Text("دروس روز $day") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                        }
                    }

                    // کارت ۳: شخصی‌سازی رنگ دروس
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("۳. شخصی‌سازی رنگ دروس", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = colorSubjectInput,
                                onValueChange = { colorSubjectInput = it },
                                label = { Text("نام درس (مثلاً ریاضی، فیزیک، زیست)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SubjectColorPalette.options) { (_, hex) ->
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .clickable {
                                                vm.setSubjectColor(colorSubjectInput, hex)
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // کارت ۴: کلاس‌های فوق‌برنامه
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("۴. کلاس‌های فوق‌برنامه", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Button(onClick = { askHasExtraClassDialog = true }) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("پرسش / افزودن")
                                }
                            }
                            state.extraClasses.forEach { extra ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(extra.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${extra.days.joinToString("، ")} | شروع ${extra.startHour}:00 (${extra.durationMinutes} دقیقه)",
                                                fontSize = 12.sp
                                            )
                                        }
                                        IconButton(onClick = { vm.deleteExtraClass(extra) }) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // کارت ۵: ساعت شام، شروع مطالعه، استراحت و خواب
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("۵. ساعت شام، شروع مطالعه، استراحت و خواب", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            OutlinedTextField(
                                value = dinnerHour,
                                onValueChange = { if (it.length <= 2) dinnerHour = it.filter { c -> c.isDigit() } },
                                label = { Text("زمان شام (مثلاً 21)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = studyStartHour,
                                onValueChange = { if (it.length <= 2) studyStartHour = it.filter { c -> c.isDigit() } },
                                label = { Text("ساعت شروع درس خواندن (مثلاً 8 یا 16)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = breakMinutes,
                                onValueChange = { if (it.length <= 2) breakMinutes = it.filter { c -> c.isDigit() } },
                                label = { Text("فاصله استراحت بین دروس (دقیقه، مثلاً 15)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = sleepHour,
                                onValueChange = { if (it.length <= 2) sleepHour = it.filter { c -> c.isDigit() } },
                                label = { Text("ساعت خواب شبانه (مثلاً 22 یا 23)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    vm.updateActiveProfileConfig(
                                        isMorningShift = isMorningDraft,
                                        isGiftedSchool = isGiftedSchool,
                                        periodsPerDay = periodsPerDay.toIntOrNull() ?: 3,
                                        includeThursday = includeThursday || isGiftedSchool
                                    )
                                    activeDays.forEach { d ->
                                        vm.updateSubjectForDay(d, draftSubjectsByDay[d].orEmpty())
                                    }
                                    vm.saveScheduleSettings(
                                        dinnerHour = dinnerHour.toIntOrNull() ?: 21,
                                        studyStartHour = studyStartHour.toIntOrNull() ?: 16,
                                        breakMinutes = breakMinutes.toIntOrNull() ?: 15,
                                        sleepHour = sleepHour.toIntOrNull() ?: 22
                                    )
                                    selectedTab = 1
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("اعمال و مشاهده برنامه هفتگی")
                            }
                        }
                    }
                }
            }

            1 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth().clickable { activateFocusAndSilencePhone() }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.PhoneDisabled, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("گوشی را کنار بگذارید", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("وقتی درستان تمام شد بهت خبر می‌دم. (سایلنت خودکار)", fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                exportScheduleToPdf(
                                    context = context,
                                    studentName = activeProfile?.name ?: "پروفایل",
                                    grade = activeProfile?.grade ?: "",
                                    weekDays = vm.weekDays,
                                    schedule = state.scheduleByDay
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("خروجی PDF", fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val dayName = vm.weekDays[selectedDayIndex]
                                    scheduleRemindersForDay(context, dayName, state.scheduleByDay[dayName].orEmpty())
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("یادآور امروز", fontSize = 13.sp)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { vm.rescheduleMissedItemsToNextDay(vm.weekDays[selectedDayIndex]) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("انتقال پارت‌های انجام‌نشده امروز به فردا", fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(8.dp))

                    Button(
                        onClick = { showTimerDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("شروع تایمر هوشمند مطالعه (پومودورو)", fontSize = 13.sp)
                    }

                    Spacer(Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(vm.weekDays.size) { index ->
                            FilterChip(
                                selected = selectedDayIndex == index,
                                onClick = { vm.selectDay(index) },
                                label = { Text(vm.weekDays[index]) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val currentDay = vm.weekDays[selectedDayIndex]
                    val dayItems = state.scheduleByDay[currentDay].orEmpty()

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(dayItems, key = { it.key }) { slot ->
                            val isCheckable = slot.category == "مطالعه" || slot.category == "فوق‌برنامه" || slot.category == "پیشخوانی"
                            val isDone = state.completedKeys.contains(slot.key)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isCheckable) { vm.toggleCompleted(slot.key) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(slot.colorHex))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    if (isCheckable) {
                                        Checkbox(checked = isDone, onCheckedChange = { vm.toggleCompleted(slot.key) })
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            slot.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(slot.category, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                        Text(
                                            slot.timeRange,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                ParentReportScreen(
                    vm = vm,
                    state = state,
                    modifier = Modifier.padding(paddingValues)
                )
            }

            3 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("مدیریت پروفایل‌ها", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Button(onClick = { showCreateProfileDialog = true }) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("پروفایل جدید")
                                }
                            }

                            state.profiles.forEach { prof ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (prof.id == activeProfile?.id)
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth().clickable { vm.switchProfile(prof.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prof.name, fontWeight = FontWeight.Bold)
                                            Text(
                                                "پایه ${prof.grade} • ${prof.periodsPerDay} زنگ در روز • ${if (prof.isGiftedSchool) "تیزهوشان" else "عادی"}",
                                                fontSize = 12.sp
                                            )
                                        }
                                        if (prof.id == activeProfile?.id) {
                                            Text("فعال", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                        }
                                        IconButton(onClick = { editingProfile = prof }) {
                                            Icon(
                                                imageVector = Icons.Default.EditNote,
                                                contentDescription = "ویرایش پروفایل",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (state.profiles.size > 1) {
                                            IconButton(onClick = { vm.deleteProfile(prof) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "حذف پروفایل",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("پشتیبان‌گیری و بازیابی امن اطلاعات", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("اطلاعات پروفایل، دروس و کلاس‌های فوق‌برنامه در پایگاه داده Room و حافظه امن ذخیره می‌شوند.", fontSize = 12.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.exportBackupJson() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("پشتیبان‌گیری")
                                }

                                OutlinedButton(
                                    onClick = { vm.restoreBackupJson() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("بازیابی")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                HomeworkAndSubjectsScreen(
                    vm = vm,
                    state = state,
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }

    if (showTimerDialog) {
        StudyTimerDialog(
            onDismiss = { showTimerDialog = false },
            onSaveSession = { subject, minutes, isPartial ->
                vm.recordStudySession(subject, minutes, isPartial)
            }
        )
    }

    if (showCreateProfileDialog) {
        CreateProfileDialog(
            grades = grades,
            onDismiss = { showCreateProfileDialog = false },
            onCreate = { name, grade, morning, gifted, periods ->
                vm.createProfile(name, grade, morning, gifted, periods)
                showCreateProfileDialog = false
            }
        )
    }

    if (editingProfile != null) {
        val targetProfile = editingProfile!!
        EditProfileDialog(
            profile = targetProfile,
            grades = grades,
            onDismiss = { editingProfile = null },
            onSave = { newName, newGrade, morning, gifted, periodsCount, thu ->
                vm.updateStudentProfile(
                    profile = targetProfile,
                    newName = newName,
                    newGrade = newGrade,
                    isMorningShift = morning,
                    isGiftedSchool = gifted,
                    periodsPerDay = periodsCount,
                    includeThursday = thu
                )
                editingProfile = null
            }
        )
    }

    if (showFocusModeDialog) {
        AlertDialog(
            onDismissRequest = { showFocusModeDialog = false },
            title = { Text("گوشی را کنار بگذارید") },
            text = { Text("وقتی درستان تمام شد بهت خبر می‌دم. گوشی در حالت بی‌صدا قرار گرفت.") },
            confirmButton = { Button(onClick = { showFocusModeDialog = false }) { Text("باشه") } }
        )
    }

    if (askHasExtraClassDialog) {
        AlertDialog(
            onDismissRequest = { askHasExtraClassDialog = false },
            title = { Text("کلاس فوق‌برنامه") },
            text = { Text("آیا کلاس فوق‌برنامه دارید؟") },
            confirmButton = {
                Button(onClick = {
                    askHasExtraClassDialog = false
                    showAddExtraClassDialog = true
                }) { Text("بله") }
            },
            dismissButton = { TextButton(onClick = { askHasExtraClassDialog = false }) { Text("خیر") } }
        )
    }

    if (showAddExtraClassDialog) {
        AddExtraClassDialog(
            weekDays = vm.weekDays,
            onDismiss = { showAddExtraClassDialog = false },
            onSave = { name, days, startH, durMin, hasCommute, commuteH ->
                vm.addExtraClass(name, days, startH, durMin, hasCommute, commuteH)
                showAddExtraClassDialog = false
                askAnotherExtraClassDialog = true
            }
        )
    }

    if (askAnotherExtraClassDialog) {
        AlertDialog(
            onDismissRequest = { askAnotherExtraClassDialog = false },
            title = { Text("کلاس فوق‌برنامه دیگر") },
            text = { Text("آیا کلاس فوق‌برنامه دیگری دارید؟") },
            confirmButton = {
                Button(onClick = {
                    askAnotherExtraClassDialog = false
                    showAddExtraClassDialog = true
                }) { Text("بله") }
            },
            dismissButton = { TextButton(onClick = { askAnotherExtraClassDialog = false }) { Text("خیر") } }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("درباره برنامه‌ریز هوشمند درسی") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("نسخه: 2.4 (MVVM + Room + DataStore + Pomodoro + Streak)")
                    Text("طراحی و توسعه: احمد جعفری", fontWeight = FontWeight.Bold)
                    Text("هفته درسی جاری: هفته $academicWeek")
                    Text("© 2026 احمد جعفری - تمامی حقوق محفوظ است.", fontSize = 12.sp)
                }
            }            ,
            confirmButton = { Button(onClick = { showAboutDialog = false }) { Text("بستن") } }
        )
    }
}

@Composable
fun CreateProfileDialog(
    grades: List<String>,
    onDismiss: () -> Unit,
    onCreate: (String, String, Boolean, Boolean, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableStateOf("نهم") }
    var isMorning by remember { mutableStateOf(true) }
    var isGifted by remember { mutableStateOf(false) }
    var periods by remember { mutableStateOf("4") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("افزودن پروفایل جدید", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروفایل یا دانش‌آموز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(grades) { g ->
                        FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text(g) })
                    }
                }
                OutlinedTextField(
                    value = periods,
                    onValueChange = { if (it.length <= 1) periods = it.filter { c -> c.isDigit() } },
                    label = { Text("تعداد زنگ در روز (مثلاً 4)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { isGifted = !isGifted }) {
                    Checkbox(checked = isGifted, onCheckedChange = { isGifted = it })
                    Text("مدارس تیزهوشان / کلاس پنج‌شنبه", fontSize = 13.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onCreate(name, selectedGrade, isMorning, isGifted, periods.toIntOrNull() ?: 4)
                            }
                        }
                    ) { Text("ایجاد") }
                }
            }
        }
    }
}

@Composable
fun EditProfileDialog(
    profile: StudentProfile,
    grades: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, Boolean, Int, Boolean) -> Unit
) {
    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var selectedGrade by remember(profile.id) { mutableStateOf(profile.grade) }
    var isMorning by remember(profile.id) { mutableStateOf(profile.isMorningShift) }
    var isGifted by remember(profile.id) { mutableStateOf(profile.isGiftedSchool) }
    var includeThu by remember(profile.id) { mutableStateOf(profile.includeThursday) }
    var periods by remember(profile.id) { mutableStateOf(profile.periodsPerDay.toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ویرایش مشخصات پروفایل", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام پروفایل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(grades) { g ->
                        FilterChip(selected = selectedGrade == g, onClick = { selectedGrade = g }, label = { Text(g) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isMorning,
                        onClick = { isMorning = true },
                        label = { Text("شیفت صبح") }
                    )
                    FilterChip(
                        selected = !isMorning,
                        onClick = { isMorning = false },
                        label = { Text("شیفت بعدازظهر") }
                    )
                }
                OutlinedTextField(
                    value = periods,
                    onValueChange = { if (it.length <= 1) periods = it.filter { c -> c.isDigit() } },
                    label = { Text("تعداد زنگ در روز") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        isGifted = !isGifted
                        if (isGifted) includeThu = true
                    }
                ) {
                    Checkbox(
                        checked = isGifted,
                        onCheckedChange = { checked ->
                            isGifted = checked
                            if (checked) includeThu = true
                        }
                    )
                    Text("مدارس تیزهوشان", fontSize = 13.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { includeThu = !includeThu }
                ) {
                    Checkbox(checked = includeThu || isGifted, onCheckedChange = { includeThu = it })
                    Text("کلاس پنج‌شنبه فعال است", fontSize = 13.sp)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onSave(
                                    name,
                                    selectedGrade,
                                    isMorning,
                                    isGifted,
                                    periods.toIntOrNull() ?: 4,
                                    includeThu || isGifted
                                )
                            }
                        }
                    ) { Text("ذخیره تغییرات") }
                }
            }
        }
    }
}

@Composable
fun AddExtraClassDialog(
    weekDays: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, List<String>, Int, Int, Boolean, Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("60") }
    var startHour by remember { mutableStateOf("17") }
    var startMinute by remember { mutableStateOf("00") }
    val selectedDays = remember { mutableStateListOf<String>() }
    var hasCommute by remember { mutableStateOf(false) }
    var commuteHours by remember { mutableStateOf("1") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("افزودن کلاس فوق‌برنامه", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام کلاس") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(weekDays) { day ->
                        val active = selectedDays.contains(day)
                        FilterChip(
                            selected = active,
                            onClick = { if (active) selectedDays.remove(day) else selectedDays.add(day) },
                            label = { Text(day, fontSize = 12.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { if (it.length <= 2) startHour = it.filter { c -> c.isDigit() } },
                        label = { Text("ساعت شروع") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMinute,
                        onValueChange = { if (it.length <= 2) startMinute = it.filter { c -> c.isDigit() } },
                        label = { Text("دقیقه (00-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = duration,
                    onValueChange = { if (it.length <= 3) duration = it.filter { c -> c.isDigit() } },
                    label = { Text("مدت کلاس (دقیقه)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { hasCommute = !hasCommute }) {
                    Checkbox(checked = hasCommute, onCheckedChange = { hasCommute = it })
                    Text("دارای زمان رفت‌وآمد است", fontSize = 13.sp)
                }
                if (hasCommute) {
                    OutlinedTextField(
                        value = commuteHours,
                        onValueChange = { commuteHours = it },
                        label = { Text("زمان رفت‌وآمد (ساعت)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("لغو") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val h = (startHour.toIntOrNull() ?: 17).coerceIn(0, 23)
                            val m = (startMinute.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val effectiveHour = if (m >= 30) (h + 1).coerceAtMost(23) else h
                            val minLabel = if (m > 0) ":${m.toString().padStart(2, '0')}" else ""
                            val fullName = if (name.isNotBlank()) "${name.trim()} ($h$minLabel)" else ""
                            if (fullName.isNotBlank() && selectedDays.isNotEmpty()) {
                                onSave(
                                    fullName,
                                    selectedDays.toList(),
                                    effectiveHour,
                                    duration.toIntOrNull() ?: 60,
                                    hasCommute,
                                    commuteHours.toFloatOrNull() ?: 1f
                                )
                            }
                        }
                    ) { Text("ذخیره") }
                }
            }
        }
    }
}

fun exportScheduleToPdf(
    context: Context,
    studentName: String,
    grade: String,
    weekDays: List<String>,
    schedule: Map<String, List<DailyScheduleItem>>
) {
    val pdfDocument = PdfDocument()
    val titlePaint = Paint().apply {
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val dayPaint = Paint().apply {
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.RIGHT
    }
    val itemPaint = Paint().apply {
        textSize = 11f
        textAlign = Paint.Align.RIGHT
    }

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
    var page = pdfDocument.startPage(pageInfo)
    var canvas: Canvas = page.canvas
    var y = 50f

    canvas.drawText("برنامه هفتگی - $studentName (پایه $grade) | طراح: احمد جعفری ", 555f, y, titlePaint)
    y += 28f

    for (day in weekDays) {
        val items = schedule[day].orEmpty()
        if (y + (items.size * 18f) + 36f > 800f) {
            pdfDocument.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber).create()
            page = pdfDocument.startPage(pageInfo)
            canvas = page.canvas
            y = 50f
        }
        canvas.drawText("■ $day:", 555f, y, dayPaint)
        y += 18f
        for ((_, _, timeRange, title) in items) {
            canvas.drawText("$timeRange | $title", 540f, y, itemPaint)
            y += 16f
        }
        y += 10f
    }

    pdfDocument.finishPage(page)
    val fileName = "StudyPlan_${System.currentTimeMillis()}.pdf"
    try {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let { target ->
            context.contentResolver.openOutputStream(target)?.use { out ->
                pdfDocument.writeTo(out)
            }
        }
        Toast.makeText(context, "PDF در پوشه Downloads ذخیره شد: $fileName", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "خطا در ذخیره PDF: ${e.message}", Toast.LENGTH_LONG).show()
    } finally {
        pdfDocument.close()
    }
}

fun scheduleRemindersForDay(
    context: Context,
    dayName: String,
    items: List<DailyScheduleItem>
) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val studyItems = items.filter { it.category == "مطالعه" || it.category == "فوق‌برنامه" || it.category == "پیشخوانی" }
    if (studyItems.isEmpty()) {
        Toast.makeText(context, "پارت مطالعه‌ای برای یادآوری یافت نشد.", Toast.LENGTH_SHORT).show()
        return
    }
    var scheduledCount = 0
    val now = Calendar.getInstance()
    studyItems.forEachIndexed { index, slot ->
        val startHour = slot.timeRange.substringBefore(":").trim().toIntOrNull() ?: return@forEachIndexed
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        if (cal.after(now)) {
            val intent = Intent(context, StudyReminderReceiver::class.java).apply {
                putExtra("TITLE", "برنامه $dayName (${slot.timeRange})")
                putExtra("MESSAGE", "${slot.title} — گوشی را کنار بگذارید؛ وقتی درستان تمام شد خبرتان می‌دهیم.")
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                2000 + index,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
                scheduledCount++
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
                scheduledCount++
            }
        }
    }
    val msg = if (scheduledCount > 0) "$scheduledCount یادآور تنظیم شد." else "ساعت پارت‌های امروز گذشته است."
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
}

