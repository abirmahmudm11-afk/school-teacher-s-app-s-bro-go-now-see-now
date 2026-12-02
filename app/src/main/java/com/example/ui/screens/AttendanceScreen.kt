package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AttendanceStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    state: SchoolUiState,
    onSelectDate: (dateKey: String, dateLabelBn: String) -> Unit,
    onSetStudentAttendance: (String, AttendanceStatus) -> Unit,
    onMarkAll: (List<String>, AttendanceStatus) -> Unit,
    onSaveAttendance: () -> Unit,
    onSendAbsentSms: (Int) -> Unit,
    onUpdateTeacherAttendance: (String, AttendanceStatus) -> Unit,
    onMarkTeacherCheckOut: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedSection by remember { mutableStateOf("সকল শাখা") }
    var selectedShift by remember { mutableStateOf("সকল শিফট") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showSmsConfirmDialog by remember { mutableStateOf(false) }

    val tabs = if (state.currentRole.isTeacherOnly) {
        listOf("শিক্ষার্থী হাজিরা", "মাসিক রিপোর্ট")
    } else {
        listOf("শিক্ষার্থী হাজিরা", "শিক্ষক হাজিরা", "রিপোর্ট ও ক্যালেন্ডার")
    }

    val filteredStudents = remember(state.students, searchQuery, selectedClass, selectedSection, selectedShift) {
        val q = searchQuery.trim()
        state.students
            .filter { it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত" }
            .filter { student ->
                val matchesQuery = q.isEmpty() ||
                    student.nameBn.contains(q, ignoreCase = true) ||
                    student.id.contains(q, ignoreCase = true) ||
                    student.roll.toString() == q ||
                    student.roll.toBn() == q
                val matchesClass = selectedClass == "সকল শ্রেণি" || student.className == selectedClass
                val matchesSection = selectedSection == "সকল শাখা" || student.section == selectedSection
                val matchesShift = selectedShift == "সকল শিফট" || student.shift == selectedShift
                matchesQuery && matchesClass && matchesSection && matchesShift
            }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.attendance_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        SegmentedPillBar(
            options = tabs,
            selectedIndex = selectedTab.coerceAtMost(tabs.lastIndex),
            onSelect = { selectedTab = it }
        )

        AnimatedContent(targetState = selectedTab, label = "attendance_tab") { tab ->
            when {
                tab == 0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "তারিখ: ${state.selectedAttendanceDateLabel}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "কী: ${state.selectedAttendanceDateKey}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("attendance_date_picker_button")
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("তারিখ")
                                }
                            }
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("নাম, রোল বা আইডি দিয়ে খুঁজুন...") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_student_search")
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("সকল শিফট", "প্রভাতি", "দিবা", "দিবারাত্রি").forEach { sh ->
                                    FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) })
                                }
                                listOf("সকল শাখা", "ক", "খ", "গ").forEach { sec ->
                                    FilterChip(
                                        selected = selectedSection == sec,
                                        onClick = { selectedSection = sec },
                                        label = { Text(if (sec == "সকল শাখা") sec else "$sec শাখা") }
                                    )
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                (listOf("সকল শ্রেণি") + state.enabledClasses.filterValues { it }.keys).distinct().forEach { cls ->
                                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { onMarkAll(filteredStudents.map { it.id }, AttendanceStatus.PRESENT) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("mark_all_present_button")
                                ) {
                                    Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.attendance_mark_all_present))
                                }
                                OutlinedButton(
                                    onClick = { onMarkAll(filteredStudents.map { it.id }, AttendanceStatus.ABSENT) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.attendance_mark_all_absent))
                                }
                            }
                        }
                    }

                    if (filteredStudents.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Groups,
                            title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                            subtitle = "শিক্ষার্থী ভর্তি করুন অথবা উপরের ফিল্টার পরিবর্তন করুন।"
                        )
                    } else {
                        filteredStudents.forEach { student ->
                            val currentStatus = state.studentAttendanceMap[student.id] ?: AttendanceStatus.PRESENT
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                            AvatarImage(
                                                photoPath = student.photoPath,
                                                fallbackResId = R.drawable.img_student_avatar,
                                                contentDescription = student.nameBn,
                                                size = 40.dp,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            Column {
                                                Text("${student.roll.toBn()}. ${student.nameBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("${student.className} (${student.section}) • ${student.id}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        AttendanceStatusPill(status = currentStatus)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AttendanceStatus.entries.forEach { st ->
                                            val selected = currentStatus == st
                                            val (bg, fg) = when (st) {
                                                AttendanceStatus.PRESENT -> StatusPresentBg to StatusPresentGreen
                                                AttendanceStatus.LATE -> StatusLateBg to StatusLateAmber
                                                AttendanceStatus.ABSENT -> StatusAbsentBg to StatusAbsentRed
                                            }
                                            Surface(
                                                onClick = { onSetStudentAttendance(student.id, st) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) bg else MaterialTheme.colorScheme.surfaceContainer,
                                                border = if (selected) BorderStroke(1.2.dp, fg) else null,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                                    Text(st.labelBn, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val absentCount = filteredStudents.count { (state.studentAttendanceMap[it.id] ?: AttendanceStatus.PRESENT) == AttendanceStatus.ABSENT }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onSaveAttendance,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(50.dp).testTag("save_attendance_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.attendance_save))
                            }
                            if (!state.currentRole.isTeacherOnly && absentCount > 0) {
                                FilledTonalButton(onClick = { showSmsConfirmDialog = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.height(50.dp)) {
                                    Icon(Icons.Outlined.Sms, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("SMS (${absentCount.toBn()})")
                                }
                            }
                        }
                    }
                }

                tab == 1 && !state.currentRole.isTeacherOnly -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val tPresent = state.teachers.count { it.todayStatus == AttendanceStatus.PRESENT }
                    val tLate = state.teachers.count { it.todayStatus == AttendanceStatus.LATE }
                    val tAbsent = state.teachers.count { it.todayStatus == AttendanceStatus.ABSENT }
                    SectionHeader(title = "আজকের শিক্ষক হাজিরা (${SchoolDateUtil.todayBnSlash()})")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrecisionStatCell("উপস্থিত", "${tPresent.toBn()} জন", "শিক্ষক", Icons.Rounded.CheckCircle, StatusPresentGreen, Modifier.weight(1f))
                        PrecisionStatCell("দেরিতে", "${tLate.toBn()} জন", "শিক্ষক", Icons.Rounded.Schedule, StatusLateAmber, Modifier.weight(1f))
                        PrecisionStatCell("অনুপস্থিত", "${tAbsent.toBn()} জন", "শিক্ষক", Icons.Rounded.Cancel, StatusAbsentRed, Modifier.weight(1f))
                    }
                    if (state.teachers.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.SupervisorAccount,
                            title = "কোনো শিক্ষক যুক্ত করা হয়নি",
                            subtitle = "মডিউল থেকে শিক্ষক যুক্ত করলে এখানে দৈনিক হাজিরা নেওয়া যাবে।"
                        )
                    } else {
                        state.teachers.forEach { teacher ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                            AvatarImage(
                                                photoPath = teacher.photoPath,
                                                fallbackResId = R.drawable.img_teacher_avatar,
                                                contentDescription = teacher.nameBn,
                                                size = 44.dp,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            Column {
                                                Text(teacher.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text("${teacher.subjectBn} • উপস্থিতি ${teacher.attendancePercent.toBn()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("প্রবেশ: ${teacher.timeInToday} • প্রস্থান: ${teacher.timeOutToday}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        AttendanceStatusPill(status = teacher.todayStatus)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AttendanceStatus.entries.forEach { st ->
                                            FilterChip(
                                                selected = teacher.todayStatus == st,
                                                onClick = { onUpdateTeacherAttendance(teacher.id, st) },
                                                label = { Text(st.labelBn, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        TextButton(onClick = { onMarkTeacherCheckOut(teacher.id) }) {
                                            Text("প্রস্থান")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val selectedDateRecords = remember(state.allAttendanceRecords, state.selectedAttendanceDateKey) {
                        state.allAttendanceRecords.filter { it.dateKey == state.selectedAttendanceDateKey }
                    }
                    val presentCount = selectedDateRecords.count { it.status == AttendanceStatus.PRESENT.name }
                    val lateCount = selectedDateRecords.count { it.status == AttendanceStatus.LATE.name }
                    val absentCount = selectedDateRecords.count { it.status == AttendanceStatus.ABSENT.name }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrecisionStatCell("উপস্থিত", "${presentCount.toBn()} জন", state.selectedAttendanceDateLabel, Icons.Rounded.CheckCircle, StatusPresentGreen, Modifier.weight(1f))
                        PrecisionStatCell("দেরিতে", "${lateCount.toBn()} জন", state.selectedAttendanceDateLabel, Icons.Rounded.Schedule, StatusLateAmber, Modifier.weight(1f))
                        PrecisionStatCell("অনুপস্থিত", "${absentCount.toBn()} জন", state.selectedAttendanceDateLabel, Icons.Rounded.Cancel, StatusAbsentRed, Modifier.weight(1f))
                    }

                    val studentNameById = remember(state.students) { state.students.associate { it.id to "${it.roll.toBn()}. ${it.nameBn} (${it.className})" } }
                    val cameList = selectedDateRecords.filter { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name }
                        .map { studentNameById[it.studentId] ?: it.studentId }
                    val absentList = selectedDateRecords.filter { it.status == AttendanceStatus.ABSENT.name }
                        .map { studentNameById[it.studentId] ?: it.studentId }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("আজকের উপস্থিত ও অনুপস্থিত তালিকা (${state.selectedAttendanceDateLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            if (selectedDateRecords.isEmpty()) {
                                Text("এই তারিখের সংরক্ষিত হাজিরা রেকর্ড এখনো নেই", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text(
                                    "আজকে এসেছে (${cameList.size.toBn()} জন): ${cameList.joinToString(", ").ifBlank { "কেউ নয়" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusPresentGreen
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Text(
                                    "আজকে আসেনি (${absentList.size.toBn()} জন): ${absentList.joinToString(", ").ifBlank { "কেউ নয়" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusAbsentRed
                                )
                            }
                        }
                    }

                    SectionHeader(title = "মাসিক ক্যালেন্ডার ভিউ (${SchoolDateUtil.todayBnFull()})")
                    val calNow = remember { java.util.Calendar.getInstance() }
                    val currentDay = calNow.get(java.util.Calendar.DAY_OF_MONTH)
                    val daysInMonth = calNow.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
                    val monthPrefix = remember {
                        java.text.SimpleDateFormat("yyyy-MM-", java.util.Locale.US).format(calNow.time)
                    }
                    val firstDayOffset = remember {
                        val c = (calNow.clone() as java.util.Calendar).apply { set(java.util.Calendar.DAY_OF_MONTH, 1) }
                        (c.get(java.util.Calendar.DAY_OF_WEEK) - java.util.Calendar.SATURDAY + 7) % 7
                    }
                    val recordsByDay = remember(state.allAttendanceRecords, monthPrefix) {
                        state.allAttendanceRecords
                            .filter { it.dateKey.startsWith(monthPrefix) }
                            .groupBy { it.dateKey }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                listOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র").forEach { d ->
                                    Text(d, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            val calendarCells: List<Int?> = List(firstDayOffset) { null } + (1..daysInMonth).toList()
                            calendarCells.chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    for (slotIdx in 0 until 7) {
                                        val day = week.getOrNull(slotIdx)
                                        if (day == null) {
                                            Spacer(modifier = Modifier.size(34.dp))
                                        } else {
                                            val dayCal = (calNow.clone() as java.util.Calendar).apply { set(java.util.Calendar.DAY_OF_MONTH, day) }
                                            val isFriday = dayCal.get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
                                            val isToday = day == currentDay
                                            val dayKey = "$monthPrefix${day.toString().padStart(2, '0')}"
                                            val dayRecords = recordsByDay[dayKey].orEmpty()
                                            val hasRecords = dayRecords.isNotEmpty()
                                            val hasAbsence = dayRecords.any { it.status == AttendanceStatus.ABSENT.name }
                                            val bg = when {
                                                isToday -> MaterialTheme.colorScheme.primary
                                                hasRecords && hasAbsence -> StatusLateBg
                                                hasRecords -> StatusPresentBg
                                                isFriday -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                else -> MaterialTheme.colorScheme.surfaceContainer
                                            }
                                            val fg = when {
                                                isToday -> Color.White
                                                hasRecords && hasAbsence -> StatusLateAmber
                                                hasRecords -> StatusPresentGreen
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                            Surface(color = bg, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(34.dp)) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(day.toBn(), style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!state.currentRole.isTeacherOnly) {
                        val teacherLate = state.teachers.count { it.todayStatus == AttendanceStatus.LATE }
                        SectionHeader(title = "শিক্ষক উপস্থিতি হার (%) • দেরি: ${teacherLate.toBn()} জন")
                        if (state.teachers.isEmpty()) {
                            Text("কোনো শিক্ষক যুক্ত করা হয়নি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            state.teachers.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${t.nameBn} (${t.subjectBn})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text("${t.attendancePercent.toBn()}%", style = MaterialTheme.typography.labelLarge, color = SlateIndigo)
                                        }
                                        LinearProgressIndicator(progress = { t.attendancePercent / 100f }, modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }

                    SectionHeader(title = "শিক্ষার্থীভিত্তিক উপস্থিতি হার")
                    if (state.students.isEmpty()) {
                        Text("কোনো শিক্ষার্থী পাওয়া যায়নি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        state.students.forEach { s ->
                            val records = state.allAttendanceRecords.filter { it.studentId == s.id }
                            val realPercent = if (records.isEmpty()) null else (records.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name } * 100) / records.size
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${s.nameBn} (${s.className})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (realPercent != null) "${realPercent.toBn()}%" else "রেকর্ড নেই",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (realPercent != null) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(progress = { (realPercent ?: 0) / 100f }, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }

    if (showSmsConfirmDialog) {
        val absentStudents = filteredStudents.filter { (state.studentAttendanceMap[it.id] ?: AttendanceStatus.PRESENT) == AttendanceStatus.ABSENT }
        AlertDialog(
            onDismissRequest = { showSmsConfirmDialog = false },
            icon = { Icon(Icons.Outlined.Sms, contentDescription = null) },
            title = { Text("অনুপস্থিতি সতর্কতা SMS") },
            text = {
                Text("আজকের অনুপস্থিত ${absentStudents.size.toBn()} জন শিক্ষার্থীর অভিভাবকের জন্য SMS লগ সংরক্ষণ ও মেসেজ অ্যাপ খোলা হবে।")
            },
            confirmButton = {
                Button(onClick = {
                    showSmsConfirmDialog = false
                    onSendAbsentSms(absentStudents.size)
                    absentStudents.firstOrNull()?.let { firstAbsent ->
                        SchoolIntentActions.sendSmsApp(
                            context,
                            firstAbsent.guardianMobile,
                            "${state.schoolProfile.nameBn}: আপনার সন্তান ${firstAbsent.nameBn} আজ বিদ্যালয়ে অনুপস্থিত রয়েছে।"
                        )
                    }
                }) { Text("SMS পাঠান") }
            },
            dismissButton = {
                TextButton(onClick = { showSmsConfirmDialog = false }) { Text("বাতিল") }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val sdfKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                            timeZone = java.util.TimeZone.getTimeZone("UTC")
                        }
                        val sdfLabel = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.US).apply {
                            timeZone = java.util.TimeZone.getTimeZone("UTC")
                        }
                        val d = java.util.Date(millis)
                        val key = sdfKey.format(d)
                        val labelBn = SchoolDateUtil.toBnDigits(sdfLabel.format(d))
                        onSelectDate(key, labelBn)
                    }
                    showDatePicker = false
                }) { Text("নির্বাচন করুন") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
