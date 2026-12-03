package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SchoolDatabase
import com.example.data.local.UserEntity
import com.example.data.remote.FirebaseSchoolDataSource
import com.example.data.repository.SchoolRepository
import com.example.model.*
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.util.SchoolBackupEngine
import com.example.util.SchoolDateUtil
import com.example.util.SchoolDocumentEngine
import com.example.util.SchoolIntentActions
import com.example.util.SchoolMediaHelper
import com.example.util.SchoolSmsGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Int.toBn(): String = SchoolDateUtil.toBnDigits(this.toString())

fun String.toBnDigits(): String = SchoolDateUtil.toBnDigits(this)

data class SchoolUiState(
    val isLoggedIn: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val isDarkTheme: Boolean = false,
    val currentRole: UserRole = UserRole.SUPER_ADMIN,
    val activeUserId: String = "",
    val activeUserName: String = "",
    val activeUserEmail: String = "",
    val currentTab: MainTab = MainTab.DASHBOARD,
    val activeSubScreen: SubScreen = SubScreen.NONE,
    val isOffline: Boolean = false,
    val schoolProfile: SchoolProfile = SchoolProfile(),
    val cachedUsers: List<UserEntity> = emptyList(),
    val students: List<StudentRecord> = emptyList(),
    val selectedStudentId: String? = null,
    val selectedAttendanceDateKey: String = SchoolDateUtil.todayKey(),
    val selectedAttendanceDateLabel: String = SchoolDateUtil.todayBnFull(),
    val liveAttendanceLogs: List<LiveAttendanceLog> = emptyList(),
    val allAttendanceRecords: List<com.example.data.local.AttendanceRecordEntity> = emptyList(),
    val studentAttendanceMap: Map<String, AttendanceStatus> = emptyMap(),
    val teachers: List<TeacherRecord> = emptyList(),
    val routineSlots: List<RoutineSlot> = emptyList(),
    val exams: List<ExamRecord> = emptyList(),
    val receipts: List<FeeReceipt> = emptyList(),
    val latestReceipt: FeeReceipt? = null,
    val marksRows: List<MarkEntryRow> = emptyList(),
    val isResultPublished: Boolean = false,
    val questions: List<QuestionItem> = emptyList(),
    val certificates: List<CertificateRecord> = emptyList(),
    val notices: List<NoticeItem> = emptyList(),
    val smsLogs: List<SmsLogItem> = emptyList(),
    val syncQueue: List<SyncQueueItem> = emptyList(),
    val enabledClasses: Map<String, Boolean> = emptyMap(),
    val classConfigs: Map<String, ClassConfig> = emptyMap(),
    val monthlyFeePerClass: Map<String, Int> = emptyMap(),
    val admissionFeePerClass: Map<String, Int> = emptyMap(),
    val examFeePerClass: Map<String, Int> = emptyMap(),
    val customPermissions: Map<String, Boolean> = emptyMap(),
    val smsGatewayUrl: String = "",
    val publicResultBaseUrl: String = "",
    val activeDocumentPreview: DocumentPreviewData? = null,
    val snackbarMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolUiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SchoolDatabase.getInstance(application)
    private val repository = SchoolRepository(
        schoolDao = db.schoolDao(),
        userDao = db.userDao(),
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        routineDao = db.routineDao(),
        examDao = db.examDao(),
        feeReceiptDao = db.feeReceiptDao(),
        attendanceDao = db.attendanceDao(),
        markEntryDao = db.markEntryDao(),
        questionDao = db.questionDao(),
        certificateDao = db.certificateDao(),
        noticeDao = db.noticeDao(),
        smsLogDao = db.smsLogDao(),
        appSettingDao = db.appSettingDao(),
        syncQueueDao = db.syncQueueDao()
    )
    private val remoteDataSource = FirebaseSchoolDataSource(application)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<SchoolUiState> = _uiState.asStateFlow()

    private val selectedDateFlow = MutableStateFlow(SchoolDateUtil.todayKey())
    private var attachedUserEmail: String? = null
    private var syncStarted = false

    init {
        val seed = _uiState.value
        viewModelScope.launch {
            repository.ensureSeeded(
                initialClasses = seed.enabledClasses,
                initialPermissions = seed.customPermissions
            )
        }

        viewModelScope.launch {
            repository.schoolProfileFlow.collect { profile ->
                if (profile != null) _uiState.update { it.copy(schoolProfile = profile) }
            }
        }
        viewModelScope.launch {
            repository.usersFlow.collect { users ->
                _uiState.update { it.copy(cachedUsers = users) }
            }
        }
        viewModelScope.launch {
            repository.studentsFlow.collect { students ->
                _uiState.update { cur ->
                    val att = cur.studentAttendanceMap.toMutableMap()
                    students.forEach { s -> if (!att.containsKey(s.id)) att[s.id] = AttendanceStatus.PRESENT }
                    val validSelectedId = cur.selectedStudentId?.takeIf { selId -> students.any { it.id == selId } }
                    cur.copy(
                        students = students,
                        selectedStudentId = validSelectedId ?: students.firstOrNull()?.id,
                        studentAttendanceMap = att
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.teachersFlow.collect { teachers ->
                _uiState.update { it.copy(teachers = teachers) }
            }
        }
        viewModelScope.launch {
            repository.routineSlotsFlow.collect { slots ->
                _uiState.update { it.copy(routineSlots = slots) }
            }
        }
        viewModelScope.launch {
            repository.examsFlow.collect { exams ->
                _uiState.update { it.copy(exams = exams) }
            }
        }
        viewModelScope.launch {
            repository.receiptsFlow.collect { receipts ->
                _uiState.update { cur ->
                    cur.copy(
                        receipts = receipts,
                        latestReceipt = receipts.firstOrNull() ?: cur.latestReceipt?.takeIf { lr -> receipts.any { it.receiptNo == lr.receiptNo } }
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.allAttendanceRecordsFlow.collect { allRecords ->
                _uiState.update { it.copy(allAttendanceRecords = allRecords) }
            }
        }
        viewModelScope.launch {
            selectedDateFlow.flatMapLatest { dateKey ->
                repository.attendanceForDateFlow(dateKey)
            }.collect { records ->
                _uiState.update { cur ->
                    val map = cur.students.associate { it.id to AttendanceStatus.PRESENT }.toMutableMap()
                    records.forEach { r ->
                        runCatching { AttendanceStatus.valueOf(r.status) }.getOrNull()?.let { st ->
                            map[r.studentId] = st
                        }
                    }
                    val studentsById = cur.students.associateBy { it.id }
                    val logs = if (cur.selectedAttendanceDateKey == SchoolDateUtil.todayKey()) {
                        records.mapNotNull { r ->
                            val s = studentsById[r.studentId] ?: return@mapNotNull null
                            val st = runCatching { AttendanceStatus.valueOf(r.status) }.getOrDefault(AttendanceStatus.PRESENT)
                            LiveAttendanceLog(s.id, s.nameBn, s.roll, s.className, s.section, r.timeIn, st)
                        }
                    } else {
                        cur.liveAttendanceLogs
                    }
                    cur.copy(
                        studentAttendanceMap = if (map.isNotEmpty()) map else cur.studentAttendanceMap,
                        liveAttendanceLogs = logs
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.marksFlow.collect { marks ->
                _uiState.update { it.copy(marksRows = marks) }
            }
        }
        viewModelScope.launch {
            repository.questionsFlow.collect { questions ->
                _uiState.update { it.copy(questions = questions) }
            }
        }
        viewModelScope.launch {
            repository.certificatesFlow.collect { certs ->
                _uiState.update { it.copy(certificates = certs) }
            }
        }
        viewModelScope.launch {
            repository.noticesFlow.collect { notices ->
                _uiState.update { it.copy(notices = notices) }
            }
        }
        viewModelScope.launch {
            repository.smsLogsFlow.collect { sms ->
                _uiState.update { it.copy(smsLogs = sms) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                if (settings.isNotEmpty()) {
                    _uiState.update { cur ->
                        val classes = cur.enabledClasses.toMutableMap()
                        val configs = cur.classConfigs.toMutableMap()
                        val perms = cur.customPermissions.toMutableMap()
                        val fees = cur.monthlyFeePerClass.toMutableMap()
                        val admFees = cur.admissionFeePerClass.toMutableMap()
                        val exFees = cur.examFeePerClass.toMutableMap()
                        var published = cur.isResultPublished
                        var themeMode = cur.themeMode
                        var dark = cur.isDarkTheme
                        var smsGateway = cur.smsGatewayUrl
                        var resultBase = cur.publicResultBaseUrl
                        settings.forEach { (k, v) ->
                            when {
                                k.startsWith("CLASS_") -> {
                                    val cls = k.removePrefix("CLASS_")
                                    val en = v.toBoolean()
                                    classes[cls] = en
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(enabled = en)
                                }
                                k.startsWith("PERM_") -> perms[k.removePrefix("PERM_")] = v.toBoolean()
                                k.startsWith("FEE_") -> {
                                    val cls = k.removePrefix("FEE_")
                                    val amt = v.toIntOrNull() ?: 600
                                    fees[cls] = amt
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(monthlyFee = amt)
                                }
                                k.startsWith("ADMFEE_") -> {
                                    val cls = k.removePrefix("ADMFEE_")
                                    val amt = v.toIntOrNull() ?: 2500
                                    admFees[cls] = amt
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(admissionFee = amt)
                                }
                                k.startsWith("EXAMFEE_") -> {
                                    val cls = k.removePrefix("EXAMFEE_")
                                    val amt = v.toIntOrNull() ?: 400
                                    exFees[cls] = amt
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(examFee = amt)
                                }
                                k.startsWith("CAP_") -> {
                                    val cls = k.removePrefix("CAP_")
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(capacity = v.toIntOrNull() ?: 45)
                                }
                                k.startsWith("SEC_") -> {
                                    val cls = k.removePrefix("SEC_")
                                    val secs = v.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    if (secs.isNotEmpty()) configs[cls] = existing.copy(sections = secs)
                                }
                                k.startsWith("SHIFT_") -> {
                                    val cls = k.removePrefix("SHIFT_")
                                    val existing = configs[cls] ?: ClassConfig(cls)
                                    configs[cls] = existing.copy(shift = v)
                                }
                                k == "RESULT_PUBLISHED" -> published = v.toBoolean()
                                k == "SMS_GATEWAY_URL" -> smsGateway = v
                                k == "RESULT_BASE_URL" -> resultBase = v
                                k == "DARK_THEME" -> {
                                    themeMode = when (v.uppercase()) {
                                        "SYSTEM" -> AppThemeMode.SYSTEM
                                        "TRUE", "DARK" -> AppThemeMode.DARK
                                        "FALSE", "LIGHT" -> AppThemeMode.LIGHT
                                        else -> AppThemeMode.SYSTEM
                                    }
                                    dark = themeMode == AppThemeMode.DARK
                                }
                            }
                        }
                        cur.copy(
                            enabledClasses = classes,
                            classConfigs = configs,
                            monthlyFeePerClass = fees,
                            admissionFeePerClass = admFees,
                            examFeePerClass = exFees,
                            customPermissions = perms,
                            isResultPublished = published,
                            smsGatewayUrl = smsGateway,
                            publicResultBaseUrl = resultBase,
                            themeMode = themeMode,
                            isDarkTheme = dark
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.syncQueueFlow.collect { queue ->
                _uiState.update { it.copy(syncQueue = queue) }
            }
        }
    }

    fun attachSignedInStaff(staff: UserEntity, firebaseUid: String = "") {
        val role = RoleManager.fromRoleConstant(staff.roleCode)
        val allowed = RoleManager.allowedTabsFor(role)
        val alreadyAttached = attachedUserEmail.equals(staff.email, ignoreCase = true) && _uiState.value.isLoggedIn
        attachedUserEmail = staff.email
        _uiState.update { cur ->
            cur.copy(
                isLoggedIn = true,
                currentRole = role,
                activeUserId = staff.userId,
                activeUserName = staff.fullNameBn,
                activeUserEmail = staff.email,
                currentTab = if (alreadyAttached && cur.currentTab in allowed) cur.currentTab else (allowed.firstOrNull() ?: MainTab.DASHBOARD),
                activeSubScreen = if (alreadyAttached) cur.activeSubScreen else SubScreen.NONE,
                snackbarMessage = if (alreadyAttached) cur.snackbarMessage else "স্বাগতম ${staff.fullNameBn} (${role.titleBn})"
            )
        }
        if (!syncStarted) {
            syncStarted = true
            val seed = _uiState.value
            viewModelScope.launch {
                if (role == UserRole.SUPER_ADMIN || role == UserRole.PRINCIPAL) {
                    val seededUsers = seed.cachedUsers.ifEmpty {
                        runCatching { repository.usersFlow.first() }.getOrDefault(emptyList())
                    }
                    remoteDataSource.ensureCloudBaselineIfEmpty(
                        school = seed.schoolProfile,
                        users = seededUsers,
                        resultPublished = seed.isResultPublished
                    )
                }
                remoteDataSource.startRealtimeSync(role = role, uid = firebaseUid) { snapshot ->
                    viewModelScope.launch {
                        repository.applyRemoteSnapshot(snapshot)
                    }
                }
            }
        }
    }

    fun detachSyncListeners() {
        syncStarted = false
        attachedUserEmail = null
        remoteDataSource.stopListening()
    }

    override fun onCleared() {
        detachSyncListeners()
        super.onCleared()
    }

    private fun createInitialState(): SchoolUiState {
        val classMap = linkedMapOf(
            "প্লে গ্রুপ" to true, "নার্সারি" to true, "কেজি" to true,
            "প্রথম শ্রেণি" to true, "দ্বিতীয় শ্রেণি" to true, "তৃতীয় শ্রেণি" to true,
            "চতুর্থ শ্রেণি" to true, "পঞ্চম শ্রেণি" to true, "ষষ্ঠ শ্রেণি" to true,
            "সপ্তম শ্রেণি" to true, "অষ্টম শ্রেণি" to true, "নবম শ্রেণি" to true, "দশম শ্রেণি" to true
        )

        val defaultFees = linkedMapOf(
            "প্লে গ্রুপ" to 500, "নার্সারি" to 550, "কেজি" to 550,
            "প্রথম শ্রেণি" to 600, "দ্বিতীয় শ্রেণি" to 600, "তৃতীয় শ্রেণি" to 650,
            "চতুর্থ শ্রেণি" to 700, "পঞ্চম শ্রেণি" to 800, "ষষ্ঠ শ্রেণি" to 900,
            "সপ্তম শ্রেণি" to 950, "অষ্টম শ্রেণি" to 1000, "নবম শ্রেণি" to 1100, "দশম শ্রেণি" to 1200
        )
        val defaultAdmFees = linkedMapOf(
            "প্লে গ্রুপ" to 2000, "নার্সারি" to 2000, "কেজি" to 2100,
            "প্রথম শ্রেণি" to 2200, "দ্বিতীয় শ্রেণি" to 2200, "তৃতীয় শ্রেণি" to 2500,
            "চতুর্থ শ্রেণি" to 2500, "পঞ্চম শ্রেণি" to 2800, "ষষ্ঠ শ্রেণি" to 3000,
            "সপ্তম শ্রেণি" to 3200, "অষ্টম শ্রেণি" to 3500, "নবম শ্রেণি" to 3800, "দশম শ্রেণি" to 4000
        )
        val defaultExamFees = linkedMapOf(
            "প্লে গ্রুপ" to 300, "নার্সারি" to 300, "কেজি" to 350,
            "প্রথম শ্রেণি" to 350, "দ্বিতীয় শ্রেণি" to 350, "তৃতীয় শ্রেণি" to 400,
            "চতুর্থ শ্রেণি" to 400, "পঞ্চম শ্রেণি" to 500, "ষষ্ঠ শ্রেণি" to 550,
            "সপ্তম শ্রেণি" to 600, "অষ্টম শ্রেণি" to 650, "নবম শ্রেণি" to 700, "দশম শ্রেণি" to 800
        )
        val defaultConfigs = classMap.mapValues { (cls, enabled) ->
            ClassConfig(
                className = cls,
                enabled = enabled,
                sections = listOf("ক", "খ", "গ"),
                capacity = 45,
                shift = "প্রভাতি",
                monthlyFee = defaultFees[cls] ?: 700,
                admissionFee = defaultAdmFees[cls] ?: 2500,
                examFee = defaultExamFees[cls] ?: 400
            )
        }

        val permissionsMap = linkedMapOf(
            RbacPermission.MANAGE_ADMISSIONS.labelBn to true,
            RbacPermission.TAKE_STUDENT_ATTENDANCE.labelBn to true,
            RbacPermission.COLLECT_FEES.labelBn to false,
            RbacPermission.ENTER_MARKS.labelBn to true,
            RbacPermission.ISSUE_CERTIFICATES.labelBn to true,
            RbacPermission.SEND_NOTICES_SMS.labelBn to true
        )

        return SchoolUiState(
            isLoggedIn = false,
            currentRole = UserRole.SUPER_ADMIN,
            activeUserName = "",
            activeUserEmail = "",
            students = emptyList(),
            selectedStudentId = null,
            liveAttendanceLogs = emptyList(),
            allAttendanceRecords = emptyList(),
            studentAttendanceMap = emptyMap(),
            teachers = emptyList(),
            routineSlots = emptyList(),
            exams = emptyList(),
            receipts = emptyList(),
            latestReceipt = null,
            marksRows = emptyList(),
            questions = emptyList(),
            certificates = emptyList(),
            notices = emptyList(),
            smsLogs = emptyList(),
            syncQueue = emptyList(),
            enabledClasses = classMap,
            classConfigs = defaultConfigs,
            monthlyFeePerClass = defaultFees,
            admissionFeePerClass = defaultAdmFees,
            examFeePerClass = defaultExamFees,
            customPermissions = permissionsMap
        )
    }

    fun toggleDarkTheme(systemDark: Boolean = false) {
        val currentEffectiveDark = _uiState.value.themeMode.resolveDark(systemDark)
        val nextMode = if (currentEffectiveDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        setThemeMode(nextMode)
    }

    fun setThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(themeMode = mode, isDarkTheme = mode == AppThemeMode.DARK) }
        viewModelScope.launch { repository.saveSetting("DARK_THEME", mode.name) }
    }

    fun selectTab(tab: MainTab) {
        val allowed = RoleManager.allowedTabsFor(_uiState.value.currentRole)
        if (tab in allowed) {
            _uiState.update { it.copy(currentTab = tab, activeSubScreen = SubScreen.NONE) }
        }
    }

    fun openSubScreen(screen: SubScreen, studentId: String? = null) {
        val state = _uiState.value
        if (!RoleManager.canOpenSubScreen(state.currentRole, screen, state.customPermissions)) {
            showMessage("এই মডিউলে প্রবেশের অনুমতি আপনার রোলের জন্য নির্ধারিত নয়")
            return
        }
        _uiState.update {
            it.copy(
                activeSubScreen = screen,
                selectedStudentId = studentId ?: it.selectedStudentId
            )
        }
    }

    fun closeSubScreen() {
        _uiState.update { it.copy(activeSubScreen = SubScreen.NONE) }
    }

    fun toggleOfflineMode() {
        _uiState.update {
            val nextOffline = !it.isOffline
            it.copy(
                isOffline = nextOffline,
                snackbarMessage = if (nextOffline) "অফলাইন মোড চালু — লোকাল Room ডাটাবেজে ড্রাফট সংরক্ষিত হবে" else "অনলাইন সংযোগ পুনঃস্থাপিত"
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun selectStudent(studentId: String) {
        _uiState.update { it.copy(selectedStudentId = studentId, activeSubScreen = SubScreen.STUDENT_PROFILE) }
    }

    fun updateStudentPhoto(studentId: String, uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                SchoolMediaHelper.saveAvatarFromUri(getApplication(), uri, studentId)
            }
            if (path != null) {
                repository.updateStudentPhoto(studentId, path)
                showMessage("শিক্ষার্থীর ছবি সফলভাবে সংরক্ষিত হয়েছে")
            } else {
                showMessage("ছবি সংরক্ষণ করা যায়নি")
            }
        }
    }

    private fun nextStudentNumber(students: List<StudentRecord>, prefix: String? = null): Int {
        val maxExisting = students
            .filter { prefix == null || it.id.startsWith(prefix) }
            .mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }
            .maxOrNull() ?: 0
        return maxExisting + 1
    }

    fun submitAdmission(
        className: String,
        section: String,
        shift: String,
        nameBn: String,
        roll: Int,
        dob: String,
        gender: String,
        bloodGroup: String,
        address: String,
        birthRegNo: String,
        birthRegPin: String = "",
        fatherName: String,
        motherName: String,
        guardianName: String,
        guardianMobile: String,
        occupation: String,
        relation: String,
        photoPath: String? = null,
        birthCertPhotoPath: String? = null,
        isOnlineApplication: Boolean = false
    ): Pair<StudentRecord, FeeReceipt> {
        val state = _uiState.value
        val nextNum = nextStudentNumber(state.students)
        val generatedId = when {
            isOnlineApplication -> "APP-2026-${nextNum.toString().padStart(3, '0')}"
            state.isOffline -> "OFF-DRAFT-${nextNum.toString().padStart(3, '0')}"
            else -> "SHK-2026-${nextNum.toString().padStart(3, '0')}"
        }
        val abedonNo = "ADM-2026-${(10 + state.students.size).toString().padStart(5, '0')}"
        val abedonPin = ((100000..999999).random()).toString()
        val classFee = state.monthlyFeePerClass[className] ?: 700
        val admFee = state.admissionFeePerClass[className] ?: 2500

        val newStudent = StudentRecord(
            id = generatedId,
            registrationNo = "REG-2601${nextNum.toString().padStart(2, '0')}",
            abedonNumber = abedonNo,
            abedonPin = abedonPin,
            nameBn = nameBn.trim().ifBlank { "শিক্ষার্থী" },
            roll = roll,
            className = className,
            section = section,
            shift = shift,
            academicYear = state.schoolProfile.academicYear,
            dob = dob.trim(),
            gender = gender,
            bloodGroup = bloodGroup,
            address = address.trim(),
            birthRegNo = birthRegNo.trim(),
            birthRegPin = birthRegPin.trim(),
            fatherName = fatherName.trim(),
            motherName = motherName.trim(),
            guardianName = guardianName.trim().ifBlank { fatherName.trim() },
            guardianMobile = guardianMobile.trim(),
            guardianOccupation = occupation.trim(),
            guardianRelation = relation.trim(),
            attendancePercent = 100,
            monthlyFee = classFee,
            paidThisMonth = if (isOnlineApplication) 0 else classFee,
            totalDue = if (isOnlineApplication) admFee else 0,
            status = when {
                isOnlineApplication -> "অনলাইন আবেদন"
                state.isOffline -> "অফলাইন ড্রাফট"
                else -> "সক্রিয়"
            },
            admissionDateBn = SchoolDateUtil.todayBnSlash(),
            photoPath = photoPath,
            birthCertPhotoPath = birthCertPhotoPath
        )
        val nextReceiptNum = (state.receipts.mapNotNull { it.receiptNo.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 1000) + 1
        val newReceipt = FeeReceipt(
            receiptNo = "RCP-2026-$nextReceiptNum",
            studentId = newStudent.id,
            studentName = newStudent.nameBn,
            roll = newStudent.roll,
            className = "${newStudent.className} (${newStudent.section})",
            monthsBn = "ভর্তি ও প্রথম মাস",
            feeType = "ভর্তি ফি",
            totalFee = admFee,
            paidAmount = if (isOnlineApplication) 0 else admFee,
            remainingDue = if (isOnlineApplication) admFee else 0,
            method = PaymentMethod.CASH,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
            remarks = if (isOnlineApplication) "অনলাইন আবেদন ($abedonNo)" else "নতুন ভর্তি সম্পন্ন"
        )
        viewModelScope.launch {
            repository.saveStudent(newStudent, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertStudent(newStudent)
            }
            if (!isOnlineApplication) {
                repository.saveFeePayment(
                    studentId = newStudent.id,
                    paidThisMonth = newStudent.paidThisMonth,
                    totalDue = newStudent.totalDue,
                    advanceBalance = 0,
                    waiverAmount = 0,
                    receipt = newReceipt,
                    isOffline = state.isOffline
                )
                if (!state.isOffline) {
                    remoteDataSource.upsertFeeReceipt(newReceipt)
                }
            }
        }
        _uiState.update { cur ->
            cur.copy(
                latestReceipt = newReceipt,
                selectedStudentId = newStudent.id,
                studentAttendanceMap = cur.studentAttendanceMap + (newStudent.id to AttendanceStatus.PRESENT)
            )
        }
        return newStudent to newReceipt
    }

    fun approveOnlineApplication(studentId: String) {
        val state = _uiState.value
        val student = state.students.find { it.id == studentId } ?: return
        val officialNum = nextStudentNumber(state.students, prefix = "SHK-")
        val newId = "SHK-2026-${officialNum.toString().padStart(3, '0')}"
        val admFee = state.admissionFeePerClass[student.className] ?: 2500
        val approved = student.copy(
            id = newId,
            status = "সক্রিয়",
            paidThisMonth = student.monthlyFee,
            totalDue = 0
        )
        val nextReceiptNum = (state.receipts.mapNotNull { it.receiptNo.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 1000) + 1
        val receipt = FeeReceipt(
            receiptNo = "RCP-2026-$nextReceiptNum",
            studentId = newId,
            studentName = approved.nameBn,
            roll = approved.roll,
            className = "${approved.className} (${approved.section})",
            monthsBn = "অনলাইন ভর্তি অনুমোদন",
            feeType = "ভর্তি ফি",
            totalFee = admFee,
            paidAmount = admFee,
            remainingDue = 0,
            method = PaymentMethod.BKASH,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
            remarks = "অনলাইন আবেদন অনুমোদিত"
        )
        viewModelScope.launch {
            repository.changeStudentId(student.id, approved)
            repository.saveFeePayment(approved.id, approved.paidThisMonth, approved.totalDue, 0, 0, receipt, false)
            if (!state.isOffline) {
                remoteDataSource.deleteStudent(student.id)
                remoteDataSource.upsertStudent(approved)
                remoteDataSource.upsertFeeReceipt(receipt)
            }
        }
        _uiState.update { it.copy(selectedStudentId = newId, latestReceipt = receipt, snackbarMessage = "${approved.nameBn} অনুমোদিত • নতুন আইডি: $newId") }
    }

    fun rejectOnlineApplication(studentId: String) {
        val state = _uiState.value
        val student = state.students.find { it.id == studentId } ?: return
        val rejected = student.copy(status = "প্রত্যাখ্যাত")
        viewModelScope.launch {
            repository.saveStudent(rejected, state.isOffline)
            if (!state.isOffline) remoteDataSource.upsertStudent(rejected)
        }
        showMessage("${student.nameBn}-এর অনলাইন আবেদন প্রত্যাখ্যান করা হয়েছে")
    }

    fun updateStudentDetails(updated: StudentRecord) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveStudent(updated, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertStudent(updated)
            }
        }
        showMessage("${updated.nameBn}-এর তথ্য হালনাগাদ হয়েছে")
    }

    fun deleteStudent(studentId: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.deleteStudent(studentId)
            if (!state.isOffline) {
                remoteDataSource.deleteStudent(studentId)
            }
        }
        _uiState.update {
            it.copy(
                activeSubScreen = SubScreen.NONE,
                selectedStudentId = it.students.firstOrNull { s -> s.id != studentId }?.id,
                snackbarMessage = "শিক্ষার্থী ($studentId) তালিকা থেকে মুছে ফেলা হয়েছে"
            )
        }
    }

    fun renameStudentId(oldId: String, newId: String) {
        val clean = newId.trim().uppercase()
        if (clean.isBlank() || clean == oldId) return
        val state = _uiState.value
        if (state.students.any { it.id.equals(clean, ignoreCase = true) }) {
            showMessage("এই আইডি ($clean) ইতোমধ্যে অন্য শিক্ষার্থীর জন্য ব্যবহৃত হচ্ছে")
            return
        }
        val existing = state.students.find { it.id == oldId } ?: return
        val updated = existing.copy(id = clean)
        viewModelScope.launch {
            repository.changeStudentId(oldId, updated)
            if (!state.isOffline) {
                remoteDataSource.deleteStudent(oldId)
                remoteDataSource.upsertStudent(updated)
            }
        }
        _uiState.update { it.copy(selectedStudentId = clean, snackbarMessage = "আইডি পরিবর্তিত হয়েছে: $clean") }
    }

    fun selectAttendanceDate(dateKey: String, dateLabelBn: String) {
        selectedDateFlow.value = dateKey
        _uiState.update {
            it.copy(
                selectedAttendanceDateKey = dateKey,
                selectedAttendanceDateLabel = dateLabelBn
            )
        }
    }

    fun setStudentAttendance(studentId: String, status: AttendanceStatus) {
        _uiState.update { cur ->
            cur.copy(studentAttendanceMap = cur.studentAttendanceMap + (studentId to status))
        }
    }

    fun markAllAttendance(studentIds: List<String>, status: AttendanceStatus) {
        _uiState.update { cur ->
            val updated = cur.studentAttendanceMap.toMutableMap()
            studentIds.forEach { updated[it] = status }
            cur.copy(
                studentAttendanceMap = updated,
                snackbarMessage = "সকল শিক্ষার্থী '${status.labelBn}' চিহ্নিত করা হয়েছে"
            )
        }
    }

    fun saveAttendanceWithMessage() {
        val state = _uiState.value
        val dateKey = state.selectedAttendanceDateKey
        val absentCount = state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT }
        val timeLabel = SchoolDateUtil.currentTimeBn()
        val recordsToSync = state.studentAttendanceMap.map { (id, status) ->
            com.example.data.local.AttendanceRecordEntity(
                recordKey = "${dateKey}_$id",
                studentId = id,
                dateKey = dateKey,
                status = status.name,
                timeIn = if (status == AttendanceStatus.ABSENT) "—" else timeLabel
            )
        }
        viewModelScope.launch {
            repository.saveAttendanceBatch(dateKey, state.studentAttendanceMap, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertAttendanceBatch(recordsToSync)
            }
        }
        val suffix = if (state.isOffline) " (Room অফলাইন কিউতে সংরক্ষিত)" else " (Room ও ক্লাউডে সংরক্ষিত)"
        _uiState.update {
            it.copy(snackbarMessage = "হাজিরা সংরক্ষিত হয়েছে$suffix • অনুপস্থিত: ${absentCount.toBn()} জন")
        }
    }

    fun updateTeacherAttendance(teacherId: String, status: AttendanceStatus) {
        val state = _uiState.value
        val teacher = state.teachers.find { it.id == teacherId } ?: return
        val now = SchoolDateUtil.currentTimeBn()
        val newIn = if (status == AttendanceStatus.ABSENT) "—" else if (teacher.timeInToday == "—") now else teacher.timeInToday
        val newOut = if (status == AttendanceStatus.ABSENT) "—" else teacher.timeOutToday
        val updated = teacher.copy(todayStatus = status, timeInToday = newIn, timeOutToday = newOut)
        viewModelScope.launch {
            repository.updateTeacherAttendance(teacherId, status, newIn, newOut)
            if (!state.isOffline) {
                remoteDataSource.upsertTeacher(updated)
            }
        }
        showMessage("${teacher.nameBn} — ${status.labelBn} হিসেবে হালনাগাদ হয়েছে")
    }

    fun markTeacherCheckOut(teacherId: String) {
        val state = _uiState.value
        val teacher = state.teachers.find { it.id == teacherId } ?: return
        val now = SchoolDateUtil.currentTimeBn()
        val updated = teacher.copy(timeOutToday = now)
        viewModelScope.launch {
            repository.updateTeacherAttendance(teacherId, teacher.todayStatus, teacher.timeInToday, now)
            if (!state.isOffline) {
                remoteDataSource.upsertTeacher(updated)
            }
        }
        showMessage("${teacher.nameBn}-এর প্রস্থান ($now) রেকর্ড হয়েছে")
    }

    fun toggleTeacherActive(teacherId: String) {
        val state = _uiState.value
        val teacher = state.teachers.find { it.id == teacherId } ?: return
        val next = !teacher.accountActive
        val updatedTeacher = teacher.copy(accountActive = next)
        viewModelScope.launch {
            repository.toggleTeacherActive(teacherId, next)
            if (teacher.email.isNotBlank()) {
                repository.setUserActiveByEmail(teacher.email, next)
                val user = repository.findUserByEmail(teacher.email)
                if (user != null && !state.isOffline) {
                    remoteDataSource.upsertAuthorizedStaff(user.copy(isActive = next))
                }
            }
            if (!state.isOffline) {
                remoteDataSource.upsertTeacher(updatedTeacher)
            }
        }
        showMessage("${teacher.nameBn}-এর অ্যাকাউন্ট ${if (next) "সক্রিয়" else "নিষ্ক্রিয়"} করা হয়েছে")
    }

    fun updateTeacher(updated: TeacherRecord) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveTeacher(updated)
            if (!state.isOffline) remoteDataSource.upsertTeacher(updated)
        }
        showMessage("${updated.nameBn}-এর তথ্য হালনাগাদ হয়েছে")
    }

    fun updateTeacherPhoto(teacherId: String, uri: Uri) {
        val state = _uiState.value
        val existing = state.teachers.find { it.id == teacherId } ?: return
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                SchoolMediaHelper.saveAvatarFromUri(getApplication(), uri, teacherId)
            }
            if (path != null) {
                repository.saveTeacher(existing.copy(photoPath = path))
                showMessage("শিক্ষকের ছবি সংরক্ষিত হয়েছে")
            }
        }
    }

    fun payTeacherSalary(teacherId: String) {
        val state = _uiState.value
        val teacher = state.teachers.find { it.id == teacherId } ?: return
        val updated = teacher.copy(salaryStatus = "পরিশোধিত")
        viewModelScope.launch {
            repository.payTeacherSalary(teacherId, "পরিশোধিত")
            if (!state.isOffline) remoteDataSource.upsertTeacher(updated)
        }
        showMessage("${teacher.nameBn}-এর বেতন (৳${teacher.salaryAmount.toBn()}) পরিশোধিত চিহ্নিত হয়েছে")
    }

    fun deleteTeacher(teacherId: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.deleteTeacher(teacherId)
            if (!state.isOffline) remoteDataSource.deleteTeacher(teacherId)
        }
        showMessage("শিক্ষক তালিকা থেকে মুছে ফেলা হয়েছে")
    }

    fun recordManualPayment(
        studentId: String,
        monthsBn: String,
        feeType: String,
        totalFee: Int,
        paidAmount: Int,
        waiverAmount: Int = 0,
        transactionId: String = "",
        method: PaymentMethod,
        remarks: String
    ): FeeReceipt? {
        val state = _uiState.value
        val student = state.students.find { it.id == studentId } ?: return null
        val effectiveNeed = (totalFee - waiverAmount).coerceAtLeast(0)
        // FIFO oldest due clearance + advance balance tracking
        val totalLiability = (student.totalDue + effectiveNeed).coerceAtLeast(effectiveNeed)
        val totalApplied = paidAmount + student.advanceBalance
        val newDue = (totalLiability - totalApplied).coerceAtLeast(0)
        val newAdvance = (totalApplied - totalLiability).coerceAtLeast(0)
        val receiptRemaining = (effectiveNeed - paidAmount).coerceAtLeast(0)

        val nextReceiptNum = (state.receipts.mapNotNull { it.receiptNo.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 1000) + 1
        val receipt = FeeReceipt(
            receiptNo = "RCP-2026-$nextReceiptNum",
            studentId = student.id,
            studentName = student.nameBn,
            roll = student.roll,
            className = "${student.className} (${student.section})",
            monthsBn = monthsBn,
            feeType = feeType,
            totalFee = totalFee,
            paidAmount = paidAmount,
            remainingDue = receiptRemaining,
            waiverAmount = waiverAmount,
            transactionId = transactionId.trim(),
            method = method,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
            remarks = remarks.ifBlank {
                when {
                    newAdvance > 0 -> "অগ্রিম জমা: ৳${newAdvance.toBn()}"
                    receiptRemaining > 0 -> "আংশিক আদায়"
                    else -> "পূর্ণ পরিশোধিত"
                }
            }
        )
        val newPaid = student.paidThisMonth + paidAmount
        val newWaiverTotal = student.waiverAmount + waiverAmount
        val updatedStudent = student.copy(
            paidThisMonth = newPaid,
            totalDue = newDue,
            advanceBalance = newAdvance,
            waiverAmount = newWaiverTotal
        )
        viewModelScope.launch {
            repository.saveFeePayment(studentId, newPaid, newDue, newAdvance, newWaiverTotal, receipt, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertStudent(updatedStudent)
                remoteDataSource.upsertFeeReceipt(receipt)
            }
        }
        _uiState.update { cur ->
            cur.copy(
                latestReceipt = receipt,
                snackbarMessage = "রসিদ ${receipt.receiptNo} সংরক্ষিত • আদায়: ৳${paidAmount.toBn()}"
            )
        }
        return receipt
    }

    fun updateMark(
        studentId: String,
        marks: Int,
        examName: String = "",
        subjectName: String = ""
    ) {
        val currentState = _uiState.value
        val student = currentState.students.find { it.id == studentId }
        val existingIdx = currentState.marksRows.indexOfFirst {
            it.studentId == studentId && it.examName == examName && it.subjectName == subjectName
        }
        val updatedRows = currentState.marksRows.toMutableList()
        if (existingIdx >= 0) {
            val existing = updatedRows[existingIdx]
            updatedRows[existingIdx] = existing.copy(
                obtainedMarks = marks.coerceIn(0, existing.fullMarks),
                isDraft = true
            )
        } else if (student != null) {
            updatedRows.add(
                MarkEntryRow(
                    studentId = student.id,
                    nameBn = student.nameBn,
                    roll = student.roll,
                    examName = examName,
                    subjectName = subjectName,
                    fullMarks = 100,
                    obtainedMarks = marks.coerceIn(0, 100),
                    isDraft = true
                )
            )
        }
        _uiState.update { it.copy(marksRows = updatedRows) }
    }

    fun saveMarksDraft() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveAllMarks(state.marksRows, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertMarks(state.marksRows, state.isResultPublished)
            }
        }
        _uiState.update { it.copy(snackbarMessage = "নম্বর ড্রাফট Room ডাটাবেজে সংরক্ষিত হয়েছে") }
    }

    fun submitMarks() {
        val state = _uiState.value
        val finalized = state.marksRows.map { it.copy(isDraft = false) }
        viewModelScope.launch {
            repository.saveAllMarks(finalized, state.isOffline)
            if (!state.isOffline) {
                remoteDataSource.upsertMarks(finalized, state.isResultPublished)
            }
        }
        _uiState.update {
            it.copy(
                marksRows = finalized,
                snackbarMessage = "সকল বিষয়ের নম্বর চূড়ান্তভাবে সংরক্ষিত ও জমা হয়েছে"
            )
        }
    }

    fun createExam(name: String, type: String, academicYear: String, className: String, dateBn: String) {
        if (name.isBlank()) {
            showMessage("পরীক্ষার নাম লিখুন")
            return
        }
        val state = _uiState.value
        val id = "EXM-${System.currentTimeMillis() % 100000}"
        val baseUrl = state.publicResultBaseUrl.trim().trimEnd('/')
        val link = if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
            "$baseUrl?exam=$id"
        } else {
            "schoolmanage://result?eiin=${state.schoolProfile.eiin}&year=$academicYear&exam=$id"
        }
        val exam = ExamRecord(
            id = id,
            examName = name.trim(),
            examType = type,
            academicYear = academicYear,
            className = className,
            examDateBn = dateBn.ifBlank { SchoolDateUtil.todayBnSlash() },
            status = "DRAFT",
            resultLink = link,
            linkActive = true
        )
        viewModelScope.launch {
            repository.saveExam(exam)
            if (!state.isOffline) remoteDataSource.upsertExam(exam)
        }
        showMessage("নতুন পরীক্ষা '${exam.examName}' সংরক্ষিত হয়েছে")
    }

    fun togglePublishResult(examId: String? = null) {
        val state = _uiState.value
        if (!RoleManager.hasPermission(state.currentRole, RbacPermission.PUBLISH_RESULTS, state.customPermissions)) {
            showMessage("ফলাফল প্রকাশের অনুমতি শুধুমাত্র অ্যাডমিন বা প্রধান শিক্ষকের")
            return
        }
        val targetExam = if (examId != null) state.exams.find { it.id == examId } else state.exams.firstOrNull()
        if (targetExam != null) {
            val nextStatus = if (targetExam.isPublished) "DRAFT" else "PUBLISHED"
            val baseUrl = state.publicResultBaseUrl.trim().trimEnd('/')
            val fallbackLink = if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
                "$baseUrl?exam=${targetExam.id}"
            } else {
                "schoolmanage://result?eiin=${state.schoolProfile.eiin}&year=${targetExam.academicYear}&exam=${targetExam.id}"
            }
            val shareLink = targetExam.resultLink.ifBlank { fallbackLink }
            val updated = targetExam.copy(
                status = nextStatus,
                resultLink = shareLink
            )
            val anyPublished = state.exams.map { if (it.id == targetExam.id) updated else it }.any { it.isPublished }
            val activeStudentCount = state.students.count { it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত" }
            viewModelScope.launch {
                repository.saveExam(updated)
                repository.saveSetting("RESULT_PUBLISHED", anyPublished.toString())
                if (nextStatus == "PUBLISHED" && activeStudentCount > 0) {
                    val autoSms = SmsLogItem(
                        id = "SMS-${System.currentTimeMillis() % 100000}",
                        templateBn = "ফলাফল প্রকাশ (অটো SMS)",
                        recipientBn = "${targetExam.className.ifBlank { "সকল শ্রেণি" }} অভিভাবক",
                        messageBody = "${state.schoolProfile.nameBn}: ${targetExam.examName}-এর ফলাফল প্রকাশিত হয়েছে। রেজাল্ট লিংক: $shareLink",
                        count = activeStudentCount,
                        statusBn = "স্বয়ংক্রিয় প্রেরণ প্রস্তুত",
                        timeBn = SchoolDateUtil.currentTimeBn()
                    )
                    repository.saveSmsLog(autoSms)
                }
                if (!state.isOffline) {
                    remoteDataSource.upsertExam(updated)
                    remoteDataSource.upsertSetting("RESULT_PUBLISHED", anyPublished.toString())
                    remoteDataSource.upsertSchool(state.schoolProfile, anyPublished)
                    remoteDataSource.upsertMarks(state.marksRows, anyPublished)
                }
            }
            _uiState.update {
                it.copy(
                    isResultPublished = anyPublished,
                    snackbarMessage = if (nextStatus == "PUBLISHED") {
                        "${targetExam.examName} প্রকাশিত ও লাইভ! (${activeStudentCount.toBn()} অভিভাবকের জন্য অটো SMS লিংক প্রস্তুত)"
                    } else {
                        "${targetExam.examName} প্রকাশ স্থগিত করা হয়েছে"
                    }
                )
            }
        } else {
            val next = !state.isResultPublished
            viewModelScope.launch {
                repository.saveSetting("RESULT_PUBLISHED", next.toString())
                if (!state.isOffline) {
                    remoteDataSource.upsertSetting("RESULT_PUBLISHED", next.toString())
                    remoteDataSource.upsertSchool(state.schoolProfile, next)
                    remoteDataSource.upsertMarks(state.marksRows, next)
                }
            }
            _uiState.update { cur ->
                cur.copy(
                    isResultPublished = next,
                    snackbarMessage = if (next) "ফলাফল আনুষ্ঠানিকভাবে প্রকাশিত হয়েছে!" else "ফলাফল প্রকাশ স্থগিত করা হয়েছে"
                )
            }
        }
    }

    fun toggleExamLinkActive(examId: String) {
        val state = _uiState.value
        val exam = state.exams.find { it.id == examId } ?: return
        val updated = exam.copy(linkActive = !exam.linkActive)
        viewModelScope.launch {
            repository.saveExam(updated)
            if (!state.isOffline) remoteDataSource.upsertExam(updated)
        }
        showMessage("${exam.examName} রেজাল্ট লিংক ${if (updated.linkActive) "চালু" else "বন্ধ"} করা হয়েছে")
    }

    fun addQuestion(
        type: QuestionType,
        prompt: String,
        answer: String,
        marks: Int,
        boardRef: String,
        subjectBn: String = "",
        className: String = "",
        boardName: String = "",
        yearBn: String = "২০২৬",
        optionA: String = "",
        optionB: String = "",
        optionC: String = "",
        optionD: String = ""
    ) {
        if (prompt.isBlank()) return
        val state = _uiState.value
        val q = QuestionItem(
            id = "Q-${System.currentTimeMillis() % 100000}",
            type = type,
            promptBn = prompt,
            answerBn = answer.trim(),
            marks = marks.coerceAtLeast(1),
            boardRef = boardRef.ifBlank { listOf(boardName, yearBn).filter { it.isNotBlank() }.joinToString(" ") },
            subjectBn = subjectBn,
            className = className,
            boardName = boardName,
            yearBn = yearBn,
            optionA = optionA,
            optionB = optionB,
            optionC = optionC,
            optionD = optionD,
            sortOrder = state.questions.size
        )
        viewModelScope.launch {
            repository.saveQuestion(q, state.questions.size)
            if (!state.isOffline) {
                remoteDataSource.upsertQuestion(q, state.questions.size)
            }
        }
        showMessage("প্রশ্নপত্র তালিকায় নতুন প্রশ্ন যোগ ও সংরক্ষণ হয়েছে")
    }

    fun updateQuestion(item: QuestionItem) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveQuestion(item, item.sortOrder)
            if (!state.isOffline) remoteDataSource.upsertQuestion(item, item.sortOrder)
        }
        showMessage("প্রশ্ন হালনাগাদ হয়েছে")
    }

    fun duplicateQuestion(id: String) {
        val state = _uiState.value
        val src = state.questions.find { it.id == id } ?: return
        val copyItem = src.copy(
            id = "Q-${System.currentTimeMillis() % 100000}",
            sortOrder = state.questions.size
        )
        viewModelScope.launch {
            repository.saveQuestion(copyItem, state.questions.size)
            if (!state.isOffline) remoteDataSource.upsertQuestion(copyItem, state.questions.size)
        }
        showMessage("প্রশ্নটি ডুপ্লিকেট করা হয়েছে")
    }

    fun deleteQuestion(id: String) {
        val isOffline = _uiState.value.isOffline
        viewModelScope.launch {
            repository.deleteQuestion(id)
            if (!isOffline) remoteDataSource.deleteQuestion(id)
        }
    }

    fun moveQuestionUp(index: Int) {
        val list = _uiState.value.questions.toMutableList()
        if (index <= 0 || index >= list.size) return
        val item = list.removeAt(index)
        list.add(index - 1, item)
        viewModelScope.launch { repository.reorderQuestions(list) }
    }

    fun addRoutineSlot(dayBn: String, period: Int, timeRange: String, className: String, section: String, subject: String, teacherName: String, roomNo: String = "") {
        val state = _uiState.value
        val conflict = state.routineSlots.any { it.dayBn == dayBn && it.period == period && it.teacherName == teacherName }
        val newSlot = RoutineSlot(
            id = "R-${System.currentTimeMillis() % 100000}",
            dayBn = dayBn,
            period = period,
            timeRange = timeRange,
            className = className,
            section = section,
            subject = subject,
            teacherName = teacherName,
            roomNo = roomNo.trim(),
            hasConflict = conflict
        )
        viewModelScope.launch {
            repository.saveRoutineSlot(newSlot)
            if (!state.isOffline) remoteDataSource.upsertRoutineSlot(newSlot)
        }
        showMessage(if (conflict) "নতুন রুটিন যুক্ত (সতর্কতা: শিক্ষকের সময় সংঘর্ষ পাওয়া গেছে!)" else "নতুন ক্লাস রুটিন সংরক্ষিত হয়েছে")
    }

    fun updateRoutineSlot(slot: RoutineSlot) {
        val state = _uiState.value
        val conflict = state.routineSlots.any { it.id != slot.id && it.dayBn == slot.dayBn && it.period == slot.period && it.teacherName == slot.teacherName }
        val updated = slot.copy(hasConflict = conflict)
        viewModelScope.launch {
            repository.saveRoutineSlot(updated)
            if (!state.isOffline) remoteDataSource.upsertRoutineSlot(updated)
        }
        showMessage("ক্লাস রুটিন হালনাগাদ হয়েছে")
    }

    fun deleteRoutineSlot(slotId: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.deleteRoutineSlot(slotId)
            if (!state.isOffline) remoteDataSource.deleteRoutineSlot(slotId)
        }
        showMessage("রুটিন পিরিয়ড মুছে ফেলা হয়েছে")
    }

    fun issueCertificate(typeBn: String, studentId: String, purposeBn: String = "", issueDateBn: String = SchoolDateUtil.todayBnSlash()) {
        val state = _uiState.value
        val student = state.students.find { it.id == studentId } ?: return
        val cert = CertificateRecord(
            certNo = "CRT-2026-${(1 + state.certificates.size).toString().padStart(3, '0')}",
            typeBn = typeBn,
            studentId = student.id,
            studentName = student.nameBn,
            className = student.className,
            dateBn = issueDateBn.ifBlank { SchoolDateUtil.todayBnSlash() },
            purposeBn = purposeBn.trim()
        )
        viewModelScope.launch {
            repository.saveCertificate(cert)
            if (!state.isOffline) remoteDataSource.upsertCertificate(cert)
        }
        showMessage("$typeBn (${cert.certNo}) তৈরি ও সংরক্ষণ সম্পন্ন")
    }

    fun sendNotice(title: String, body: String, audience: String, isPinned: Boolean = false) {
        if (title.isBlank()) return
        val state = _uiState.value
        val item = NoticeItem("N-${System.currentTimeMillis() % 100000}", title, body.ifBlank { title }, audience, SchoolDateUtil.todayBnSlash(), false, isPinned = isPinned)
        viewModelScope.launch {
            repository.saveNotice(item)
            if (!state.isOffline) remoteDataSource.upsertNotice(item)
        }
        showMessage("নোটিশ '$audience'-এর কাছে প্রেরিত ও সংরক্ষিত হয়েছে")
    }

    fun updateNotice(item: NoticeItem) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveNotice(item)
            if (!state.isOffline) remoteDataSource.upsertNotice(item)
        }
        showMessage("নোটিশ হালনাগাদ হয়েছে")
    }

    fun toggleNoticePin(noticeId: String) {
        val state = _uiState.value
        val n = state.notices.find { it.id == noticeId } ?: return
        val updated = n.copy(isPinned = !n.isPinned)
        viewModelScope.launch {
            repository.saveNotice(updated)
            if (!state.isOffline) remoteDataSource.upsertNotice(updated)
        }
    }

    fun deleteNotice(noticeId: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.deleteNotice(noticeId)
            if (!state.isOffline) remoteDataSource.deleteNotice(noticeId)
        }
        showMessage("নোটিশ মুছে ফেলা হয়েছে")
    }

    fun sendSmsTemplate(
        template: String,
        recipient: String,
        count: Int,
        messageBody: String = "",
        targetPhones: List<String> = emptyList()
    ) {
        val state = _uiState.value
        val gateway = state.smsGatewayUrl.trim()
        val hasGateway = (gateway.startsWith("https://") || gateway.startsWith("http://")) && targetPhones.isNotEmpty() && !state.isOffline
        if (hasGateway && messageBody.isNotBlank()) {
            viewModelScope.launch {
                val res = SchoolSmsGateway.dispatchBulk(gateway, targetPhones, messageBody)
                val statusLabel = if (res.succeeded > 0) {
                    "গেটওয়েতে প্রেরিত (${res.succeeded.toBn()}/${res.attempted.toBn()})"
                } else {
                    "গেটওয়ে ব্যর্থ: ${res.firstError ?: "ত্রুটি"}"
                }
                val item = SmsLogItem(
                    id = "SMS-${System.currentTimeMillis() % 100000}",
                    templateBn = template,
                    recipientBn = recipient,
                    messageBody = messageBody,
                    count = res.succeeded.takeIf { it > 0 } ?: count,
                    statusBn = statusLabel,
                    timeBn = SchoolDateUtil.currentTimeBn()
                )
                repository.saveSmsLog(item)
                if (res.succeeded > 0) {
                    showMessage("SMS গেটওয়ের মাধ্যমে ${res.succeeded.toBn()} জনে পাঠানো হয়েছে")
                } else {
                    SchoolIntentActions.sendBulkSmsApp(getApplication(), targetPhones, messageBody)
                    showMessage("গেটওয়ে ব্যর্থ (${res.firstError ?: "ত্রুটি"}) — ডিভাইস SMS অ্যাপ খোলা হয়েছে")
                }
            }
        } else {
            val item = SmsLogItem("SMS-${System.currentTimeMillis() % 100000}", template, recipient, messageBody, count, "SMS অ্যাপ প্রস্তুত", SchoolDateUtil.currentTimeBn())
            viewModelScope.launch { repository.saveSmsLog(item) }
            if (targetPhones.isNotEmpty() && messageBody.isNotBlank()) {
                SchoolIntentActions.sendBulkSmsApp(getApplication(), targetPhones, messageBody)
            }
            showMessage("${count.toBn()} জন অভিভাবকের জন্য '$template' SMS প্রস্তুত")
        }
    }

    fun updateIntegrationSettings(smsGatewayUrl: String, publicResultBaseUrl: String) {
        val cleanSms = smsGatewayUrl.trim()
        val cleanResult = publicResultBaseUrl.trim()
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveSetting("SMS_GATEWAY_URL", cleanSms)
            repository.saveSetting("RESULT_BASE_URL", cleanResult)
            if (!state.isOffline) {
                remoteDataSource.upsertSetting("SMS_GATEWAY_URL", cleanSms)
                remoteDataSource.upsertSetting("RESULT_BASE_URL", cleanResult)
            }
        }
        _uiState.update {
            it.copy(
                smsGatewayUrl = cleanSms,
                publicResultBaseUrl = cleanResult,
                snackbarMessage = "SMS গেটওয়ে ও পোর্টাল লিংক সেটিংস সংরক্ষিত হয়েছে"
            )
        }
    }

    fun exportBackupToUri(uri: Uri) {
        val state = _uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val settingsMap = repository.settingsFlow.first()
                    val json = SchoolBackupEngine.exportToJson(state, settingsMap)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("ফাইলে লেখা সম্ভব হয়নি")
                }
            }
            result.onSuccess {
                showMessage("সম্পূর্ণ স্কুল ডাটা ব্যাকআপ (.json) সংরক্ষিত হয়েছে")
            }.onFailure {
                showMessage("ব্যাকআপ সংরক্ষণ ব্যর্থ: ${it.localizedMessage}")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        val state = _uiState.value
        viewModelScope.launch {
            val parsed = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("ফাইল পড়া সম্ভব হয়নি")
                    SchoolBackupEngine.importFromJson(raw).getOrThrow()
                }
            }
            parsed.onSuccess { data ->
                repository.restoreBackup(data)
                if (!state.isOffline) {
                    remoteDataSource.upsertSchool(data.schoolProfile, state.isResultPublished)
                    data.staffUsers.forEach { if (it.email.isNotBlank()) remoteDataSource.upsertAuthorizedStaff(it) }
                    data.students.forEach { remoteDataSource.upsertStudent(it) }
                    data.teachers.forEach { remoteDataSource.upsertTeacher(it) }
                    data.exams.forEach { remoteDataSource.upsertExam(it) }
                    data.receipts.forEach { remoteDataSource.upsertFeeReceipt(it) }
                    if (data.marks.isNotEmpty()) remoteDataSource.upsertMarks(data.marks, state.isResultPublished)
                    data.notices.forEach { remoteDataSource.upsertNotice(it) }
                    data.routineSlots.forEach { remoteDataSource.upsertRoutineSlot(it) }
                    data.questions.forEachIndexed { idx, q -> remoteDataSource.upsertQuestion(q, idx) }
                    if (data.attendanceRecords.isNotEmpty()) remoteDataSource.upsertAttendanceBatch(data.attendanceRecords)
                    data.certificates.forEach { remoteDataSource.upsertCertificate(it) }
                }
                showMessage("ব্যাকআপ থেকে ${data.students.size.toBn()} শিক্ষার্থী ও ${data.teachers.size.toBn()} শিক্ষক রিস্টোর হয়েছে")
            }.onFailure {
                showMessage("ব্যাকআপ রিস্টোর ব্যর্থ: ${it.localizedMessage}")
            }
        }
    }

    fun toggleClassEnabled(className: String) {
        val state = _uiState.value
        val current = state.enabledClasses[className] ?: false
        val next = !current
        viewModelScope.launch {
            repository.saveSetting("CLASS_$className", next.toString())
            if (!state.isOffline) remoteDataSource.upsertSetting("CLASS_$className", next.toString())
        }
        _uiState.update { cur ->
            val cfg = cur.classConfigs[className] ?: ClassConfig(className)
            cur.copy(
                enabledClasses = cur.enabledClasses + (className to next),
                classConfigs = cur.classConfigs + (className to cfg.copy(enabled = next))
            )
        }
    }

    fun updateClassConfig(className: String, enabled: Boolean, capacity: Int, shift: String, sections: List<String>) {
        val cleanName = className.trim()
        if (cleanName.isBlank()) return
        val state = _uiState.value
        val cleanSections = sections.map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("ক") }
        viewModelScope.launch {
            repository.saveSetting("CLASS_$cleanName", enabled.toString())
            repository.saveSetting("CAP_$cleanName", capacity.toString())
            repository.saveSetting("SHIFT_$cleanName", shift)
            repository.saveSetting("SEC_$cleanName", cleanSections.joinToString(","))
            if (!state.isOffline) {
                remoteDataSource.upsertSetting("CLASS_$cleanName", enabled.toString())
                remoteDataSource.upsertSetting("CAP_$cleanName", capacity.toString())
                remoteDataSource.upsertSetting("SHIFT_$cleanName", shift)
                remoteDataSource.upsertSetting("SEC_$cleanName", cleanSections.joinToString(","))
            }
        }
        _uiState.update { cur ->
            val existing = cur.classConfigs[cleanName] ?: ClassConfig(cleanName)
            cur.copy(
                enabledClasses = cur.enabledClasses + (cleanName to enabled),
                classConfigs = cur.classConfigs + (cleanName to existing.copy(enabled = enabled, capacity = capacity, shift = shift, sections = cleanSections)),
                snackbarMessage = "$cleanName কনফিগারেশন সংরক্ষিত হয়েছে"
            )
        }
    }

    fun togglePermission(permName: String) {
        val state = _uiState.value
        val current = state.customPermissions[permName] ?: false
        val next = !current
        viewModelScope.launch {
            repository.saveSetting("PERM_$permName", next.toString())
            if (!state.isOffline) remoteDataSource.upsertSetting("PERM_$permName", next.toString())
        }
        _uiState.update { cur ->
            cur.copy(customPermissions = cur.customPermissions + (permName to next))
        }
    }

    fun syncAllNow() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.syncAllPending()
            remoteDataSource.upsertSchool(state.schoolProfile, state.isResultPublished)
            state.cachedUsers.forEach { if (it.email.isNotBlank()) remoteDataSource.upsertAuthorizedStaff(it) }
            state.students.forEach { remoteDataSource.upsertStudent(it) }
            state.teachers.forEach { remoteDataSource.upsertTeacher(it) }
            state.exams.forEach { remoteDataSource.upsertExam(it) }
            state.receipts.forEach { remoteDataSource.upsertFeeReceipt(it) }
            remoteDataSource.upsertMarks(state.marksRows, state.isResultPublished)
            state.notices.forEach { remoteDataSource.upsertNotice(it) }
            state.routineSlots.forEach { remoteDataSource.upsertRoutineSlot(it) }
            state.questions.forEachIndexed { idx, q -> remoteDataSource.upsertQuestion(q, idx) }
            if (state.allAttendanceRecords.isNotEmpty()) {
                remoteDataSource.upsertAttendanceBatch(state.allAttendanceRecords)
            }
            state.certificates.forEach { remoteDataSource.upsertCertificate(it) }
            if (state.smsGatewayUrl.isNotBlank()) {
                remoteDataSource.upsertSetting("SMS_GATEWAY_URL", state.smsGatewayUrl)
            }
            if (state.publicResultBaseUrl.isNotBlank()) {
                remoteDataSource.upsertSetting("RESULT_BASE_URL", state.publicResultBaseUrl)
            }
        }
        _uiState.update { cur ->
            cur.copy(
                isOffline = false,
                snackbarMessage = "সকল তথ্য Room ও Firebase Firestore-এ সিঙ্ক সম্পন্ন হয়েছে"
            )
        }
    }

    fun addTeacher(
        name: String,
        subject: String,
        mobile: String,
        email: String,
        address: String = "",
        assignedClass: String,
        salary: Int,
        joiningDate: String = SchoolDateUtil.todayBnSlash(),
        photoPath: String? = null
    ) {
        if (name.isBlank()) return
        val state = _uiState.value
        val cleanEmail = email.trim().lowercase()
        val nextNum = (state.teachers.mapNotNull { it.id.substringAfterLast('-').toIntOrNull() }.maxOrNull() ?: 0) + 1
        val newTeacher = TeacherRecord(
            id = "TCH-${nextNum.toString().padStart(2, '0')}",
            nameBn = name.trim(),
            subjectBn = subject.trim(),
            mobile = mobile.trim(),
            email = cleanEmail,
            address = address.trim(),
            assignedClasses = if (assignedClass.isNotBlank()) listOf(assignedClass) else emptyList(),
            attendancePercent = 100,
            salaryAmount = salary,
            salaryStatus = "সক্রিয়",
            joiningDate = joiningDate.ifBlank { SchoolDateUtil.todayBnSlash() },
            accountActive = true,
            timeInToday = SchoolDateUtil.currentTimeBn(),
            timeOutToday = "—",
            todayStatus = AttendanceStatus.PRESENT,
            photoPath = photoPath
        )
        viewModelScope.launch {
            repository.saveTeacher(newTeacher)
            if (!state.isOffline) {
                remoteDataSource.upsertTeacher(newTeacher)
            }
            if (cleanEmail.contains("@")) {
                val staffUser = UserEntity(
                    userId = "USR-TCH-${cleanEmail.hashCode().and(0xFFFF)}",
                    schoolId = FirebaseSchoolDataSource.DEFAULT_SCHOOL_ID,
                    fullNameBn = newTeacher.nameBn,
                    designationBn = "${newTeacher.subjectBn} শিক্ষক",
                    mobile = newTeacher.mobile,
                    email = cleanEmail,
                    roleCode = RoleManager.ROLE_TEACHER,
                    isActive = true,
                    assignedClassesCsv = assignedClass,
                    passwordHash = ""
                )
                repository.upsertStaffUser(staffUser)
                if (!state.isOffline) {
                    remoteDataSource.upsertAuthorizedStaff(staffUser)
                }
            }
        }
        val msg = if (cleanEmail.contains("@")) {
            "শিক্ষক '$name' যুক্ত ও Gmail ($cleanEmail) অনুমোদিত হয়েছে"
        } else {
            "শিক্ষক '$name' যুক্ত এবং সংরক্ষিত হয়েছে"
        }
        showMessage(msg)
    }

    fun addAuthorizedStaff(fullName: String, email: String, mobile: String, role: UserRole) {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            showMessage("অনুগ্রহ করে সঠিক Gmail / ইমেইল লিখুন")
            return
        }
        val state = _uiState.value
        val staffUser = UserEntity(
            userId = "USR-${cleanEmail.hashCode().and(0xFFFF)}",
            schoolId = FirebaseSchoolDataSource.DEFAULT_SCHOOL_ID,
            fullNameBn = fullName.trim().ifBlank { cleanEmail.substringBefore("@") },
            designationBn = role.designationBn,
            mobile = mobile.trim(),
            email = cleanEmail,
            roleCode = RoleManager.roleConstantFor(role),
            isActive = true,
            assignedClassesCsv = "সকল শ্রেণি",
            passwordHash = ""
        )
        viewModelScope.launch {
            repository.upsertStaffUser(staffUser)
            if (!state.isOffline) {
                remoteDataSource.upsertAuthorizedStaff(staffUser)
            }
        }
        showMessage("${staffUser.fullNameBn} (${role.titleBn}) — $cleanEmail অনুমোদিত তালিকায় যুক্ত হয়েছে")
    }

    fun toggleStaffActive(email: String, active: Boolean) {
        val state = _uiState.value
        val user = state.cachedUsers.find { it.email.equals(email, ignoreCase = true) } ?: return
        val updated = user.copy(isActive = active)
        viewModelScope.launch {
            repository.upsertStaffUser(updated)
            if (!state.isOffline) remoteDataSource.upsertAuthorizedStaff(updated)
        }
        showMessage("${user.fullNameBn} ${if (active) "সক্রিয়" else "নিষ্ক্রিয়"} করা হয়েছে")
    }

    fun updateClassFees(className: String, monthlyFee: Int, admissionFee: Int = 2500, examFee: Int = 400) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveSetting("FEE_$className", monthlyFee.toString())
            repository.saveSetting("ADMFEE_$className", admissionFee.toString())
            repository.saveSetting("EXAMFEE_$className", examFee.toString())
            if (!state.isOffline) {
                remoteDataSource.upsertSetting("FEE_$className", monthlyFee.toString())
                remoteDataSource.upsertSetting("ADMFEE_$className", admissionFee.toString())
                remoteDataSource.upsertSetting("EXAMFEE_$className", examFee.toString())
            }
        }
        _uiState.update { cur ->
            val cfg = cur.classConfigs[className] ?: ClassConfig(className)
            cur.copy(
                monthlyFeePerClass = cur.monthlyFeePerClass + (className to monthlyFee),
                admissionFeePerClass = cur.admissionFeePerClass + (className to admissionFee),
                examFeePerClass = cur.examFeePerClass + (className to examFee),
                classConfigs = cur.classConfigs + (className to cfg.copy(monthlyFee = monthlyFee, admissionFee = admissionFee, examFee = examFee)),
                snackbarMessage = "$className ফি কাঠামো (মাসিক ৳${monthlyFee.toBn()}) সংরক্ষিত"
            )
        }
    }

    fun updateSchoolProfile(
        name: String,
        eiin: String,
        phone: String,
        address: String,
        principalName: String = _uiState.value.schoolProfile.principalName,
        institutionType: String = _uiState.value.schoolProfile.institutionType,
        academicYear: String = _uiState.value.schoolProfile.academicYear
    ) {
        val state = _uiState.value
        val updated = state.schoolProfile.copy(
            nameBn = name.trim().ifBlank { state.schoolProfile.nameBn },
            institutionType = institutionType.trim().ifBlank { state.schoolProfile.institutionType },
            eiin = eiin.trim(),
            phone = phone.trim(),
            addressBn = address.trim(),
            principalName = principalName.trim(),
            academicYear = academicYear.trim().ifBlank { state.schoolProfile.academicYear }
        )
        viewModelScope.launch {
            repository.updateSchool(updated)
            if (!state.isOffline) remoteDataSource.upsertSchool(updated, state.isResultPublished)
        }
        _uiState.update { cur ->
            cur.copy(schoolProfile = updated, snackbarMessage = "প্রতিষ্ঠানের তথ্য Room ও ক্লাউডে সংরক্ষিত হয়েছে")
        }
    }

    fun updateSchoolLogo(uri: Uri) {
        val state = _uiState.value
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                SchoolMediaHelper.saveAvatarFromUri(getApplication(), uri, "SCHOOL_LOGO")
            }
            if (path != null) {
                val updated = state.schoolProfile.copy(logoPath = path)
                repository.updateSchool(updated)
                _uiState.update { it.copy(schoolProfile = updated) }
                showMessage("বিদ্যালয়ের লোগো সংরক্ষিত হয়েছে")
            } else {
                showMessage("লোগো সংরক্ষণ করা যায়নি")
            }
        }
    }

    fun openDocumentPreview(doc: DocumentPreviewData) {
        _uiState.update { it.copy(activeDocumentPreview = doc) }
    }

    fun closeDocumentPreview() {
        _uiState.update { it.copy(activeDocumentPreview = null) }
    }

    fun exportDocumentPdf(doc: DocumentPreviewData) {
        val result = SchoolDocumentEngine.generatePdfAndShare(
            context = getApplication(),
            school = _uiState.value.schoolProfile,
            doc = doc
        )
        result.onSuccess { file ->
            showMessage("PDF তৈরি হয়েছে: ${file.name}")
        }.onFailure {
            showMessage("PDF তৈরি করতে সমস্যা হয়েছে: ${it.localizedMessage}")
        }
    }

    fun printDocumentReal(doc: DocumentPreviewData) {
        val result = SchoolDocumentEngine.printDocument(
            context = getApplication(),
            school = _uiState.value.schoolProfile,
            doc = doc
        )
        result.onFailure {
            showMessage("প্রিন্ট সেবা চালু করা যায়নি")
        }
    }

    fun downloadQrPng(title: String, url: String) {
        val result = SchoolDocumentEngine.generateQrBitmapAndShare(
            context = getApplication(),
            school = _uiState.value.schoolProfile,
            title = title,
            url = url
        )
        result.onSuccess {
            showMessage("QR কোড PNG তৈরি ও ডাউনলোডের জন্য প্রস্তুত")
        }.onFailure {
            showMessage("QR কোড ডাউনলোড করা যায়নি")
        }
    }

    fun exportOmrPdf(title: String, questionCount: Int = 100) {
        val result = SchoolDocumentEngine.generateOmrPdfAndShare(
            context = getApplication(),
            school = _uiState.value.schoolProfile,
            title = title,
            questionCount = questionCount
        )
        result.onSuccess {
            showMessage("OMR উত্তরপত্র PDF ডাউনলোড প্রস্তুত")
        }.onFailure {
            showMessage("OMR PDF তৈরি করা যায়নি")
        }
    }

    fun printOmrSheet(title: String, questionCount: Int = 100) {
        SchoolDocumentEngine.printOmrSheet(
            context = getApplication(),
            school = _uiState.value.schoolProfile,
            title = title,
            questionCount = questionCount
        ).onFailure {
            showMessage("OMR প্রিন্ট চালু করা যায়নি")
        }
    }

    fun exportReportCsv(title: String, filePrefix: String, headers: List<String>, rows: List<List<String>>) {
        val result = SchoolDocumentEngine.exportCsvAndShare(
            context = getApplication(),
            filePrefix = filePrefix,
            headers = headers,
            rows = rows
        )
        result.onSuccess { file ->
            showMessage("$title CSV তৈরি ও শেয়ার প্রস্তুত: ${file.name}")
        }.onFailure {
            showMessage("CSV এক্সপোর্ট ব্যর্থ হয়েছে")
        }
    }
}
