package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sms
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

@Composable
fun AttendanceScreen(
    state: SchoolUiState,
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
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedShift by remember { mutableStateOf("প্রভাতি") }
    var showSmsConfirmDialog by remember { mutableStateOf(false) }

    val tabs = if (state.currentRole.isTeacherOnly) {
        listOf("শিক্ষার্থী হাজিরা", "মাসিক রিপোর্ট")
    } else {
        listOf("শিক্ষার্থী হাজিরা", "শিক্ষক হাজিরা", "রিপোর্ট ও ক্যালেন্ডার")
    }

    val filteredStudents = remember(state.students, selectedClass) {
        state.students.filter { selectedClass == "সকল শ্রেণি" || it.className == selectedClass }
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
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("তারিখ: ${SchoolDateUtil.todayBnFull()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("প্রভাতি", "দিবা").forEach { sh ->
                                        FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) })
                                    }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("সকল শ্রেণি", "পঞ্চম শ্রেণি", "চতুর্থ শ্রেণি", "তৃতীয় শ্রেণি", "প্লে গ্রুপ").forEach { cls ->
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

                tab == 1 && !state.currentRole.isTeacherOnly -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "আজকের শিক্ষক হাজিরা (${SchoolDateUtil.todayBnSlash()})")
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
                                            Text(teacher.subjectBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val presentCount = state.studentAttendanceMap.values.count { it == AttendanceStatus.PRESENT }
                    val lateCount = state.studentAttendanceMap.values.count { it == AttendanceStatus.LATE }
                    val absentCount = state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrecisionStatCell("উপস্থিত", "${presentCount.toBn()} জন", "আজ", Icons.Rounded.CheckCircle, StatusPresentGreen, Modifier.weight(1f))
                        PrecisionStatCell("দেরিতে", "${lateCount.toBn()} জন", "আজ", Icons.Rounded.Schedule, StatusLateAmber, Modifier.weight(1f))
                        PrecisionStatCell("অনুপস্থিত", "${absentCount.toBn()} জন", "আজ", Icons.Rounded.Cancel, StatusAbsentRed, Modifier.weight(1f))
                    }

                    SectionHeader(title = "মাসিক ক্যালেন্ডার ভিউ (${SchoolDateUtil.todayBnFull()})")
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
                            val currentDay = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
                            (1..28).toList().chunked(7).forEach { week ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    week.forEach { day ->
                                        val isFriday = day % 7 == 0
                                        val isToday = day == currentDay.coerceIn(1, 28)
                                        val bg = when {
                                            isToday -> MaterialTheme.colorScheme.primary
                                            isFriday -> MaterialTheme.colorScheme.surfaceContainer
                                            day % 11 == 0 -> StatusLateBg
                                            else -> StatusPresentBg
                                        }
                                        val fg = when {
                                            isToday -> Color.White
                                            isFriday -> MaterialTheme.colorScheme.onSurfaceVariant
                                            day % 11 == 0 -> StatusLateAmber
                                            else -> StatusPresentGreen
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

                    SectionHeader(title = "শিক্ষার্থীভিত্তিক উপস্থিতি হার")
                    state.students.forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.nameBn} (${s.className})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${s.attendancePercent.toBn()}%", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                                }
                                LinearProgressIndicator(progress = { s.attendancePercent / 100f }, modifier = Modifier.fillMaxWidth())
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
}
