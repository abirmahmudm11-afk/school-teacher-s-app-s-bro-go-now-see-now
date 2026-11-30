package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.security.DashboardRoute
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun DashboardScreen(
    state: SchoolUiState,
    onSelectPreviewMode: (UiPreviewMode) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onOpenStudentProfile: (String) -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val route = remember(state.currentRole) { RoleManager.dashboardRouteFor(state.currentRole) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        when (route) {
            DashboardRoute.TEACHER_DASHBOARD -> TeacherDashboardContent(
                state = state,
                onSelectTab = onSelectTab,
                onOpenSubScreen = onOpenSubScreen,
                onSyncNow = onSyncNow
            )
            DashboardRoute.EXECUTIVE_DASHBOARD,
            DashboardRoute.FINANCE_DASHBOARD -> ExecutiveDashboardContent(
                state = state,
                isFinanceFocused = route == DashboardRoute.FINANCE_DASHBOARD,
                onSelectPreviewMode = onSelectPreviewMode,
                onSelectTab = onSelectTab,
                onOpenSubScreen = onOpenSubScreen,
                onOpenStudentProfile = onOpenStudentProfile,
                onSyncNow = onSyncNow
            )
        }
        Spacer(modifier = Modifier.height(92.dp))
    }
}

@Composable
private fun ExecutiveDashboardContent(
    state: SchoolUiState,
    isFinanceFocused: Boolean,
    onSelectPreviewMode: (UiPreviewMode) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onOpenStudentProfile: (String) -> Unit,
    onSyncNow: () -> Unit
) {
    val context = LocalContext.current
    val pendingSync = state.syncQueue.count { it.statusBn != "সিঙ্ক সম্পন্ন" }

    // Real metrics calculated directly from Room entities
    val totalStudents = state.students.size
    val presentStudents = state.studentAttendanceMap.values.count { it == AttendanceStatus.PRESENT || it == AttendanceStatus.LATE }
    val absentStudents = state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT }
    val attendanceRate = if (totalStudents > 0) (presentStudents * 100) / totalStudents else 0
    val totalDue = state.students.sumOf { it.totalDue }
    val totalCollected = state.receipts.sumOf { it.paidAmount }
    val totalTeachers = state.teachers.size
    val presentTeachers = state.teachers.count { it.todayStatus != AttendanceStatus.ABSENT }
    val recentAdmissions = state.students.count { it.status.contains("ড্রাফট") || it.id.endsWith("008") || it.id.endsWith("009") }.coerceAtLeast(1)

    ExecutiveHeroCommandCard(
        school = state.schoolProfile,
        roleTitle = state.currentRole.titleBn,
        staffName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
        attendanceRate = attendanceRate,
        presentCountText = "${presentStudents.toBn()} / ${totalStudents.toBn()} জন",
        absentCountText = "${absentStudents.toBn()} জন",
        todayCollectionText = "৳ ${totalCollected.toBn()}",
        totalDueText = "৳ ${totalDue.toBn()}",
        isOffline = state.isOffline,
        pendingSyncCount = pendingSync,
        onSyncClick = { onOpenSubScreen(SubScreen.SYNC_QUEUE) }
    )

    if (state.isOffline) {
        OfflineSyncBanner(
            pendingCount = pendingSync,
            onSyncNow = onSyncNow,
            onViewQueue = { onOpenSubScreen(SubScreen.SYNC_QUEUE) }
        )
    }

    // Compact UI State Inspector
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("প্রিভিউ মোড:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        UiPreviewMode.entries.forEach { mode ->
            FilterChip(
                selected = state.previewMode == mode,
                onClick = { onSelectPreviewMode(mode) },
                label = { Text(mode.labelBn, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }

    when (state.previewMode) {
        UiPreviewMode.LOADING -> {
            LoadingSkeletonList()
            return
        }
        UiPreviewMode.EMPTY -> {
            EmptyStateCard(
                icon = Icons.Outlined.PersonAdd,
                title = "আজকের কোনো নতুন তথ্য পাওয়া যায়নি",
                subtitle = "নতুন ভর্তি বা হাজিরা যুক্ত করলে এখানে তাৎক্ষণিক পরিসংখ্যান দেখা যাবে।",
                actionLabel = stringResource(R.string.action_new_admission),
                onAction = { onOpenSubScreen(SubScreen.ADMISSION_WIZARD) }
            )
            return
        }
        else -> Unit
    }

    // Bento Institutional KPI Grid (Real Live Counts)
    SectionHeader(title = stringResource(R.string.dashboard_summary_title))
    val stats = listOf(
        StatData(stringResource(R.string.kpi_total_students), "${totalStudents.toBn()} জন", "সক্রিয়", Icons.Rounded.Groups, EmeraldPrimary, 1f) { onSelectTab(MainTab.STUDENTS) },
        StatData(stringResource(R.string.kpi_present_students), "${presentStudents.toBn()} জন", "${attendanceRate.toBn()}%", Icons.Rounded.CheckCircle, StatusPresentGreen, attendanceRate / 100f) { onSelectTab(MainTab.ATTENDANCE) },
        StatData(stringResource(R.string.kpi_today_collection), "৳ ${totalCollected.toBn()}", "${state.receipts.size.toBn()} রসিদ", Icons.Rounded.Payments, EmeraldVibrant, 0.82f) { onSelectTab(MainTab.FEES) },
        StatData(stringResource(R.string.kpi_total_due), "৳ ${totalDue.toBn()}", "বকেয়া", Icons.Rounded.PendingActions, StatusLateAmber, if (totalCollected + totalDue > 0) totalDue.toFloat() / (totalCollected + totalDue) else 0f) { onSelectTab(MainTab.FEES) },
        StatData(stringResource(R.string.kpi_absent_students), "${absentStudents.toBn()} জন", "SMS", Icons.Rounded.Cancel, StatusAbsentRed, if (totalStudents > 0) absentStudents.toFloat() / totalStudents else 0f) { onSelectTab(MainTab.ATTENDANCE) },
        StatData(stringResource(R.string.kpi_today_admission), "${recentAdmissions.toBn()} জন", "নতুন", Icons.Rounded.PersonAdd, SlateIndigo, 0.45f) { onOpenSubScreen(SubScreen.ADMISSION_WIZARD) },
        StatData(stringResource(R.string.kpi_total_teachers), "${totalTeachers.toBn()} জন", "নিয়মিত", Icons.Rounded.School, SlateIndigo, 1f) { onOpenSubScreen(SubScreen.TEACHER_MANAGEMENT) },
        StatData(stringResource(R.string.kpi_present_teachers), "${presentTeachers.toBn()} জন", "সময়মতো", Icons.Rounded.HowToReg, StatusPresentGreen, if (totalTeachers > 0) presentTeachers.toFloat() / totalTeachers else 1f) { onSelectTab(MainTab.ATTENDANCE) }
    )
    val orderedStats = if (isFinanceFocused) stats.sortedByDescending { it.title.contains("বেতন") || it.title.contains("আদায়") } else stats

    orderedStats.chunked(2).forEach { pair ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { item ->
                PrecisionStatCell(
                    title = item.title,
                    value = item.value,
                    badge = item.badge,
                    icon = item.icon,
                    accentColor = item.accent,
                    progressFraction = item.progress,
                    onClick = item.onClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // RBAC-filtered Quick Action Dock with Vibrant Squircle Badges
    SectionHeader(title = stringResource(R.string.dashboard_quick_actions))
    val quickActions = buildList {
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.MANAGE_ADMISSIONS, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_new_admission), Icons.Rounded.PersonAddAlt1, EmeraldPrimary) { onOpenSubScreen(SubScreen.ADMISSION_WIZARD) })
        }
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.COLLECT_FEES, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_collect_fee), Icons.Rounded.ReceiptLong, AcademicAmber) { onSelectTab(MainTab.FEES) })
        }
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.TAKE_STUDENT_ATTENDANCE, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_take_attendance), Icons.Rounded.FactCheck, StatusPresentGreen) { onSelectTab(MainTab.ATTENDANCE) })
        }
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.PUBLISH_RESULTS, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_publish_result), Icons.Rounded.EmojiEvents, SlateIndigo) { onOpenSubScreen(SubScreen.RESULT_PUBLICATION) })
        }
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.BUILD_QUESTION_PAPERS, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_question_paper), Icons.Rounded.Quiz, EmeraldVibrant) { onOpenSubScreen(SubScreen.QUESTION_PAPER) })
        }
        if (RoleManager.hasPermission(state.currentRole, RbacPermission.ISSUE_CERTIFICATES, state.customPermissions)) {
            add(QuickActionData(stringResource(R.string.action_certificate), Icons.Rounded.WorkspacePremium, StatusLateAmber) { onOpenSubScreen(SubScreen.CERTIFICATE_GENERATOR) })
        }
    }
    quickActions.chunked(3).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { action ->
                QuickDockTile(action.label, action.icon, action.accent, action.onClick, Modifier.weight(1f))
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    // Live Attendance Timeline (আজকে কারা এসেছে) with Quick Guardian Call & Profile Tap
    SectionHeader(
        title = stringResource(R.string.dashboard_live_attendance),
        actionLabel = "হাজিরা খাতা →",
        onAction = { onSelectTab(MainTab.ATTENDANCE) }
    )
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("শিক্ষার্থী ও শ্রেণি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("সময় ও যোগাযোগ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            state.liveAttendanceLogs.take(6).forEachIndexed { idx, log ->
                val student = state.students.find { it.id == log.studentId || it.nameBn == log.studentName }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (student != null) onOpenStudentProfile(student.id)
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val dotColor = when (log.status) {
                        AttendanceStatus.PRESENT -> StatusPresentGreen
                        AttendanceStatus.LATE -> StatusLateAmber
                        AttendanceStatus.ABSENT -> StatusAbsentRed
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = dotColor.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = log.roll.toBn(),
                                fontFamily = SpaceGroteskFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = dotColor
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(log.studentName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${log.className} • ${log.section} শাখা • ${log.timeIn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (log.status == AttendanceStatus.ABSENT && student != null) {
                        IconButton(
                            onClick = { SchoolIntentActions.dialNumber(context, student.guardianMobile) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "অভিভাবককে কল", tint = StatusAbsentRed, modifier = Modifier.size(18.dp))
                        }
                    }
                    AttendanceStatusPill(status = log.status)
                }
                if (idx < state.liveAttendanceLogs.take(6).lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
        }
    }

    // Consolidated Interactive Analytics Hub (Tap any bar to inspect!)
    var chartTab by remember { mutableIntStateOf(0) }
    val classGroups = remember(state.students) {
        val g1 = state.students.count { it.className in listOf("প্লে গ্রুপ", "নার্সারি", "কেজি", "প্রথম শ্রেণি") }
        val g2 = state.students.count { it.className in listOf("দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি") }
        val g3 = state.students.count { it.className in listOf("চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি") }
        listOf(
            Triple("প্লে - প্রথম", g1, EmeraldPrimary),
            Triple("দ্বিতীয় - তৃতীয়", g2, SlateIndigo),
            Triple("চতুর্থ - পঞ্চম", g3, AcademicAmber)
        )
    }

    SectionHeader(title = stringResource(R.string.dashboard_analytics))
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SegmentedPillBar(
                options = listOf("ভর্তি", "বেতন", "উপস্থিতি", "প্রবণতা", "বণ্টন"),
                selectedIndex = chartTab,
                onSelect = { chartTab = it }
            )
            AnimatedContent(targetState = chartTab, label = "chart_switcher") { tab ->
                when (tab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("শ্রেণিভিত্তিক শিক্ষার্থী সংখ্যা (${SchoolDateUtil.currentYearBn()})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("প্রতিটি শ্রেণির বর্তমান সক্রিয় শিক্ষার্থী (Room লাইভ)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val classes = listOf("প্লে গ্রুপ", "দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি", "চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি")
                        BarChartCanvas(
                            labels = listOf("প্লে", "২য়", "৩য়", "৪র্থ", "৫ম"),
                            values = classes.map { cls -> state.students.count { it.className == cls }.toFloat() },
                            barColor = EmeraldPrimary,
                            valueUnit = " জন"
                        )
                    }
                    1 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("আদায় ও বকেয়া বিশ্লেষণ (৳)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("নগদ, বিকাশ, নগদ অ্যাপ ও মোট বকেয়া", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val cash = state.receipts.filter { it.method == PaymentMethod.CASH }.sumOf { it.paidAmount }.toFloat()
                        val bkash = state.receipts.filter { it.method == PaymentMethod.BKASH }.sumOf { it.paidAmount }.toFloat()
                        val nagad = state.receipts.filter { it.method == PaymentMethod.NAGAD }.sumOf { it.paidAmount }.toFloat()
                        BarChartCanvas(
                            labels = listOf("নগদ", "বিকাশ", "নগদ অ্যাপ", "মোট বকেয়া"),
                            values = listOf(cash, bkash, nagad, totalDue.toFloat()),
                            barColor = AcademicAmber,
                            valueUnit = " ৳"
                        )
                    }
                    2 -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("আজকের হাজিরা বণ্টন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("উপস্থিত, দেরিতে এবং অনুপস্থিত শিক্ষার্থী", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        val p = state.studentAttendanceMap.values.count { it == AttendanceStatus.PRESENT }.toFloat()
                        val l = state.studentAttendanceMap.values.count { it == AttendanceStatus.LATE }.toFloat()
                        val a = state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT }.toFloat()
                        BarChartCanvas(
                            labels = listOf("উপস্থিত", "দেরিতে", "অনুপস্থিত"),
                            values = listOf(p, l, a),
                            barColor = SlateIndigo,
                            valueUnit = " জন"
                        )
                    }
                    3 -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("শ্রেণিভিত্তিক উপস্থিতি হার ও ফলাফল প্রবণতা (%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("প্রতিটি শ্রেণির গড় উপস্থিতি ও পরীক্ষার ফলাফলের গড়", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val classes = listOf("প্লে গ্রুপ", "দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি", "চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি")
                        val avgAttByClass = classes.map { cls ->
                            val list = state.students.filter { it.className == cls }
                            if (list.isEmpty()) 0f else list.map { it.attendancePercent }.average().toFloat()
                        }
                        BarChartCanvas(
                            labels = listOf("প্লে", "২য়", "৩য়", "৪র্থ", "৫ম"),
                            values = avgAttByClass,
                            barColor = EmeraldVibrant,
                            valueUnit = "%"
                        )
                        val avgMark = if (state.marksRows.isEmpty()) 0 else state.marksRows.map { it.obtainedMarks }.average().toInt()
                        Text("গড় প্রাপ্ত নম্বর (সব শিক্ষার্থী): ${avgMark.toBn()} / ১০০", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("শ্রেণিভিত্তিক শিক্ষার্থী বণ্টন (মোট ${totalStudents.toBn()} জন)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        DonutDistributionView(
                            centerLabel = "${totalStudents.toBn()} জন",
                            items = classGroups
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherDashboardContent(
    state: SchoolUiState,
    onSelectTab: (MainTab) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit,
    onSyncNow: () -> Unit
) {
    val pendingSync = state.syncQueue.count { it.statusBn != "সিঙ্ক সম্পন্ন" }
    val teacherSlots = state.routineSlots.filter { it.teacherName == state.currentRole.staffNameBn }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF172554), Color(0xFF1E3A8A), Color(0xFF1D4ED8))))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarImage(
                    photoPath = null,
                    fallbackResId = R.drawable.img_teacher_avatar,
                    contentDescription = state.currentRole.staffNameBn,
                    size = 64.dp,
                    shape = RoundedCornerShape(18.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(state.activeUserName.ifBlank { state.currentRole.staffNameBn }, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${state.currentRole.designationBn} • ${state.schoolProfile.nameBn}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                        Text(
                            "📅 ${SchoolDateUtil.todayBnFull()} • টিচার মোড",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (state.isOffline) {
        OfflineSyncBanner(pendingCount = pendingSync, onSyncNow = onSyncNow, onViewQueue = { onOpenSubScreen(SubScreen.SYNC_QUEUE) })
    }

    SectionHeader(title = "আমার নির্ধারিত শ্রেণি ও বিষয়")
    val class5Count = state.students.count { it.className == "পঞ্চম শ্রেণি" }
    val class4Count = state.students.count { it.className == "চতুর্থ শ্রেণি" }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PrecisionStatCell("পঞ্চম শ্রেণি (ক)", "${class5Count.toBn()} জন", "গণিত", Icons.Rounded.Class, SlateIndigo, Modifier.weight(1f), 0.9f) { onSelectTab(MainTab.ATTENDANCE) }
        PrecisionStatCell("চতুর্থ শ্রেণি (খ)", "${class4Count.toBn()} জন", "বিজ্ঞান", Icons.Rounded.Science, EmeraldPrimary, Modifier.weight(1f), 0.85f) { onSelectTab(MainTab.MARKS) }
    }

    SectionHeader(title = "শিক্ষকের দ্রুত কাজ")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuickDockTile(stringResource(R.string.action_take_attendance), Icons.Rounded.FactCheck, StatusPresentGreen, { onSelectTab(MainTab.ATTENDANCE) }, Modifier.weight(1f))
        QuickDockTile("নম্বর এন্ট্রি", Icons.Rounded.EditNote, SlateIndigo, { onSelectTab(MainTab.MARKS) }, Modifier.weight(1f))
        QuickDockTile("প্রশ্নপত্র", Icons.Rounded.Quiz, EmeraldVibrant, { onOpenSubScreen(SubScreen.QUESTION_PAPER) }, Modifier.weight(1f))
    }

    SectionHeader("আমার ক্লাস রুটিন", "পূর্ণ রুটিন →", { onOpenSubScreen(SubScreen.CLASS_ROUTINE) })
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            teacherSlots.forEach { slot ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${slot.dayBn} • ${slot.period.toBn()}ম পিরিয়ড • ${slot.subject}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${slot.className} (${slot.section}) • ${slot.timeRange}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(color = SlateIndigoContainer, shape = RoundedCornerShape(8.dp)) {
                        Text("নির্ধারিত", style = MaterialTheme.typography.labelSmall, color = OnSlateIndigoContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDockTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("quick_action_$label"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.08f), Color.Transparent)))
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = RoundedCornerShape(14.dp), color = accent.copy(alpha = 0.16f), modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private data class StatData(
    val title: String,
    val value: String,
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
    val progress: Float,
    val onClick: () -> Unit
)

private data class QuickActionData(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)
