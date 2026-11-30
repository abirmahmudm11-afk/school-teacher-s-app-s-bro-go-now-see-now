package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SchoolDatabase
import com.example.data.local.UserEntity
import com.example.data.repository.SchoolRepository
import com.example.model.*
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.util.SchoolDateUtil
import com.example.util.SchoolDocumentEngine
import com.example.util.SchoolMediaHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun Int.toBn(): String = SchoolDateUtil.toBnDigits(this.toString())

fun String.toBnDigits(): String = SchoolDateUtil.toBnDigits(this)

data class SchoolUiState(
    val isLoggedIn: Boolean = false,
    val isDarkTheme: Boolean = false,
    val currentRole: UserRole = UserRole.SUPER_ADMIN,
    val activeUserName: String = "",
    val activeUserEmail: String = "",
    val currentTab: MainTab = MainTab.DASHBOARD,
    val activeSubScreen: SubScreen = SubScreen.NONE,
    val previewMode: UiPreviewMode = UiPreviewMode.NORMAL,
    val isOffline: Boolean = false,
    val schoolProfile: SchoolProfile = SchoolProfile(),
    val cachedUsers: List<UserEntity> = emptyList(),
    val students: List<StudentRecord> = emptyList(),
    val selectedStudentId: String? = null,
    val liveAttendanceLogs: List<LiveAttendanceLog> = emptyList(),
    val studentAttendanceMap: Map<String, AttendanceStatus> = emptyMap(),
    val teachers: List<TeacherRecord> = emptyList(),
    val routineSlots: List<RoutineSlot> = emptyList(),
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
    val monthlyFeePerClass: Map<String, Int> = emptyMap(),
    val customPermissions: Map<String, Boolean> = emptyMap(),
    val activeDocumentPreview: DocumentPreviewData? = null,
    val snackbarMessage: String? = null
)

class SchoolUiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SchoolDatabase.getInstance(application)
    private val repository = SchoolRepository(
        schoolDao = db.schoolDao(),
        userDao = db.userDao(),
        studentDao = db.studentDao(),
        teacherDao = db.teacherDao(),
        routineDao = db.routineDao(),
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

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<SchoolUiState> = _uiState.asStateFlow()

    init {
        val seed = _uiState.value
        viewModelScope.launch {
            repository.ensureSeeded(
                initialStudents = seed.students,
                initialTeachers = seed.teachers,
                initialRoutine = seed.routineSlots,
                initialReceipts = seed.receipts,
                initialMarks = seed.marksRows,
                initialQuestions = seed.questions,
                initialCertificates = seed.certificates,
                initialNotices = seed.notices,
                initialSms = seed.smsLogs,
                initialSync = seed.syncQueue,
                initialClasses = seed.enabledClasses,
                initialPermissions = seed.customPermissions,
                initialAttendance = seed.studentAttendanceMap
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
                if (students.isNotEmpty()) {
                    _uiState.update { cur ->
                        val att = cur.studentAttendanceMap.toMutableMap()
                        students.forEach { s -> if (!att.containsKey(s.id)) att[s.id] = AttendanceStatus.PRESENT }
                        cur.copy(
                            students = students,
                            selectedStudentId = cur.selectedStudentId ?: students.first().id,
                            studentAttendanceMap = att
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.teachersFlow.collect { teachers ->
                if (teachers.isNotEmpty()) _uiState.update { it.copy(teachers = teachers) }
            }
        }
        viewModelScope.launch {
            repository.routineSlotsFlow.collect { slots ->
                if (slots.isNotEmpty()) _uiState.update { it.copy(routineSlots = slots) }
            }
        }
        viewModelScope.launch {
            repository.receiptsFlow.collect { receipts ->
                if (receipts.isNotEmpty()) {
                    _uiState.update { it.copy(receipts = receipts, latestReceipt = receipts.firstOrNull()) }
                }
            }
        }
        viewModelScope.launch {
            repository.attendanceForDateFlow(SchoolDateUtil.todayKey()).collect { records ->
                if (records.isNotEmpty()) {
                    _uiState.update { cur ->
                        val map = cur.studentAttendanceMap.toMutableMap()
                        records.forEach { r ->
                            runCatching { AttendanceStatus.valueOf(r.status) }.getOrNull()?.let { st ->
                                map[r.studentId] = st
                            }
                        }
                        val studentsById = cur.students.associateBy { it.id }
                        val logs = records.mapNotNull { r ->
                            val s = studentsById[r.studentId] ?: return@mapNotNull null
                            val st = runCatching { AttendanceStatus.valueOf(r.status) }.getOrDefault(AttendanceStatus.PRESENT)
                            LiveAttendanceLog(s.id, s.nameBn, s.roll, s.className, s.section, r.timeIn, st)
                        }
                        cur.copy(
                            studentAttendanceMap = map,
                            liveAttendanceLogs = if (logs.isNotEmpty()) logs else cur.liveAttendanceLogs
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.marksFlow.collect { marks ->
                if (marks.isNotEmpty()) _uiState.update { it.copy(marksRows = marks) }
            }
        }
        viewModelScope.launch {
            repository.questionsFlow.collect { questions ->
                if (questions.isNotEmpty()) _uiState.update { it.copy(questions = questions) }
            }
        }
        viewModelScope.launch {
            repository.certificatesFlow.collect { certs ->
                if (certs.isNotEmpty()) _uiState.update { it.copy(certificates = certs) }
            }
        }
        viewModelScope.launch {
            repository.noticesFlow.collect { notices ->
                if (notices.isNotEmpty()) _uiState.update { it.copy(notices = notices) }
            }
        }
        viewModelScope.launch {
            repository.smsLogsFlow.collect { sms ->
                if (sms.isNotEmpty()) _uiState.update { it.copy(smsLogs = sms) }
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                if (settings.isNotEmpty()) {
                    _uiState.update { cur ->
                        val classes = cur.enabledClasses.toMutableMap()
                        val perms = cur.customPermissions.toMutableMap()
                        val fees = cur.monthlyFeePerClass.toMutableMap()
                        var published = cur.isResultPublished
                        var dark = cur.isDarkTheme
                        settings.forEach { (k, v) ->
                            when {
                                k.startsWith("CLASS_") -> classes[k.removePrefix("CLASS_")] = v.toBoolean()
                                k.startsWith("PERM_") -> perms[k.removePrefix("PERM_")] = v.toBoolean()
                                k.startsWith("FEE_") -> fees[k.removePrefix("FEE_")] = v.toIntOrNull() ?: 600
                                k == "RESULT_PUBLISHED" -> published = v.toBoolean()
                                k == "DARK_THEME" -> dark = v.toBoolean()
                            }
                        }
                        cur.copy(
                            enabledClasses = classes,
                            monthlyFeePerClass = fees,
                            customPermissions = perms,
                            isResultPublished = published,
                            isDarkTheme = dark
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            repository.syncQueueFlow.collect { queue ->
                if (queue.isNotEmpty()) _uiState.update { it.copy(syncQueue = queue) }
            }
        }
    }

    private fun createInitialState(): SchoolUiState {
        val todaySlash = SchoolDateUtil.todayBnSlash()
        val yearBn = SchoolDateUtil.currentYearBn()

        val sampleStudents = listOf(
            StudentRecord(
                id = "SHK-2026-001", registrationNo = "REG-260101", nameBn = "তানহা তাবাসসুম",
                roll = 1, className = "পঞ্চম শ্রেণি", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "১২/০৪/২০১৫", gender = "মেয়ে", bloodGroup = "O+",
                address = "বাড়ি ১৪, রোড ৬, মিরপুর-১০, ঢাকা", birthRegNo = "২০১৫২৬৯৮৭৪৫১২৩৬৫৪",
                fatherName = "মোঃ জহিরুল ইসলাম", motherName = "নাসরিন আক্তার",
                guardianName = "মোঃ জহিরুল ইসলাম", guardianMobile = "০১৭১২-৩৪৫৬৭৮",
                guardianOccupation = "ব্যবসা", guardianRelation = "পিতা",
                attendancePercent = 96, monthlyFee = 800, paidThisMonth = 800, totalDue = 0
            ),
            StudentRecord(
                id = "SHK-2026-002", registrationNo = "REG-260102", nameBn = "আরিফুর রহমান সাফিন",
                roll = 2, className = "পঞ্চম শ্রেণি", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "২৩/০৮/২০১৫", gender = "ছেলে", bloodGroup = "B+",
                address = "সেকশন-৬, ব্লক-সি, মিরপুর, ঢাকা", birthRegNo = "২০১৫২৬৯৮৭৪৫৯৯৮৮৭৭",
                fatherName = "হাবিবুর রহমান", motherName = "রাবেয়া খাতুন",
                guardianName = "হাবিবুর রহমান", guardianMobile = "০১৮১৯-৮৮৭৭৬৬",
                guardianOccupation = "চাকরি", guardianRelation = "পিতা",
                attendancePercent = 92, monthlyFee = 800, paidThisMonth = 300, totalDue = 500
            ),
            StudentRecord(
                id = "SHK-2026-003", registrationNo = "REG-260103", nameBn = "নুসরাত জাহান মিম",
                roll = 3, className = "চতুর্থ শ্রেণি", section = "খ", shift = "দিবা",
                academicYear = yearBn, dob = "০৫/০১/২০১৬", gender = "মেয়ে", bloodGroup = "A+",
                address = "পল্লবী, মিরপুর-১২, ঢাকা", birthRegNo = "২০১৬২৬৫৪৩২১০৯৮৭৬৫",
                fatherName = "মোস্তফা কামাল", motherName = "সাবিনা ইয়াসমিন",
                guardianName = "মোস্তফা কামাল", guardianMobile = "০১৯১১-২২৪৪৬৬",
                guardianOccupation = "শিক্ষকতা", guardianRelation = "পিতা",
                attendancePercent = 88, monthlyFee = 700, paidThisMonth = 0, totalDue = 1400
            ),
            StudentRecord(
                id = "SHK-2026-004", registrationNo = "REG-260104", nameBn = "রাফিউজ্জামান রাফি",
                roll = 4, className = "তৃতীয় শ্রেণি", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "১৯/১১/২০১৬", gender = "ছেলে", bloodGroup = "AB+",
                address = "কাজীপাড়া, মিরপুর, ঢাকা", birthRegNo = "২০১৬২৬৭৭৮৮৯৯০০১১২",
                fatherName = "আতিকুর রহমান", motherName = "ফাহমিদা বেগম",
                guardianName = "আতিকুর রহমান", guardianMobile = "০১৬৭৭-১১২২৩৩",
                guardianOccupation = "প্রকৌশলী", guardianRelation = "পিতা",
                attendancePercent = 94, monthlyFee = 650, paidThisMonth = 650, totalDue = 0
            ),
            StudentRecord(
                id = "SHK-2026-005", registrationNo = "REG-260105", nameBn = "মাহদি হাসান তামিম",
                roll = 5, className = "দ্বিতীয় শ্রেণি", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "০৯/০৬/২০১৭", gender = "ছেলে", bloodGroup = "O-",
                address = "শেওড়াপাড়া, ঢাকা", birthRegNo = "২০১৭২৬১১২২৩৩৪৪৫৫৬",
                fatherName = "শহিদুল ইসলাম", motherName = "মরিয়ম বেগম",
                guardianName = "শহিদুল ইসলাম", guardianMobile = "০১৫৫২-৯৯৮৮১১",
                guardianOccupation = "ব্যবসা", guardianRelation = "পিতা",
                attendancePercent = 84, monthlyFee = 600, paidThisMonth = 200, totalDue = 1000
            ),
            StudentRecord(
                id = "SHK-2026-006", registrationNo = "REG-260106", nameBn = "সাদিয়া ইসলাম প্রিয়ন্তী",
                roll = 1, className = "প্লে গ্রুপ", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "১৪/০২/২০২০", gender = "মেয়ে", bloodGroup = "B+",
                address = "মিরপুর-১১, ঢাকা", birthRegNo = "২০২০২৬৯৯৮৮৭৭৬৬৫৫৪",
                fatherName = "সাইফুল ইসলাম", motherName = "তাসলিমা নাসরিন",
                guardianName = "সাইফুল ইসলাম", guardianMobile = "০১৭৫৫-৬৬৭৭৮৮",
                guardianOccupation = "ব্যাংকার", guardianRelation = "পিতা",
                attendancePercent = 97, monthlyFee = 500, paidThisMonth = 500, totalDue = 0
            ),
            StudentRecord(
                id = "SHK-2026-007", registrationNo = "REG-260107", nameBn = "আয়ান আহমেদ সামি",
                roll = 2, className = "চতুর্থ শ্রেণি", section = "খ", shift = "দিবা",
                academicYear = yearBn, dob = "১৭/০৩/২০১৬", gender = "ছেলে", bloodGroup = "A-",
                address = "রূপনগর আবাসিক, মিরপুর, ঢাকা", birthRegNo = "২০১৬২৬৭৭৬৬৫৫৪৪৩৩২",
                fatherName = "ফয়সাল আহমেদ", motherName = "শামীমা সুলতানা",
                guardianName = "ফয়সাল আহমেদ", guardianMobile = "০১৭৮৮-৩৩৪৪৫৫",
                guardianOccupation = "চাকরি", guardianRelation = "পিতা",
                attendancePercent = 91, monthlyFee = 700, paidThisMonth = 700, totalDue = 0
            ),
            StudentRecord(
                id = "SHK-2026-008", registrationNo = "REG-260108", nameBn = "সাবিকুন নাহার রিয়া",
                roll = 3, className = "পঞ্চম শ্রেণি", section = "ক", shift = "প্রভাতি",
                academicYear = yearBn, dob = "২৮/০৯/২০১৫", gender = "মেয়ে", bloodGroup = "O+",
                address = "কালশী, মিরপুর-১১, ঢাকা", birthRegNo = "২০১৫২৬৪৪৫৫৬৬৭৭৮৮৯",
                fatherName = "আবুল কালাম", motherName = "রেহানা পারভীন",
                guardianName = "আবুল কালাম", guardianMobile = "০১৮২২-৫৫৬৬৭৭",
                guardianOccupation = "ব্যবসা", guardianRelation = "পিতা",
                attendancePercent = 95, monthlyFee = 800, paidThisMonth = 0, totalDue = 800
            )
        )

        val attendanceMap = mapOf(
            "SHK-2026-001" to AttendanceStatus.PRESENT,
            "SHK-2026-002" to AttendanceStatus.LATE,
            "SHK-2026-003" to AttendanceStatus.ABSENT,
            "SHK-2026-004" to AttendanceStatus.PRESENT,
            "SHK-2026-005" to AttendanceStatus.PRESENT,
            "SHK-2026-006" to AttendanceStatus.PRESENT,
            "SHK-2026-007" to AttendanceStatus.PRESENT,
            "SHK-2026-008" to AttendanceStatus.PRESENT
        )

        val logs = listOf(
            LiveAttendanceLog("SHK-2026-001", "তানহা তাবাসসুম", 1, "পঞ্চম শ্রেণি", "ক", "০৮:০২ AM", AttendanceStatus.PRESENT),
            LiveAttendanceLog("SHK-2026-004", "রাফিউজ্জামান রাফি", 4, "তৃতীয় শ্রেণি", "ক", "০৮:০৫ AM", AttendanceStatus.PRESENT),
            LiveAttendanceLog("SHK-2026-002", "আরিফুর রহমান সাফিন", 2, "পঞ্চম শ্রেণি", "ক", "০৮:২১ AM", AttendanceStatus.LATE),
            LiveAttendanceLog("SHK-2026-006", "সাদিয়া ইসলাম প্রিয়ন্তী", 1, "প্লে গ্রুপ", "ক", "০৮:০৮ AM", AttendanceStatus.PRESENT),
            LiveAttendanceLog("SHK-2026-003", "নুসরাত জাহান মিম", 3, "চতুর্থ শ্রেণি", "খ", "—", AttendanceStatus.ABSENT)
        )

        val sampleTeachers = listOf(
            TeacherRecord("TCH-01", "ফারজানা ইয়াসমিন", "গণিত ও বিজ্ঞান", "০১৭১১-৪৪৫৫৬৬", listOf("পঞ্চম শ্রেণি (ক)", "চতুর্থ শ্রেণি (খ)"), 98, 22000, "পরিশোধিত", "০১/০১/২০২১", true, "০৭:৫০ AM", "০১:৩০ PM", AttendanceStatus.PRESENT),
            TeacherRecord("TCH-02", "মোঃ আব্দুর রাজ্জাক", "বাংলা ও সমাজ", "০১৮১৮-৩৩৪৪৫৫", listOf("তৃতীয় শ্রেণি (ক)", "পঞ্চম শ্রেণি (ক)"), 95, 24000, "পরিশোধিত", "১৫/০৩/২০১৯", true, "০৭:৫৫ AM", "০১:৩০ PM", AttendanceStatus.PRESENT),
            TeacherRecord("TCH-03", "তাসনিম সুলতানা", "ইংরেজি", "০১৯১২-৭৭৮৮৯৯", listOf("দ্বিতীয় শ্রেণি (ক)", "প্লে গ্রুপ (ক)"), 91, 20000, "বকেয়া", "১০/০৭/২০২৩", true, "০৮:১৫ AM", "—", AttendanceStatus.LATE)
        )

        val sampleRoutine = listOf(
            RoutineSlot("R1", "রবিবার", 1, "০৮:০০ - ০৮:৪৫", "পঞ্চম শ্রেণি", "ক", "বাংলা", "মোঃ আব্দুর রাজ্জাক"),
            RoutineSlot("R2", "রবিবার", 2, "০৮:৪৫ - ০৯:৩০", "পঞ্চম শ্রেণি", "ক", "গণিত", "ফারজানা ইয়াসমিন"),
            RoutineSlot("R3", "রবিবার", 3, "০৯:৩০ - ১০:১৫", "পঞ্চম শ্রেণি", "ক", "ইংরেজি", "তাসনিম সুলতানা"),
            RoutineSlot("R4", "রবিবার", 4, "১০:৩০ - ১১:১৫", "পঞ্চম শ্রেণি", "ক", "বিজ্ঞান", "ফারজানা ইয়াসমিন"),
            RoutineSlot("R5", "সোমবার", 1, "০৮:০০ - ০৮:৪৫", "চতুর্থ শ্রেণি", "খ", "গণিত", "ফারজানা ইয়াসমিন"),
            RoutineSlot("R6", "সোমবার", 2, "০৮:৪৫ - ০৯:৩০", "তৃতীয় শ্রেণি", "ক", "ইংরেজি", "তাসনিম সুলতানা", hasConflict = true)
        )

        val sampleReceipts = listOf(
            FeeReceipt("RCP-2026-1041", "SHK-2026-001", "তানহা তাবাসসুম", 1, "পঞ্চম শ্রেণি (ক)", "নভেম্বর ২০২৬", "মাসিক বেতন", 800, 800, 0, PaymentMethod.CASH, todaySlash, "কামরুল হাসান", "পূর্ণ বেতন পরিশোধিত"),
            FeeReceipt("RCP-2026-1042", "SHK-2026-002", "আরিফুর রহমান সাফিন", 2, "পঞ্চম শ্রেণি (ক)", "নভেম্বর ২০২৬", "মাসিক বেতন", 800, 300, 500, PaymentMethod.BKASH, todaySlash, "তানভীর আহমেদ", "আংশিক আদায় (বাকি ৳৫০০)"),
            FeeReceipt("RCP-2026-1040", "SHK-2026-004", "রাফিউজ্জামান রাফি", 4, "তৃতীয় শ্রেণি (ক)", "নভেম্বর ২০২৬", "মাসিক বেতন", 650, 650, 0, PaymentMethod.NAGAD, todaySlash, "কামরুল হাসান", "সময়মতো পরিশোধ")
        )

        val sampleMarks = listOf(
            MarkEntryRow("SHK-2026-001", "তানহা তাবাসসুম", 1, "বার্ষিক পরীক্ষা ২০২৬", "গণিত", 100, 92),
            MarkEntryRow("SHK-2026-002", "আরিফুর রহমান সাফিন", 2, "বার্ষিক পরীক্ষা ২০২৬", "গণিত", 100, 76),
            MarkEntryRow("SHK-2026-003", "নুসরাত জাহান মিম", 3, "বার্ষিক পরীক্ষা ২০২৬", "গণিত", 100, 81),
            MarkEntryRow("SHK-2026-004", "রাফিউজ্জামান রাফি", 4, "বার্ষিক পরীক্ষা ২০২৬", "গণিত", 100, 68),
            MarkEntryRow("SHK-2026-005", "মাহদি হাসান তামিম", 5, "বার্ষিক পরীক্ষা ২০২৬", "গণিত", 100, 54, isDraft = true)
        )

        val sampleQuestions = listOf(
            QuestionItem("Q-1", QuestionType.MCQ, "১। ১ হেক্টর সমান কত বর্গমিটার?\n(ক) ১০০০  (খ) ১০০০০  (গ) ১০০০০০  (ঘ) ১০০", "সঠিক উত্তর: (খ) ১০০০০ বর্গমিটার", 1, "সমাপনী ২০২৪", 0),
            QuestionItem("Q-2", QuestionType.SHORT, "২। গ.সা.গু এর পূর্ণরূপ লেখ এবং ২৪ ও ৩৬ এর গ.সা.গু নির্ণয় কর।", "পূর্ণরূপ: গরিষ্ঠ সাধারণ গুণনীয়ক। ২৪ ও ৩৬ এর গ.সা.গু = ১২।", 4, "বোর্ড নমুনা", 1),
            QuestionItem("Q-3", QuestionType.ESSAY, "৩। একটি আয়তাকার বাগানের দৈর্ঘ্য ৪৫ মিটার ও প্রস্থ ৩০ মিটার। প্রতি বর্গমিটারে ২৫ টাকা হিসাবে ঘাস লাগাতে কত খরচ হবে?", "ক্ষেত্রফল = ৪৫ × ৩০ = ১৩৫০ বর্গমিটার। মোট খরচ = ১৩৫০ × ২৫ = ৩৩,৭৫০ টাকা।", 10, "বার্ষিক প্রস্তুতি", 2)
        )

        val sampleCertificates = listOf(
            CertificateRecord("CRT-2026-019", "প্রত্যয়নপত্র", "SHK-2026-001", "তানহা তাবাসসুম", "পঞ্চম শ্রেণি", todaySlash),
            CertificateRecord("CRT-2026-020", "চারিত্রিক সনদ", "SHK-2026-004", "রাফিউজ্জামান রাফি", "তৃতীয় শ্রেণি", todaySlash)
        )

        val sampleNotices = listOf(
            NoticeItem("N-1", "বার্ষিক পরীক্ষা ২০২৬ এর সময়সূচি প্রকাশ", "আগামী ১লা ডিসেম্বর থেকে সকল শ্রেণির বার্ষিক পরীক্ষা শুরু হবে। নির্ধারিত সময়ের পূর্বেই বকেয়া বেতন পরিশোধ করে প্রবেশপত্র সংগ্রহ করার জন্য অনুরোধ করা হলো।", "সকল শিক্ষার্থী ও অভিভাবক", todaySlash, true),
            NoticeItem("N-2", "শিক্ষক সমন্বয় সভা বিজ্ঞপ্তি", "আগামীকাল দুপুর ১:৪৫ ঘটিকায় প্রধান শিক্ষকের কক্ষে প্রশ্নপত্র যাচাই সংক্রান্ত জরুরি সভা অনুষ্ঠিত হবে।", "সকল শিক্ষক", todaySlash, false)
        )

        val sampleSms = listOf(
            SmsLogItem("SMS-1", "অনুপস্থিতি সতর্কতা", "পঞ্চম ও চতুর্থ শ্রেণির ১২ জন অভিভাবক", 12, "প্রেরিত (Delivered)", "০৯:১০ AM"),
            SmsLogItem("SMS-2", "বকেয়া বেতন তাগাদা", "বকেয়া তালিকাভুক্ত ৪৮ জন অভিভাবক", 48, "প্রেরিত (Delivered)", "গতকাল")
        )

        val sampleSync = listOf(
            SyncQueueItem("OP-901", "অফলাইন ভর্তি ড্রাফট", "শিক্ষার্থী: আয়ান মাহমুদ (দ্বিতীয় শ্রেণি)", "সিঙ্ক অপেক্ষমাণ", "১০:১৫ AM"),
            SyncQueueItem("OP-902", "হাজিরা রেকর্ড", "পঞ্চম শ্রেণি (ক) - সকল শিক্ষার্থী", "সিঙ্ক সম্পন্ন", "০৮:৩০ AM")
        )

        val classMap = linkedMapOf(
            "প্লে গ্রুপ" to true, "নার্সারি" to false, "কেজি" to false,
            "প্রথম শ্রেণি" to true, "দ্বিতীয় শ্রেণি" to true, "তৃতীয় শ্রেণি" to true,
            "চতুর্থ শ্রেণি" to true, "পঞ্চম শ্রেণি" to true, "ষষ্ঠ শ্রেণি" to false,
            "সপ্তম শ্রেণি" to false, "অষ্টম শ্রেণি" to false, "নবম শ্রেণি" to false, "দশম শ্রেণি" to false
        )

        val permissionsMap = linkedMapOf(
            RbacPermission.MANAGE_ADMISSIONS.labelBn to true,
            RbacPermission.TAKE_STUDENT_ATTENDANCE.labelBn to true,
            RbacPermission.COLLECT_FEES.labelBn to false,
            RbacPermission.ENTER_MARKS.labelBn to true,
            RbacPermission.ISSUE_CERTIFICATES.labelBn to true,
            RbacPermission.SEND_NOTICES_SMS.labelBn to true
        )

        val defaultFees = linkedMapOf(
            "প্লে গ্রুপ" to 500,
            "প্রথম শ্রেণি" to 600,
            "দ্বিতীয় শ্রেণি" to 600,
            "তৃতীয় শ্রেণি" to 650,
            "চতুর্থ শ্রেণি" to 700,
            "পঞ্চম শ্রেণি" to 800
        )

        return SchoolUiState(
            isLoggedIn = false,
            currentRole = UserRole.SUPER_ADMIN,
            activeUserName = UserRole.SUPER_ADMIN.staffNameBn,
            activeUserEmail = "admin@school.edu.bd",
            students = sampleStudents,
            selectedStudentId = sampleStudents.first().id,
            liveAttendanceLogs = logs,
            studentAttendanceMap = attendanceMap,
            teachers = sampleTeachers,
            routineSlots = sampleRoutine,
            receipts = sampleReceipts,
            latestReceipt = sampleReceipts.first(),
            marksRows = sampleMarks,
            questions = sampleQuestions,
            certificates = sampleCertificates,
            notices = sampleNotices,
            smsLogs = sampleSms,
            syncQueue = sampleSync,
            enabledClasses = classMap,
            monthlyFeePerClass = defaultFees,
            customPermissions = permissionsMap
        )
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = next) }
        viewModelScope.launch { repository.saveSetting("DARK_THEME", next.toString()) }
    }

    fun loginWithCredentials(identifier: String, password: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            val user = repository.verifyCredentials(identifier, password)
            if (user != null) {
                val role = RoleManager.fromRoleConstant(user.roleCode)
                val allowed = RoleManager.allowedTabsFor(role)
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        currentRole = role,
                        activeUserName = user.fullNameBn,
                        activeUserEmail = user.email.ifBlank { user.mobile },
                        currentTab = allowed.firstOrNull() ?: MainTab.DASHBOARD,
                        activeSubScreen = SubScreen.NONE,
                        snackbarMessage = "স্বাগতম ${user.fullNameBn} (${role.titleBn})"
                    )
                }
            } else {
                onError("ইমেইল/মোবাইল নম্বর বা পাসওয়ার্ড সঠিক নয়")
            }
        }
    }

    fun signUpWithEmail(
        fullName: String,
        email: String,
        mobile: String,
        password: String,
        role: UserRole,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.registerUser(fullName, email, mobile, password, role)
            result.onSuccess { user ->
                val allowed = RoleManager.allowedTabsFor(role)
                _uiState.update {
                    it.copy(
                        isLoggedIn = true,
                        currentRole = role,
                        activeUserName = user.fullNameBn,
                        activeUserEmail = user.email,
                        currentTab = allowed.firstOrNull() ?: MainTab.DASHBOARD,
                        activeSubScreen = SubScreen.NONE,
                        snackbarMessage = "অ্যাকাউন্ট তৈরি ও প্রবেশ সম্পন্ন • ${user.fullNameBn}"
                    )
                }
            }.onFailure { err ->
                onError(err.message ?: "নিবন্ধন সম্পন্ন করা যায়নি")
            }
        }
    }

    fun resetPassword(identifier: String, newPassword: String, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val ok = repository.resetPasswordForMobile(identifier, newPassword)
            if (ok) {
                onDone(true, "পাসওয়ার্ড সফলভাবে হালনাগাদ হয়েছে। নতুন পাসওয়ার্ড দিয়ে লগইন করুন।")
            } else {
                onDone(false, "এই ইমেইল বা মোবাইল নম্বরটি নিবন্ধিত নয়।")
            }
        }
    }

    fun loginAs(role: UserRole) {
        val allowed = RoleManager.allowedTabsFor(role)
        _uiState.update {
            it.copy(
                isLoggedIn = true,
                currentRole = role,
                activeUserName = role.staffNameBn,
                activeUserEmail = "${role.name.lowercase()}@school.edu.bd",
                currentTab = allowed.firstOrNull() ?: MainTab.DASHBOARD,
                activeSubScreen = SubScreen.NONE,
                snackbarMessage = "${role.titleBn} (${RoleManager.roleConstantFor(role)}) হিসেবে প্রবেশ সম্পন্ন"
            )
        }
    }

    fun switchRole(role: UserRole) {
        val allowed = RoleManager.allowedTabsFor(role)
        _uiState.update {
            it.copy(
                currentRole = role,
                activeUserName = role.staffNameBn,
                currentTab = allowed.firstOrNull() ?: MainTab.DASHBOARD,
                activeSubScreen = SubScreen.NONE,
                snackbarMessage = "RBAC রোল পরিবর্তন: ${role.titleBn}"
            )
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                activeSubScreen = SubScreen.NONE,
                currentTab = MainTab.DASHBOARD
            )
        }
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

    fun setPreviewMode(mode: UiPreviewMode) {
        _uiState.update {
            it.copy(
                previewMode = mode,
                isOffline = mode == UiPreviewMode.OFFLINE
            )
        }
    }

    fun toggleOfflineMode() {
        _uiState.update {
            val nextOffline = !it.isOffline
            it.copy(
                isOffline = nextOffline,
                previewMode = if (nextOffline) UiPreviewMode.OFFLINE else UiPreviewMode.NORMAL,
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
        isOnlineApplication: Boolean = false
    ): Pair<StudentRecord, FeeReceipt> {
        val state = _uiState.value
        val nextNum = state.students.size + 1
        val generatedId = when {
            isOnlineApplication -> "APP-2026-${nextNum.toString().padStart(3, '0')}"
            state.isOffline -> "OFF-DRAFT-${nextNum.toString().padStart(3, '0')}"
            else -> "SHK-2026-${nextNum.toString().padStart(3, '0')}"
        }
        val classFee = state.monthlyFeePerClass[className] ?: 700

        val newStudent = StudentRecord(
            id = generatedId,
            registrationNo = "REG-2601${nextNum.toString().padStart(2, '0')}",
            nameBn = nameBn.ifBlank { "নতুন শিক্ষার্থী" },
            roll = roll,
            className = className,
            section = section,
            shift = shift,
            academicYear = state.schoolProfile.academicYear,
            dob = dob.ifBlank { "১০/০৫/২০১৮" },
            gender = gender,
            bloodGroup = bloodGroup,
            address = address.ifBlank { "মিরপুর, ঢাকা" },
            birthRegNo = birthRegNo.ifBlank { "২০১৮২৬০০০০১১২২৩৩" },
            birthRegPin = birthRegPin.ifBlank { "4829" },
            fatherName = fatherName.ifBlank { "পিতার নাম" },
            motherName = motherName.ifBlank { "মাতার নাম" },
            guardianName = guardianName.ifBlank { fatherName.ifBlank { "অভিভাবক" } },
            guardianMobile = guardianMobile.ifBlank { "০১৭০০-০০০০০০" },
            guardianOccupation = occupation.ifBlank { "ব্যবসা" },
            guardianRelation = relation,
            attendancePercent = 100,
            monthlyFee = classFee,
            paidThisMonth = if (isOnlineApplication) 0 else classFee,
            totalDue = if (isOnlineApplication) classFee else 0,
            status = when {
                isOnlineApplication -> "অনলাইন আবেদন"
                state.isOffline -> "অফলাইন ড্রাফট"
                else -> "সক্রিয়"
            },
            photoPath = photoPath
        )
        val newReceipt = FeeReceipt(
            receiptNo = "RCP-2026-${1043 + state.receipts.size}",
            studentId = newStudent.id,
            studentName = newStudent.nameBn,
            roll = newStudent.roll,
            className = "${newStudent.className} (${newStudent.section})",
            monthsBn = "ভর্তি ও প্রথম মাস",
            feeType = "ভর্তি ফি",
            totalFee = 2500,
            paidAmount = if (isOnlineApplication) 0 else 2500,
            remainingDue = if (isOnlineApplication) 2500 else 0,
            method = PaymentMethod.CASH,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
            remarks = if (isOnlineApplication) "অনলাইন আবেদন অপেক্ষমাণ" else "নতুন ভর্তি সম্পন্ন"
        )
        viewModelScope.launch {
            repository.saveStudent(newStudent, state.isOffline)
            if (!isOnlineApplication) {
                repository.saveFeePayment(newStudent.id, newStudent.paidThisMonth, newStudent.totalDue, newReceipt, state.isOffline)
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
        val officialCount = state.students.count { it.id.startsWith("SHK-") } + 1
        val newId = "SHK-2026-${officialCount.toString().padStart(3, '0')}"
        val approved = student.copy(
            id = newId,
            status = "সক্রিয়",
            paidThisMonth = student.monthlyFee,
            totalDue = 0
        )
        val receipt = FeeReceipt(
            receiptNo = "RCP-2026-${1043 + state.receipts.size}",
            studentId = newId,
            studentName = approved.nameBn,
            roll = approved.roll,
            className = "${approved.className} (${approved.section})",
            monthsBn = "অনলাইন ভর্তি অনুমোদন",
            feeType = "ভর্তি ফি",
            totalFee = 2500,
            paidAmount = 2500,
            remainingDue = 0,
            method = PaymentMethod.BKASH,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.activeUserName.ifBlank { state.currentRole.staffNameBn },
            remarks = "অনলাইন আবেদন অনুমোদিত"
        )
        viewModelScope.launch {
            repository.changeStudentId(student.id, approved)
            repository.saveFeePayment(approved.id, approved.paidThisMonth, approved.totalDue, receipt, false)
        }
        _uiState.update { it.copy(selectedStudentId = newId, latestReceipt = receipt, snackbarMessage = "${approved.nameBn} অনুমোদিত • নতুন আইডি: $newId") }
    }

    fun updateStudentDetails(updated: StudentRecord) {
        viewModelScope.launch { repository.saveStudent(updated, _uiState.value.isOffline) }
        showMessage("${updated.nameBn}-এর তথ্য হালনাগাদ হয়েছে")
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch { repository.deleteStudent(studentId) }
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
        val existing = _uiState.value.students.find { it.id == oldId } ?: return
        val updated = existing.copy(id = clean)
        viewModelScope.launch { repository.changeStudentId(oldId, updated) }
        _uiState.update { it.copy(selectedStudentId = clean, snackbarMessage = "আইডি পরিবর্তিত হয়েছে: $clean") }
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
        val absentCount = state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT }
        viewModelScope.launch {
            repository.saveAttendanceBatch(SchoolDateUtil.todayKey(), state.studentAttendanceMap, state.isOffline)
        }
        val suffix = if (state.isOffline) " (Room অফলাইন কিউতে সংরক্ষিত)" else " (Room ডাটাবেজে সংরক্ষিত)"
        _uiState.update {
            it.copy(snackbarMessage = "হাজিরা সংরক্ষিত হয়েছে$suffix • অনুপস্থিত: ${absentCount.toBn()} জন")
        }
    }

    fun updateTeacherAttendance(teacherId: String, status: AttendanceStatus) {
        val teacher = _uiState.value.teachers.find { it.id == teacherId } ?: return
        val now = SchoolDateUtil.currentTimeBn()
        val newIn = if (status == AttendanceStatus.ABSENT) "—" else if (teacher.timeInToday == "—") now else teacher.timeInToday
        val newOut = if (status == AttendanceStatus.ABSENT) "—" else teacher.timeOutToday
        viewModelScope.launch {
            repository.updateTeacherAttendance(teacherId, status, newIn, newOut)
        }
        showMessage("${teacher.nameBn} — ${status.labelBn} হিসেবে হালনাগাদ হয়েছে")
    }

    fun markTeacherCheckOut(teacherId: String) {
        val teacher = _uiState.value.teachers.find { it.id == teacherId } ?: return
        val now = SchoolDateUtil.currentTimeBn()
        viewModelScope.launch {
            repository.updateTeacherAttendance(teacherId, teacher.todayStatus, teacher.timeInToday, now)
        }
        showMessage("${teacher.nameBn}-এর প্রস্থান ($now) রেকর্ড হয়েছে")
    }

    fun toggleTeacherActive(teacherId: String) {
        val teacher = _uiState.value.teachers.find { it.id == teacherId } ?: return
        val next = !teacher.accountActive
        viewModelScope.launch { repository.toggleTeacherActive(teacherId, next) }
        showMessage("${teacher.nameBn}-এর অ্যাকাউন্ট ${if (next) "সক্রিয়" else "নিষ্ক্রিয়"} করা হয়েছে")
    }

    fun recordManualPayment(
        studentId: String,
        monthsBn: String,
        feeType: String,
        totalFee: Int,
        paidAmount: Int,
        method: PaymentMethod,
        remarks: String
    ): FeeReceipt? {
        val state = _uiState.value
        val student = state.students.find { it.id == studentId } ?: return null
        val remaining = (totalFee - paidAmount).coerceAtLeast(0)
        val receipt = FeeReceipt(
            receiptNo = "RCP-2026-${1043 + state.receipts.size}",
            studentId = student.id,
            studentName = student.nameBn,
            roll = student.roll,
            className = "${student.className} (${student.section})",
            monthsBn = monthsBn,
            feeType = feeType,
            totalFee = totalFee,
            paidAmount = paidAmount,
            remainingDue = remaining,
            method = method,
            dateBn = SchoolDateUtil.todayBnSlash(),
            receiverName = state.currentRole.staffNameBn,
            remarks = remarks.ifBlank { if (remaining > 0) "আংশিক আদায়" else "পূর্ণ পরিশোধিত" }
        )
        val newPaid = student.paidThisMonth + paidAmount
        val newDue = (student.totalDue - paidAmount).coerceAtLeast(0)
        viewModelScope.launch {
            repository.saveFeePayment(studentId, newPaid, newDue, receipt, state.isOffline)
        }
        _uiState.update { cur ->
            cur.copy(
                latestReceipt = receipt,
                snackbarMessage = "রসিদ ${receipt.receiptNo} সংরক্ষিত • আদায়: ৳${paidAmount.toBn()}"
            )
        }
        return receipt
    }

    fun updateMark(studentId: String, marks: Int, examName: String = "বার্ষিক পরীক্ষা ২০২৬", subjectName: String = "গণিত") {
        val updatedRows = _uiState.value.marksRows.map { row ->
            if (row.studentId == studentId) {
                row.copy(obtainedMarks = marks.coerceIn(0, row.fullMarks), examName = examName, subjectName = subjectName, isDraft = true)
            } else row
        }
        _uiState.update { it.copy(marksRows = updatedRows) }
    }

    fun saveMarksDraft() {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveAllMarks(state.marksRows, state.isOffline)
        }
        _uiState.update { it.copy(snackbarMessage = "নম্বর ড্রাফট Room ডাটাবেজে সংরক্ষিত হয়েছে") }
    }

    fun submitMarks() {
        val state = _uiState.value
        val finalized = state.marksRows.map { it.copy(isDraft = false) }
        viewModelScope.launch {
            repository.saveAllMarks(finalized, state.isOffline)
        }
        _uiState.update {
            it.copy(
                marksRows = finalized,
                snackbarMessage = "সকল বিষয়ের নম্বর চূড়ান্তভাবে সংরক্ষিত ও জমা হয়েছে"
            )
        }
    }

    fun togglePublishResult() {
        if (!RoleManager.hasPermission(_uiState.value.currentRole, RbacPermission.PUBLISH_RESULTS, _uiState.value.customPermissions)) {
            showMessage("ফলাফল প্রকাশের অনুমতি শুধুমাত্র অ্যাডমিন বা প্রধান শিক্ষকের")
            return
        }
        val next = !_uiState.value.isResultPublished
        viewModelScope.launch {
            repository.saveSetting("RESULT_PUBLISHED", next.toString())
        }
        _uiState.update { cur ->
            cur.copy(
                isResultPublished = next,
                snackbarMessage = if (next) "ফলাফল আনুষ্ঠানিকভাবে প্রকাশিত হয়েছে!" else "ফলাফল প্রকাশ স্থগিত করা হয়েছে"
            )
        }
    }

    fun addQuestion(type: QuestionType, prompt: String, answer: String, marks: Int, boardRef: String) {
        if (prompt.isBlank()) return
        val curList = _uiState.value.questions
        val q = QuestionItem(
            id = "Q-${System.currentTimeMillis() % 100000}",
            type = type,
            promptBn = prompt,
            answerBn = answer.ifBlank { "নমুনা উত্তর" },
            marks = marks.coerceAtLeast(1),
            boardRef = boardRef,
            sortOrder = curList.size
        )
        viewModelScope.launch {
            repository.saveQuestion(q, curList.size)
        }
        showMessage("প্রশ্নপত্র তালিকায় নতুন প্রশ্ন যোগ ও সংরক্ষণ হয়েছে")
    }

    fun deleteQuestion(id: String) {
        viewModelScope.launch { repository.deleteQuestion(id) }
    }

    fun moveQuestionUp(index: Int) {
        val list = _uiState.value.questions.toMutableList()
        if (index <= 0 || index >= list.size) return
        val item = list.removeAt(index)
        list.add(index - 1, item)
        viewModelScope.launch { repository.reorderQuestions(list) }
    }

    fun addRoutineSlot(dayBn: String, period: Int, timeRange: String, className: String, section: String, subject: String, teacherName: String) {
        val existing = _uiState.value.routineSlots
        val conflict = existing.any { it.dayBn == dayBn && it.period == period && it.teacherName == teacherName }
        val newSlot = RoutineSlot(
            id = "R-${System.currentTimeMillis() % 100000}",
            dayBn = dayBn,
            period = period,
            timeRange = timeRange,
            className = className,
            section = section,
            subject = subject,
            teacherName = teacherName,
            hasConflict = conflict
        )
        viewModelScope.launch { repository.saveRoutineSlot(newSlot) }
        showMessage(if (conflict) "নতুন রুটিন যুক্ত (সতর্কতা: শিক্ষকের সময় সংঘর্ষ পাওয়া গেছে!)" else "নতুন ক্লাস রুটিন সংরক্ষিত হয়েছে")
    }

    fun issueCertificate(typeBn: String, studentId: String) {
        val student = _uiState.value.students.find { it.id == studentId } ?: return
        val cert = CertificateRecord(
            certNo = "CRT-2026-0${21 + _uiState.value.certificates.size}",
            typeBn = typeBn,
            studentId = student.id,
            studentName = student.nameBn,
            className = student.className,
            dateBn = SchoolDateUtil.todayBnSlash()
        )
        viewModelScope.launch { repository.saveCertificate(cert) }
        showMessage("$typeBn (${cert.certNo}) তৈরি ও Room ডাটাবেজে সংরক্ষণ সম্পন্ন")
    }

    fun sendNotice(title: String, body: String, audience: String) {
        if (title.isBlank()) return
        val item = NoticeItem("N-${System.currentTimeMillis() % 100000}", title, body.ifBlank { title }, audience, SchoolDateUtil.todayBnSlash(), false)
        viewModelScope.launch { repository.saveNotice(item) }
        showMessage("নোটিশ '$audience'-এর কাছে প্রেরিত ও সংরক্ষিত হয়েছে")
    }

    fun sendSmsTemplate(template: String, recipient: String, count: Int) {
        val item = SmsLogItem("SMS-${System.currentTimeMillis() % 100000}", template, recipient, count, "প্রেরিত (Delivered)", SchoolDateUtil.currentTimeBn())
        viewModelScope.launch { repository.saveSmsLog(item) }
        showMessage("${count.toBn()} জন অভিভাবককে '$template' এসএমএস লগ সংরক্ষিত")
    }

    fun toggleClassEnabled(className: String) {
        val current = _uiState.value.enabledClasses[className] ?: false
        val next = !current
        viewModelScope.launch { repository.saveSetting("CLASS_$className", next.toString()) }
        _uiState.update { cur ->
            cur.copy(enabledClasses = cur.enabledClasses + (className to next))
        }
    }

    fun togglePermission(permName: String) {
        val current = _uiState.value.customPermissions[permName] ?: false
        val next = !current
        viewModelScope.launch { repository.saveSetting("PERM_$permName", next.toString()) }
        _uiState.update { cur ->
            cur.copy(customPermissions = cur.customPermissions + (permName to next))
        }
    }

    fun syncAllNow() {
        viewModelScope.launch { repository.syncAllPending() }
        _uiState.update { cur ->
            cur.copy(
                isOffline = false,
                previewMode = UiPreviewMode.NORMAL,
                snackbarMessage = "সকল অফলাইন ড্রাফট Room ডাটাবেজ থেকে সিঙ্ক সম্পন্ন হয়েছে"
            )
        }
    }

    fun addTeacher(name: String, subject: String, mobile: String, assignedClass: String, salary: Int) {
        if (name.isBlank()) return
        val newTeacher = TeacherRecord(
            id = "TCH-0${_uiState.value.teachers.size + 1}",
            nameBn = name,
            subjectBn = subject.ifBlank { "সাধারণ বিষয়" },
            mobile = mobile.ifBlank { "০১৭০০-০০০০০০" },
            assignedClasses = listOf(assignedClass),
            attendancePercent = 100,
            salaryAmount = salary,
            salaryStatus = "সক্রিয়",
            joiningDate = SchoolDateUtil.todayBnSlash(),
            accountActive = true,
            timeInToday = SchoolDateUtil.currentTimeBn(),
            timeOutToday = "—",
            todayStatus = AttendanceStatus.PRESENT
        )
        viewModelScope.launch { repository.saveTeacher(newTeacher) }
        showMessage("শিক্ষক '$name' যুক্ত এবং Room ডাটাবেজে সংরক্ষিত হয়েছে")
    }

    fun updateClassFee(className: String, monthlyFee: Int) {
        viewModelScope.launch { repository.saveSetting("FEE_$className", monthlyFee.toString()) }
        _uiState.update { cur ->
            cur.copy(
                monthlyFeePerClass = cur.monthlyFeePerClass + (className to monthlyFee),
                snackbarMessage = "$className মাসিক বেতন ৳${monthlyFee.toBn()} সংরক্ষিত"
            )
        }
    }

    fun updateSchoolProfile(name: String, eiin: String, phone: String, address: String, principalName: String = _uiState.value.schoolProfile.principalName) {
        val updated = _uiState.value.schoolProfile.copy(
            nameBn = name.ifBlank { _uiState.value.schoolProfile.nameBn },
            eiin = eiin.ifBlank { _uiState.value.schoolProfile.eiin },
            phone = phone.ifBlank { _uiState.value.schoolProfile.phone },
            addressBn = address.ifBlank { _uiState.value.schoolProfile.addressBn },
            principalName = principalName.ifBlank { _uiState.value.schoolProfile.principalName }
        )
        viewModelScope.launch { repository.updateSchool(updated) }
        _uiState.update { cur ->
            cur.copy(schoolProfile = updated, snackbarMessage = "প্রতিষ্ঠানের তথ্য Room ডাটাবেজে সংরক্ষিত হয়েছে")
        }
    }

    // Real Document Preview, PDF Export, PrintManager, and CSV Export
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
