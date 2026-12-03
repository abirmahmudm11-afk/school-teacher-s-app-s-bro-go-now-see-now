package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.*
import com.example.security.RoleManager
import com.example.ui.components.RealDocumentPreviewDialog
import com.example.ui.screens.*
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.SchoolUiViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolMainShell(
    viewModel: SchoolUiViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = state.themeMode.resolveDark(systemDark)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val allowedTabs = remember(state.currentRole) { RoleManager.allowedTabsFor(state.currentRole) }
    val navItems = remember(state.currentRole, allowedTabs) {
        allowedTabs.map { tab ->
            when (tab) {
                MainTab.DASHBOARD -> NavItem(
                    tab = tab,
                    labelRes = when {
                        state.currentRole.isTeacherOnly -> R.string.nav_teacher_home
                        state.currentRole.isStudentOnly -> R.string.nav_student_home
                        else -> R.string.nav_dashboard
                    },
                    icon = when {
                        state.currentRole.isTeacherOnly -> Icons.Outlined.Home
                        state.currentRole.isStudentOnly -> Icons.Outlined.School
                        else -> Icons.Outlined.Dashboard
                    },
                    selectedIcon = when {
                        state.currentRole.isTeacherOnly -> Icons.Rounded.Home
                        state.currentRole.isStudentOnly -> Icons.Rounded.School
                        else -> Icons.Rounded.Dashboard
                    }
                )
                MainTab.STUDENTS -> NavItem(tab, R.string.nav_students, Icons.Outlined.Groups, Icons.Rounded.Groups)
                MainTab.ATTENDANCE -> NavItem(tab, R.string.nav_attendance, Icons.Outlined.FactCheck, Icons.Rounded.FactCheck)
                MainTab.FEES -> NavItem(tab, R.string.nav_fees, Icons.Outlined.Payments, Icons.Rounded.Payments)
                MainTab.MARKS -> NavItem(tab, R.string.nav_marks, Icons.Outlined.EditNote, Icons.Rounded.EditNote)
                MainTab.QUESTIONS -> NavItem(tab, R.string.nav_questions, Icons.Outlined.Quiz, Icons.Rounded.Quiz)
                MainTab.MORE -> NavItem(tab, R.string.nav_more, Icons.Outlined.Apps, Icons.Rounded.Apps)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val isExpanded = maxWidth >= 680.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (state.activeSubScreen == SubScreen.NONE) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                        ),
                        title = {
                            Column {
                                Text(
                                    text = state.schoolProfile.nameBn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.currentRole.titleBn} • ${state.activeUserName.ifBlank { state.currentRole.staffNameBn }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.toggleDarkTheme(systemDark) },
                                modifier = Modifier.testTag("topbar_theme_toggle")
                            ) {
                                Icon(
                                    imageVector = if (effectiveDark) Icons.Rounded.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "থিম পরিবর্তন",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleOfflineMode() },
                                modifier = Modifier.testTag("topbar_offline_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.isOffline) Icons.Rounded.CloudOff else Icons.Outlined.CloudDone,
                                    contentDescription = "অফলাইন/অনলাইন",
                                    tint = if (state.isOffline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openSubScreen(SubScreen.NOTICE_SMS) },
                                modifier = Modifier.testTag("topbar_notices_button")
                            ) {
                                BadgedBox(badge = { Badge { Text("${state.notices.size}") } }) {
                                    Icon(Icons.Outlined.Notifications, contentDescription = "নোটিশ")
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("topbar_role_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        state.currentRole.badgeCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isExpanded && state.activeSubScreen == SubScreen.NONE) {
                    FloatingPillNavBar(
                        items = navItems,
                        selectedTab = state.currentTab,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                if (isExpanded && state.activeSubScreen == SubScreen.NONE) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.tab
                            val labelText = stringResource(item.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = { Icon(if (selected) item.selectedIcon else item.icon, contentDescription = labelText) },
                                label = { Text(labelText) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.widthIn(max = 780.dp).fillMaxSize()) {
                        ActiveScreenRouter(
                            state = state,
                            viewModel = viewModel,
                            onLogout = onLogout
                        )
                    }
                }
            }
        }
    }

    if (state.activeDocumentPreview != null) {
        RealDocumentPreviewDialog(
            doc = state.activeDocumentPreview!!,
            school = state.schoolProfile,
            onDismiss = { viewModel.closeDocumentPreview() },
            onExportPdf = { viewModel.exportDocumentPdf(state.activeDocumentPreview!!) },
            onPrint = { viewModel.printDocumentReal(state.activeDocumentPreview!!) }
        )
    }
}

@Composable
private fun FloatingPillNavBar(
    items: List<NavItem>,
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val selected = selectedTab == item.tab
                    val labelText = stringResource(item.labelRes)
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        label = "nav_pill_bg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "nav_pill_fg"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .clickable { onSelectTab(item.tab) }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("nav_${item.tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = labelText,
                            tint = contentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveScreenRouter(
    state: SchoolUiState,
    viewModel: SchoolUiViewModel,
    onLogout: () -> Unit
) {
    when (state.activeSubScreen) {
        SubScreen.ADMISSION_WIZARD -> AdmissionWizardScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onSubmitAdmission = { cls, sec, sh, name, roll, dob, gen, bg, addr, brn, brPin, fn, mn, gn, gm, occ, rel, photo, bcert, isOnline ->
                viewModel.submitAdmission(cls, sec, sh, name, roll, dob, gen, bg, addr, brn, brPin, fn, mn, gn, gm, occ, rel, photo, bcert, isOnline)
            },
            onApproveOnlineApplication = { id -> viewModel.approveOnlineApplication(id) },
            onRejectOnlineApplication = { id -> viewModel.rejectOnlineApplication(id) },
            onOpenStudentProfile = { id -> viewModel.selectStudent(id) },
            onPreviewDoc = { viewModel.openDocumentPreview(it) },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onPrintDoc = { viewModel.printDocumentReal(it) },
            onShowMessage = { viewModel.showMessage(it) }
        )

        SubScreen.STUDENT_PROFILE -> {
            val student = state.students.find { it.id == state.selectedStudentId } ?: state.students.firstOrNull()
            if (student == null) {
                BackHandler { viewModel.closeSubScreen() }
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.closeSubScreen() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে")
                        }
                        Text(stringResource(R.string.student_profile_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    com.example.ui.components.EmptyStateCard(
                        icon = Icons.Outlined.PersonSearch,
                        title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                        subtitle = "নতুন শিক্ষার্থী ভর্তি করলে প্রোফাইল এখানে দেখা যাবে।",
                        actionLabel = "ফিরে যান",
                        onAction = { viewModel.closeSubScreen() }
                    )
                }
            } else {
                val stuAtt = state.allAttendanceRecords.filter { it.studentId == student.id }
                val realAttPct = if (stuAtt.isEmpty()) null else (stuAtt.count { it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.LATE.name } * 100) / stuAtt.size
                StudentProfileScreen(
                    student = student,
                    school = state.schoolProfile,
                    attendancePercent = realAttPct,
                    receipts = state.receipts.filter { it.studentId == student.id },
                    marksRows = state.marksRows.filter { it.studentId == student.id },
                    certificates = state.certificates.filter { it.studentId == student.id },
                    onBack = { viewModel.closeSubScreen() },
                    onOpenFees = { viewModel.closeSubScreen(); viewModel.selectTab(MainTab.FEES) },
                    onOpenSms = { viewModel.openSubScreen(SubScreen.NOTICE_SMS) },
                    onUpdatePhoto = { uri -> viewModel.updateStudentPhoto(student.id, uri) },
                    onUpdateStudent = { updated -> viewModel.updateStudentDetails(updated) },
                    onDeleteStudent = { id -> viewModel.deleteStudent(id) },
                    onEditId = { oldId, newId -> viewModel.renameStudentId(oldId, newId) },
                    onPreviewDoc = { viewModel.openDocumentPreview(it) },
                    onExportPdf = { viewModel.exportDocumentPdf(it) },
                    onPrintDoc = { viewModel.printDocumentReal(it) },
                    onShowMessage = { viewModel.showMessage(it) }
                )
            }
        }

        SubScreen.TEACHER_MANAGEMENT -> TeacherManagementScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onAddTeacher = { n, s, m, e, addr, c, sal, jd, photo ->
                viewModel.addTeacher(n, s, m, e, addr, c, sal, jd, photo)
            },
            onUpdateTeacher = { viewModel.updateTeacher(it) },
            onUpdateTeacherPhoto = { id, uri -> viewModel.updateTeacherPhoto(id, uri) },
            onPaySalary = { viewModel.payTeacherSalary(it) },
            onDeleteTeacher = { viewModel.deleteTeacher(it) },
            onToggleTeacherActive = { viewModel.toggleTeacherActive(it) },
            onShowMessage = { viewModel.showMessage(it) }
        )

        SubScreen.CLASS_ROUTINE -> ClassRoutineScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onToggleClassEnabled = { viewModel.toggleClassEnabled(it) },
            onUpdateClassConfig = { cls, en, cap, sh, secs -> viewModel.updateClassConfig(cls, en, cap, sh, secs) },
            onAddRoutineSlot = { d, p, t, c, sec, sub, teach, room -> viewModel.addRoutineSlot(d, p, t, c, sec, sub, teach, room) },
            onUpdateRoutineSlot = { viewModel.updateRoutineSlot(it) },
            onDeleteRoutineSlot = { viewModel.deleteRoutineSlot(it) },
            onPreviewDoc = { viewModel.openDocumentPreview(it) },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onPrintDoc = { viewModel.printDocumentReal(it) }
        )

        SubScreen.MARKS_ENTRY -> MarksEntryScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onUpdateMark = { id, m, ex, sub -> viewModel.updateMark(id, m, ex, sub) },
            onSaveDraft = { viewModel.saveMarksDraft() },
            onSubmitMarks = { viewModel.submitMarks() }
        )

        SubScreen.RESULT_PUBLICATION -> ResultPublicationScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onCreateExam = { n, t, y, c, d -> viewModel.createExam(n, t, y, c, d) },
            onTogglePublish = { examId -> viewModel.togglePublishResult(examId) },
            onToggleLinkActive = { examId -> viewModel.toggleExamLinkActive(examId) },
            onEditAfterPublish = { viewModel.openSubScreen(SubScreen.MARKS_ENTRY) },
            onSendResultSms = { tpl, rec, cnt, msg, phones -> viewModel.sendSmsTemplate(tpl, rec, cnt, msg, phones) },
            onDownloadQrPng = { title, url -> viewModel.downloadQrPng(title, url) },
            onPreviewDoc = { viewModel.openDocumentPreview(it) },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onPrintDoc = { viewModel.printDocumentReal(it) },
            onShowMessage = { viewModel.showMessage(it) }
        )

        SubScreen.QUESTION_PAPER -> QuestionPaperScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onAddQuestion = { t, p, a, m, b, sub, cls, brd, yr, oa, ob, oc, od ->
                viewModel.addQuestion(t, p, a, m, b, sub, cls, brd, yr, oa, ob, oc, od)
            },
            onUpdateQuestion = { viewModel.updateQuestion(it) },
            onDuplicateQuestion = { viewModel.duplicateQuestion(it) },
            onDeleteQuestion = { viewModel.deleteQuestion(it) },
            onMoveUp = { viewModel.moveQuestionUp(it) },
            onPreviewDoc = { viewModel.openDocumentPreview(it) },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onPrintDoc = { viewModel.printDocumentReal(it) },
            onExportOmrPdf = { title, cnt -> viewModel.exportOmrPdf(title, cnt) },
            onPrintOmrSheet = { title, cnt -> viewModel.printOmrSheet(title, cnt) }
        )

        SubScreen.CERTIFICATE_GENERATOR -> CertificateScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onIssueCertificate = { type, id, purpose, date -> viewModel.issueCertificate(type, id, purpose, date) },
            onPreviewDoc = { viewModel.openDocumentPreview(it) },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onPrintDoc = { viewModel.printDocumentReal(it) }
        )

        SubScreen.NOTICE_SMS -> NoticeSmsScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onSendNotice = { t, b, a, p -> viewModel.sendNotice(t, b, a, p) },
            onUpdateNotice = { viewModel.updateNotice(it) },
            onToggleNoticePin = { viewModel.toggleNoticePin(it) },
            onDeleteNotice = { viewModel.deleteNotice(it) },
            onSendSms = { tpl, rec, cnt, msg, phones -> viewModel.sendSmsTemplate(tpl, rec, cnt, msg, phones) }
        )

        SubScreen.REPORTS_HUB -> ReportsHubScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() },
            onExportPdf = { viewModel.exportDocumentPdf(it) },
            onExportCsv = { title, prefix, headers, rows -> viewModel.exportReportCsv(title, prefix, headers, rows) },
            onPrintDoc = { viewModel.printDocumentReal(it) }
        )

        SubScreen.SETTINGS_PERMISSIONS -> SettingsAndSyncScreen(
            state = state,
            isSyncOnly = false,
            onBack = { viewModel.closeSubScreen() },
            onUpdateSchool = { n, e, p, a, pr, inst, yr -> viewModel.updateSchoolProfile(n, e, p, a, pr, inst, yr) },
            onUpdateSchoolLogo = { uri -> viewModel.updateSchoolLogo(uri) },
            onAddAuthorizedStaff = { n, e, m, r -> viewModel.addAuthorizedStaff(n, e, m, r) },
            onToggleStaffActive = { email, active -> viewModel.toggleStaffActive(email, active) },
            onTogglePermission = { viewModel.togglePermission(it) },
            onToggleOffline = { viewModel.toggleOfflineMode() },
            onToggleDarkTheme = { viewModel.toggleDarkTheme() },
            onSetThemeMode = { viewModel.setThemeMode(it) },
            onUpdateIntegrations = { smsUrl, resUrl -> viewModel.updateIntegrationSettings(smsUrl, resUrl) },
            onExportBackup = { uri -> viewModel.exportBackupToUri(uri) },
            onImportBackup = { uri -> viewModel.importBackupFromUri(uri) },
            onSyncAll = { viewModel.syncAllNow() }
        )

        SubScreen.SYNC_QUEUE -> SettingsAndSyncScreen(
            state = state,
            isSyncOnly = true,
            onBack = { viewModel.closeSubScreen() },
            onUpdateSchool = { _, _, _, _, _, _, _ -> },
            onUpdateSchoolLogo = {},
            onAddAuthorizedStaff = { _, _, _, _ -> },
            onToggleStaffActive = { _, _ -> },
            onTogglePermission = {},
            onToggleOffline = { viewModel.toggleOfflineMode() },
            onToggleDarkTheme = { viewModel.toggleDarkTheme() },
            onSetThemeMode = { viewModel.setThemeMode(it) },
            onUpdateIntegrations = { _, _ -> },
            onExportBackup = {},
            onImportBackup = {},
            onSyncAll = { viewModel.syncAllNow() }
        )

        SubScreen.ABOUT -> AboutScreen(
            state = state,
            onBack = { viewModel.closeSubScreen() }
        )

        SubScreen.NONE -> {
            when (state.currentTab) {
                MainTab.DASHBOARD -> DashboardScreen(
                    state = state,
                    onSelectTab = { viewModel.selectTab(it) },
                    onOpenSubScreen = { viewModel.openSubScreen(it) },
                    onOpenStudentProfile = { viewModel.selectStudent(it) },
                    onSyncNow = { viewModel.syncAllNow() }
                )

                MainTab.STUDENTS -> StudentHubScreen(
                    state = state,
                    onSelectStudent = { viewModel.selectStudent(it) },
                    onStartAdmission = { viewModel.openSubScreen(SubScreen.ADMISSION_WIZARD) },
                    onOpenFeeCollection = { viewModel.selectTab(MainTab.FEES) },
                    onUpdateStudent = { viewModel.updateStudentDetails(it) },
                    onDeleteStudent = { viewModel.deleteStudent(it) },
                    onEditId = { oldId, newId -> viewModel.renameStudentId(oldId, newId) },
                    onExportPdf = { viewModel.exportDocumentPdf(it) },
                    onExportCsv = { title, prefix, headers, rows -> viewModel.exportReportCsv(title, prefix, headers, rows) },
                    onPrintDoc = { viewModel.printDocumentReal(it) }
                )

                MainTab.ATTENDANCE -> AttendanceScreen(
                    state = state,
                    onSelectDate = { key, label -> viewModel.selectAttendanceDate(key, label) },
                    onSetStudentAttendance = { id, st -> viewModel.setStudentAttendance(id, st) },
                    onMarkAll = { ids, st -> viewModel.markAllAttendance(ids, st) },
                    onSaveAttendance = { viewModel.saveAttendanceWithMessage() },
                    onSendAbsentSms = { cnt, msg, phones ->
                        viewModel.sendSmsTemplate("অনুপস্থিতি সতর্কতা", "আজকের অনুপস্থিত শিক্ষার্থী", cnt, msg, phones)
                    },
                    onUpdateTeacherAttendance = { id, st -> viewModel.updateTeacherAttendance(id, st) },
                    onMarkTeacherCheckOut = { id -> viewModel.markTeacherCheckOut(id) }
                )

                MainTab.FEES -> FeeManagementScreen(
                    state = state,
                    onRecordPayment = { id, m, ft, tf, paid, waiver, trx, method, rem ->
                        viewModel.recordManualPayment(id, m, ft, tf, paid, waiver, trx, method, rem)
                    },
                    onPreviewDoc = { viewModel.openDocumentPreview(it) },
                    onExportPdf = { viewModel.exportDocumentPdf(it) },
                    onPrintDoc = { viewModel.printDocumentReal(it) },
                    onUpdateClassFees = { cls, monthly, adm, ex -> viewModel.updateClassFees(cls, monthly, adm, ex) },
                    onSendBulkDueSms = { cnt, msg, phones ->
                        viewModel.sendSmsTemplate("বকেয়া বেতন তাগাদা", "সকল বকেয়া অভিভাবক", cnt, msg, phones)
                    },
                    onShowMessage = { viewModel.showMessage(it) }
                )

                MainTab.MARKS -> MarksEntryScreen(
                    state = state,
                    onBack = null,
                    onUpdateMark = { id, m, ex, sub -> viewModel.updateMark(id, m, ex, sub) },
                    onSaveDraft = { viewModel.saveMarksDraft() },
                    onSubmitMarks = { viewModel.submitMarks() }
                )

                MainTab.QUESTIONS -> QuestionPaperScreen(
                    state = state,
                    onBack = null,
                    onAddQuestion = { t, p, a, m, b, sub, cls, brd, yr, oa, ob, oc, od ->
                        viewModel.addQuestion(t, p, a, m, b, sub, cls, brd, yr, oa, ob, oc, od)
                    },
                    onUpdateQuestion = { viewModel.updateQuestion(it) },
                    onDuplicateQuestion = { viewModel.duplicateQuestion(it) },
                    onDeleteQuestion = { viewModel.deleteQuestion(it) },
                    onMoveUp = { viewModel.moveQuestionUp(it) },
                    onPreviewDoc = { viewModel.openDocumentPreview(it) },
                    onExportPdf = { viewModel.exportDocumentPdf(it) },
                    onPrintDoc = { viewModel.printDocumentReal(it) },
                    onExportOmrPdf = { title, cnt -> viewModel.exportOmrPdf(title, cnt) },
                    onPrintOmrSheet = { title, cnt -> viewModel.printOmrSheet(title, cnt) }
                )

                MainTab.MORE -> MoreModulesHubScreen(
                    state = state,
                    onOpenSubScreen = { viewModel.openSubScreen(it) },
                    onLogout = onLogout
                )
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)
