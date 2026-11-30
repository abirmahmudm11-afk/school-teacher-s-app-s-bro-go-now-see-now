package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun MoreModulesHubScreen(
    state: SchoolUiState,
    onOpenSubScreen: (SubScreen) -> Unit,
    onSwitchRoleClick: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = state.currentRole
    val perms = state.customPermissions
    val items = buildList {
        if (RoleManager.hasPermission(role, RbacPermission.MANAGE_TEACHERS, perms)) {
            add(ModuleTile(stringResource(R.string.teachers_title), "প্রোফাইল, অ্যাকাউন্ট ও দায়িত্ব", Icons.Rounded.SupervisorAccount, EmeraldPrimary, SubScreen.TEACHER_MANAGEMENT))
        }
        add(ModuleTile(stringResource(R.string.routine_title), "শ্রেণি, শাখা ও পিরিয়ড রুটিন", Icons.Rounded.CalendarViewWeek, SlateIndigo, SubScreen.CLASS_ROUTINE))
        if (RoleManager.hasPermission(role, RbacPermission.ENTER_MARKS, perms)) {
            add(ModuleTile(stringResource(R.string.marks_title), "বিষয়ভিত্তিক নম্বর ও ড্রাফট", Icons.Rounded.EditNote, EmeraldVibrant, SubScreen.MARKS_ENTRY))
        }
        if (RoleManager.hasPermission(role, RbacPermission.PUBLISH_RESULTS, perms)) {
            add(ModuleTile(stringResource(R.string.results_title), "মেধাক্রম, GPA ও প্রকাশনা", Icons.Rounded.EmojiEvents, AcademicAmber, SubScreen.RESULT_PUBLICATION))
        }
        if (RoleManager.hasPermission(role, RbacPermission.BUILD_QUESTION_PAPERS, perms)) {
            add(ModuleTile(stringResource(R.string.questions_title), "শিক্ষক ও শিক্ষার্থী কপি PDF", Icons.Rounded.Quiz, SlateIndigo, SubScreen.QUESTION_PAPER))
        }
        if (RoleManager.hasPermission(role, RbacPermission.ISSUE_CERTIFICATES, perms)) {
            add(ModuleTile(stringResource(R.string.certificates_title), "৫ ধরনের সনদ ও প্রিন্ট", Icons.Rounded.WorkspacePremium, StatusLateAmber, SubScreen.CERTIFICATE_GENERATOR))
        }
        add(ModuleTile(stringResource(R.string.notices_title), "বিজ্ঞপ্তি ও অভিভাবক বার্তা", Icons.Rounded.Campaign, EmeraldPrimary, SubScreen.NOTICE_SMS))
        if (RoleManager.hasPermission(role, RbacPermission.VIEW_REPORTS_EXPORT, perms)) {
            add(ModuleTile(stringResource(R.string.reports_title), "PDF, প্রিন্ট ও CSV রিপোর্ট", Icons.Rounded.Assessment, EmeraldVibrant, SubScreen.REPORTS_HUB))
        }
        if (RoleManager.hasPermission(role, RbacPermission.MANAGE_SETTINGS_RBAC, perms)) {
            add(ModuleTile(stringResource(R.string.settings_title), "রোল, অনুমতি ও গ্রেডিং", Icons.Rounded.Settings, AcademicAmber, SubScreen.SETTINGS_PERMISSIONS))
        }
        add(ModuleTile(stringResource(R.string.sync_queue_title), "Room লোকাল ড্রাফট ও সিঙ্ক", Icons.Rounded.CloudSync, StatusPresentGreen, SubScreen.SYNC_QUEUE))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("সকল মডিউল ও প্রশাসন", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "RBAC রোল: ${role.titleBn} (${RoleManager.roleConstantFor(role)}) • ${role.staffNameBn}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { mod ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenSubScreen(mod.screen) }
                            .testTag("more_tile_${mod.screen.name.lowercase()}"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.verticalGradient(listOf(mod.accent.copy(alpha = 0.08f), Color.Transparent)))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(12.dp), color = mod.accent.copy(alpha = 0.16f), modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(mod.icon, contentDescription = mod.title, tint = mod.accent) }
                            }
                            Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(mod.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(onClick = onSwitchRoleClick, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.Rounded.SwitchAccount, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("রোল পরিবর্তন")
            }
            OutlinedButton(onClick = onLogout, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_logout))
            }
        }
        Spacer(Modifier.height(92.dp))
    }
}

private data class ModuleTile(val title: String, val subtitle: String, val icon: ImageVector, val accent: Color, val screen: SubScreen)

@Composable
fun TeacherManagementScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onAddTeacher: (String, String, String, String, Int) -> Unit,
    onToggleTeacherActive: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                Text(stringResource(R.string.teachers_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("নতুন শিক্ষক")
            }
        }

        state.teachers.forEach { t ->
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AvatarImage(
                            photoPath = t.photoPath,
                            fallbackResId = R.drawable.img_teacher_avatar,
                            contentDescription = t.nameBn,
                            size = 54.dp,
                            shape = RoundedCornerShape(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("বিষয়: ${t.subjectBn} • ${t.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("দায়িত্বপ্রাপ্ত: ${t.assignedClasses.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(checked = t.accountActive, onCheckedChange = { onToggleTeacherActive(t.id) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("উপস্থিতি: ${t.attendancePercent.toBn()}%", style = MaterialTheme.typography.labelMedium)
                        Text("বেতন: ৳${t.salaryAmount.toBn()} (${t.salaryStatus})", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { SchoolIntentActions.dialNumber(context, t.mobile) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("কল করুন")
                        }
                        FilledTonalButton(
                            onClick = { onShowMessage("${t.nameBn}-এর অ্যাকাউন্ট ${if (t.accountActive) "সক্রিয়" else "নিষ্ক্রিয়"} আছে") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (t.accountActive) "অ্যাক্টিভ লগইন" else "নিষ্ক্রিয়")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("ইংরেজি") }
        var mobile by remember { mutableStateOf("০১৭") }
        var assigned by remember { mutableStateOf("তৃতীয় শ্রেণি (ক)") }
        var salary by remember { mutableStateOf("21000") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("নতুন শিক্ষক ও লগইন তৈরি") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("শিক্ষকের নাম") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("পাঠদানের বিষয়") }, singleLine = true)
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true)
                    OutlinedTextField(value = assigned, onValueChange = { assigned = it }, label = { Text("নির্ধারিত শ্রেণি ও শাখা") }, singleLine = true)
                    OutlinedTextField(value = salary, onValueChange = { salary = it.filter(Char::isDigit) }, label = { Text("মাসিক বেতন (৳)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = { onAddTeacher(name, subject, mobile, assigned, salary.toIntOrNull() ?: 20000); showAddDialog = false }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.auth_cancel)) } }
        )
    }
}

@Composable
fun ClassRoutineScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onToggleClassEnabled: (String) -> Unit,
    onAddRoutineSlot: (String, Int, String, String, String, String, String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedDay by remember { mutableStateOf("রবিবার") }
    var showAddSlotDialog by remember { mutableStateOf(false) }
    val days = listOf("শনিবার", "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার")
    val daySlots = state.routineSlots.filter { it.dayBn == selectedDay }.ifEmpty { state.routineSlots.take(3) }

    val routineDoc = remember(selectedDay, daySlots) {
        DocumentPreviewData(
            title = "সাপ্তাহিক ক্লাস রুটিন — $selectedDay",
            subtitle = "তারিখ: ${SchoolDateUtil.todayBnSlash()}",
            filePrefix = "Routine_$selectedDay",
            badge = "ROUTINE",
            lines = daySlots.map { slot ->
                "পিরিয়ড ${slot.period.toBn()} (${slot.timeRange})" to "${slot.subject} • ${slot.className} (${slot.section}) • ${slot.teacherName}"
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                Text(stringResource(R.string.routine_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (!state.currentRole.isTeacherOnly) {
                FilledTonalButton(onClick = { showAddSlotDialog = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পিরিয়ড যোগ")
                }
            }
        }

        SectionHeader(title = "সাপ্তাহিক ক্লাস রুটিন (পিরিয়ড ১–৭)")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { d -> FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d) }) }
        }

        daySlots.forEach { slot ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (slot.hasConflict) StatusAbsentBg else MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, if (slot.hasConflict) StatusAbsentRed else MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("পিরিয়ড ${slot.period.toBn()} • ${slot.subject} (${slot.className} - ${slot.section})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("শিক্ষক: ${slot.teacherName} • সময়: ${slot.timeRange}", style = MaterialTheme.typography.bodySmall)
                        if (slot.hasConflict) Text("সতর্কতা: একই সময়ে শিক্ষকের অন্য ক্লাসের সময় সংঘর্ষ রয়েছে!", style = MaterialTheme.typography.labelSmall, color = StatusAbsentRed)
                    }
                }
            }
        }

        DocumentActionButtons(
            onPreview = { onPreviewDoc(routineDoc) },
            onPdfDownload = { onExportPdf(routineDoc) },
            onPrint = { onPrintDoc(routineDoc) }
        )

        if (!state.currentRole.isTeacherOnly) {
            SectionHeader(title = "শ্রেণি ও ঐচ্ছিক শ্রেণি কনফিগারেশন (প্লে - দশম)")
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.enabledClasses.forEach { (clsName, enabled) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(clsName, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = enabled, onCheckedChange = { onToggleClassEnabled(clsName) })
                        }
                    }
                }
            }
        }
    }

    if (showAddSlotDialog) {
        var period by remember { mutableStateOf("5") }
        var timeRange by remember { mutableStateOf("১১:১৫ - ১২:০০") }
        var className by remember { mutableStateOf("পঞ্চম শ্রেণি") }
        var section by remember { mutableStateOf("ক") }
        var subject by remember { mutableStateOf("ইংরেজি") }
        var teacher by remember { mutableStateOf(state.teachers.firstOrNull()?.nameBn ?: "ফারজানা ইয়াসমিন") }

        AlertDialog(
            onDismissRequest = { showAddSlotDialog = false },
            title = { Text("নতুন ক্লাস পিরিয়ড ($selectedDay)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = period, onValueChange = { period = it.filter(Char::isDigit) }, label = { Text("পিরিয়ড নং") }, singleLine = true)
                    OutlinedTextField(value = timeRange, onValueChange = { timeRange = it }, label = { Text("সময়সীমা") }, singleLine = true)
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("শ্রেণি") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("বিষয়") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("শিক্ষকের নাম") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddRoutineSlot(selectedDay, period.toIntOrNull() ?: 5, timeRange, className, section, subject, teacher)
                    showAddSlotDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showAddSlotDialog = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun MarksEntryScreen(
    state: SchoolUiState,
    onBack: (() -> Unit)?,
    onUpdateMark: (String, Int, String, String) -> Unit,
    onSaveDraft: () -> Unit,
    onSubmitMarks: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)
    var selectedExam by remember { mutableStateOf("বার্ষিক পরীক্ষা ২০২৬") }
    var selectedSubject by remember { mutableStateOf("গণিত") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Column {
                Text(stringResource(R.string.marks_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("পূর্ণমান ১০০ • নির্ধারিত নম্বরের বেশি এন্ট্রি স্বয়ংক্রিয়ভাবে নিয়ন্ত্রিত", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("মাসিক মূল্যায়ন", "অর্ধবার্ষিক ২০২৬", "বার্ষিক পরীক্ষা ২০২৬").forEach { ex ->
                FilterChip(selected = selectedExam == ex, onClick = { selectedExam = ex }, label = { Text(ex) })
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান", "ধর্ম", "সমাজ").forEach { sub ->
                FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
            }
        }

        state.marksRows.forEach { row ->
            var textVal by remember(row.studentId, row.obtainedMarks) { mutableStateOf(row.obtainedMarks.toString()) }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${row.roll.toBn()}. ${row.nameBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("গ্রেড: ${row.grade} (GPA ${row.gpa}) • ${if (row.isDraft) "ড্রাফট" else "জমাকৃত"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = { input ->
                            val clean = input.filter(Char::isDigit).take(3)
                            textVal = clean
                            onUpdateMark(row.studentId, (clean.toIntOrNull() ?: 0).coerceAtMost(row.fullMarks), selectedExam, selectedSubject)
                        },
                        label = { Text("নম্বর") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(96.dp)
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onSaveDraft, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("ড্রাফট সংরক্ষণ") }
            Button(onClick = onSubmitMarks, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp).testTag("submit_marks_button")) { Text("চূড়ান্ত জমা দিন") }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultPublicationScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onTogglePublish: () -> Unit,
    onSendResultSms: (String, String, Int) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedPortalTab by remember { mutableIntStateOf(0) }
    var selectedExam by remember { mutableStateOf("বার্ষিক পরীক্ষা ২০২৬") }
    var selectedClass by remember { mutableStateOf("পঞ্চম শ্রেণি") }
    var selectedMarkRow by remember { mutableStateOf<MarkEntryRow?>(null) }

    val resultShareUrl = "https://schoolmanage.edu.bd/result?eiin=${state.schoolProfile.eiin}&year=2026&exam=${selectedExam.hashCode().and(0xFFFF)}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Text(stringResource(R.string.results_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        SegmentedPillBar(
            options = listOf("অ্যাডমিন প্রকাশনা", "পাবলিক রেজাল্ট ওয়েবসাইট"),
            selectedIndex = selectedPortalTab,
            onSelect = { selectedPortalTab = it }
        )

        if (selectedPortalTab == 0) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("বার্ষিক পরীক্ষা ২০২৬", "অর্ধবার্ষিক ২০২৬", "মাসিক মূল্যায়ন").forEach { ex ->
                    FilterChip(selected = selectedExam == ex, onClick = { selectedExam = ex }, label = { Text(ex) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("পঞ্চম শ্রেণি", "চতুর্থ শ্রেণি", "তৃতীয় শ্রেণি", "দ্বিতীয় শ্রেণি").forEach { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (state.isResultPublished) StatusPresentBg else AcademicAmberContainer,
                border = BorderStroke(0.8.dp, if (state.isResultPublished) StatusPresentGreen else AcademicAmber)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (state.isResultPublished) "ফলাফল প্রকাশিত — পাবলিক পোর্টালে লাইভ আছে" else "ফলাফল যাচাই সম্পন্ন • প্রকাশের জন্য প্রস্তুত",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("শিক্ষাবর্ষ ${state.schoolProfile.academicYear} • $selectedClass • $selectedExam", style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = onTogglePublish,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_result_button")
                    ) {
                        Icon(Icons.Rounded.Publish, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (state.isResultPublished) "ফলাফল প্রকাশ স্থগিত করুন" else stringResource(R.string.results_publish_cta))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(resultShareUrl))
                                onShowMessage("রেজাল্ট লিংক কপি হয়েছে: $resultShareUrl")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("লিংক কপি")
                        }
                        FilledTonalButton(
                            onClick = {
                                val count = state.students.size
                                onSendResultSms("ফলাফল প্রকাশ", "$selectedClass অভিভাবক", count)
                                state.students.firstOrNull()?.let { s ->
                                    SchoolIntentActions.sendSmsApp(
                                        context,
                                        s.guardianMobile,
                                        "${state.schoolProfile.nameBn}: $selectedExam-এর ফলাফল প্রকাশিত হয়েছে। দেখুন: $resultShareUrl"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("লিংক SMS")
                        }
                    }
                }
            }

            SectionHeader(title = "মেধাতালিকা ও মার্কশিট প্রিভিউ")
            state.marksRows.sortedByDescending { it.obtainedMarks }.forEachIndexed { idx, row ->
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("মেধাক্রম ${(idx + 1).toBn()} • ${row.nameBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${row.subjectName}: ${row.obtainedMarks.toBn()}/${row.fullMarks.toBn()} • GPA ${row.gpa} (${row.grade})", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                        }
                        FilledTonalButton(onClick = { selectedMarkRow = row }, shape = RoundedCornerShape(12.dp)) { Text("মার্কশিট") }
                    }
                }
            }
        } else {
            PublicResultPortalContent(
                state = state,
                allowUnpublishedPreview = true,
                onPreviewDoc = onPreviewDoc,
                onExportPdf = onExportPdf,
                onPrintDoc = onPrintDoc
            )
        }
        Spacer(Modifier.height(48.dp))
    }

    if (selectedMarkRow != null) {
        val row = selectedMarkRow!!
        val student = state.students.find { it.id == row.studentId } ?: state.students.first()
        val marksheetDoc = buildMarksheetDoc(student, row)
        ModalBottomSheet(onDismissRequest = { selectedMarkRow = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("একাডেমিক মার্কশিট প্রিভিউ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                MarksheetCardView(school = state.schoolProfile, student = student, row = row, meritRank = 1)
                DocumentActionButtons(
                    onPreview = { selectedMarkRow = null; onPreviewDoc(marksheetDoc) },
                    onPdfDownload = { onExportPdf(marksheetDoc) },
                    onPrint = { onPrintDoc(marksheetDoc) }
                )
            }
        }
    }
}

@Composable
fun PublicResultPortalContent(
    state: SchoolUiState,
    allowUnpublishedPreview: Boolean,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    var selectedExam by remember { mutableStateOf("বার্ষিক পরীক্ষা ২০২৬") }
    var regNoInput by remember { mutableStateOf(state.students.firstOrNull()?.registrationNo ?: "REG-260101") }
    var studentIdInput by remember { mutableStateOf(state.students.firstOrNull()?.id ?: "SHK-2026-001") }
    var searchError by remember { mutableStateOf<String?>(null) }
    var matchedResult by remember { mutableStateOf<Triple<StudentRecord, MarkEntryRow, Int>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painter = painterResource(id = R.drawable.img_school_crest), contentDescription = null, modifier = Modifier.size(40.dp).clip(CircleShape))
                    Column {
                        Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("পাবলিক ফলাফল অনুসন্ধান পোর্টাল", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider()
                Text("পরীক্ষা বাছুন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("বার্ষিক পরীক্ষা ২০২৬", "অর্ধবার্ষিক ২০২৬", "মাসিক মূল্যায়ন").forEach { ex ->
                        FilterChip(selected = selectedExam == ex, onClick = { selectedExam = ex }, label = { Text(ex) })
                    }
                }
                OutlinedTextField(
                    value = regNoInput,
                    onValueChange = { regNoInput = it; searchError = null },
                    label = { Text("রেজিস্ট্রেশন নম্বর (REG-260101)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = studentIdInput,
                    onValueChange = { studentIdInput = it; searchError = null },
                    label = { Text("শিক্ষার্থী আইডি (SHK-2026-001)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (searchError != null) {
                    Surface(color = StatusAbsentBg, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            searchError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAbsentRed,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        if (!state.isResultPublished && !allowUnpublishedPreview) {
                            searchError = "এই পরীক্ষার ফলাফল এখনো আনুষ্ঠানিকভাবে প্রকাশিত হয়নি।"
                            matchedResult = null
                            return@Button
                        }
                        val student = state.students.find {
                            it.registrationNo.equals(regNoInput.trim(), ignoreCase = true) &&
                                it.id.equals(studentIdInput.trim(), ignoreCase = true)
                        }
                        if (student == null) {
                            searchError = "সঠিক রেজিস্ট্রেশন নম্বর ও আইডি দিন"
                            matchedResult = null
                        } else {
                            val sorted = state.marksRows.sortedByDescending { it.obtainedMarks }
                            val idx = sorted.indexOfFirst { it.studentId == student.id }
                            val row = if (idx >= 0) sorted[idx] else MarkEntryRow(student.id, student.nameBn, student.roll, selectedExam, "গণিত", 100, 82)
                            matchedResult = Triple(student, row.copy(examName = selectedExam), if (idx >= 0) idx + 1 else 1)
                            searchError = null
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ফলাফল দেখুন")
                }
            }
        }

        if (matchedResult != null) {
            val (student, row, merit) = matchedResult!!
            val doc = buildMarksheetDoc(student, row)
            MarksheetCardView(school = state.schoolProfile, student = student, row = row, meritRank = merit)
            DocumentActionButtons(
                onPreview = { onPreviewDoc(doc) },
                onPdfDownload = { onExportPdf(doc) },
                onPrint = { onPrintDoc(doc) }
            )
        }
    }
}

@Composable
private fun MarksheetCardView(
    school: SchoolProfile,
    student: StudentRecord,
    row: MarkEntryRow,
    meritRank: Int
) {
    val passed = row.obtainedMarks >= 33
    val totalObtained = 90 + 86 + row.obtainedMarks + 88 + 91
    Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.5.dp, EmeraldPrimary), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarImage(photoPath = student.photoPath, fallbackResId = R.drawable.img_student_avatar, contentDescription = student.nameBn, size = 44.dp, shape = RoundedCornerShape(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(school.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                    Text("অফিশিয়াল নম্বরপত্র • ${row.examName}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
                Surface(color = if (passed) StatusPresentBg else StatusAbsentBg, shape = RoundedCornerShape(50)) {
                    Text(
                        if (passed) "উত্তীর্ণ" else "অকৃতকার্য",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (passed) StatusPresentGreen else StatusAbsentRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider()
            Text("নাম: ${student.nameBn} • আইডি: ${student.id}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF111827), fontWeight = FontWeight.SemiBold)
            Text("শ্রেণি: ${student.className} (${student.section}) • রোল: ${student.roll.toBn()} • মেধাক্রম: ${meritRank.toBn()}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
            HorizontalDivider()
            listOf("বাংলা" to "৯০ (A+)", "ইংরেজি" to "৮৬ (A+)", row.subjectName to "${row.obtainedMarks.toBn()} (${row.grade})", "বিজ্ঞান" to "৮৮ (A+)", "ধর্ম ও সমাজ" to "৯১ (A+)").forEach { (sub, sc) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sub, style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                    Text(sc, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                }
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("মোট নম্বর: ${totalObtained.toBn()} / ৫০০", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                Text("GPA: ${row.gpa} (${row.grade})", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("বিদ্যালয়ের সিল", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B7280))
                Text("${school.principalName} (প্রধান শিক্ষক)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF111827), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun buildMarksheetDoc(student: StudentRecord, row: MarkEntryRow): DocumentPreviewData {
    val totalObtained = 90 + 86 + row.obtainedMarks + 88 + 91
    return DocumentPreviewData(
        title = "একাডেমিক মার্কশিট (${row.examName})",
        subtitle = "শিক্ষার্থী: ${student.nameBn} • আইডি: ${student.id}",
        filePrefix = "Marksheet_${student.id}",
        badge = row.grade,
        lines = listOf(
            "শিক্ষার্থীর নাম" to student.nameBn,
            "শ্রেণি ও রোল" to "${student.className} (${student.section}) • রোল ${student.roll.toBn()}",
            "বাংলা" to "৯০ (A+)",
            "ইংরেজি" to "৮৬ (A+)",
            row.subjectName to "${row.obtainedMarks.toBn()} (${row.grade})",
            "বিজ্ঞান" to "৮৮ (A+)",
            "ধর্ম ও সমাজ" to "৯১ (A+)",
            "মোট নম্বর" to "${totalObtained.toBn()} / ৫০০",
            "গ্রেড পয়েন্ট (GPA)" to "${row.gpa} (${row.grade})"
        )
    )
}
