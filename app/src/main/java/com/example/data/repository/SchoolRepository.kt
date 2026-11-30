package com.example.data.repository

import com.example.data.local.*
import com.example.model.*
import com.example.security.RoleManager
import com.example.util.SchoolDateUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

class SchoolRepository(
    private val schoolDao: SchoolDao,
    private val userDao: UserDao,
    private val studentDao: StudentDao,
    private val teacherDao: TeacherDao,
    private val routineDao: RoutineDao,
    private val feeReceiptDao: FeeReceiptDao,
    private val attendanceDao: AttendanceDao,
    private val markEntryDao: MarkEntryDao,
    private val questionDao: QuestionDao,
    private val certificateDao: CertificateDao,
    private val noticeDao: NoticeDao,
    private val smsLogDao: SmsLogDao,
    private val appSettingDao: AppSettingDao,
    private val syncQueueDao: SyncQueueDao
) {
    val schoolProfileFlow: Flow<SchoolProfile?> = schoolDao.observePrimarySchool().map { entity ->
        entity?.let {
            SchoolProfile(
                nameBn = it.nameBn,
                eiin = it.eiin,
                addressBn = it.addressBn,
                phone = it.phone,
                principalName = it.principalName,
                academicYear = it.academicYear
            )
        }
    }

    val usersFlow: Flow<List<UserEntity>> = userDao.observeAllUsers()

    val studentsFlow: Flow<List<StudentRecord>> = studentDao.observeAllStudents().map { list ->
        list.map { it.toDomain() }
    }

    val teachersFlow: Flow<List<TeacherRecord>> = teacherDao.observeAllTeachers().map { list ->
        list.map { it.toDomain() }
    }

    val routineSlotsFlow: Flow<List<RoutineSlot>> = routineDao.observeAllSlots().map { list ->
        list.map { it.toDomain() }
    }

    val receiptsFlow: Flow<List<FeeReceipt>> = feeReceiptDao.observeAllReceipts().map { list ->
        list.map { it.toDomain() }
    }

    fun attendanceForDateFlow(dateKey: String): Flow<List<AttendanceRecordEntity>> =
        attendanceDao.observeAttendanceForDate(dateKey)

    val marksFlow: Flow<List<MarkEntryRow>> = markEntryDao.observeAllMarks().map { list ->
        list.map { it.toDomain() }
    }

    val questionsFlow: Flow<List<QuestionItem>> = questionDao.observeAllQuestions().map { list ->
        list.map { it.toDomain() }
    }

    val certificatesFlow: Flow<List<CertificateRecord>> = certificateDao.observeAllCertificates().map { list ->
        list.map { it.toDomain() }
    }

    val noticesFlow: Flow<List<NoticeItem>> = noticeDao.observeAllNotices().map { list ->
        list.map { it.toDomain() }
    }

    val smsLogsFlow: Flow<List<SmsLogItem>> = smsLogDao.observeAllSmsLogs().map { list ->
        list.map { it.toDomain() }
    }

    val settingsFlow: Flow<Map<String, String>> = appSettingDao.observeAllSettings().map { list ->
        list.associate { it.settingKey to it.settingValue }
    }

    val syncQueueFlow: Flow<List<SyncQueueItem>> = syncQueueDao.observeQueue().map { list ->
        list.map {
            SyncQueueItem(
                id = it.operationId,
                typeBn = it.entityType,
                detailBn = it.detailBn,
                statusBn = it.statusBn,
                createdAt = it.createdAtLabel
            )
        }
    }

    suspend fun ensureSeeded(
        initialStudents: List<StudentRecord>,
        initialTeachers: List<TeacherRecord>,
        initialRoutine: List<RoutineSlot>,
        initialReceipts: List<FeeReceipt>,
        initialMarks: List<MarkEntryRow>,
        initialQuestions: List<QuestionItem>,
        initialCertificates: List<CertificateRecord>,
        initialNotices: List<NoticeItem>,
        initialSms: List<SmsLogItem>,
        initialSync: List<SyncQueueItem>,
        initialClasses: Map<String, Boolean>,
        initialPermissions: Map<String, Boolean>,
        initialAttendance: Map<String, AttendanceStatus>
    ) {
        if (schoolDao.countSchools() > 0) return

        val schoolId = "SCH-DHAKA-108421"
        schoolDao.upsertSchool(
            SchoolEntity(
                schoolId = schoolId,
                nameBn = "আদর্শ বিদ্যাপীঠ, ঢাকা",
                eiin = "১০৮৪২১",
                addressBn = "মিরপুর-১০, ঢাকা-১২১৬",
                phone = "০১৭১১-২২৩৩৪৪",
                principalName = "ড. সালমা খাতুন",
                academicYear = "২০২৬"
            )
        )

        val defaultPassHash = sha256("123456")
        userDao.upsertUsers(
            listOf(
                UserEntity("USR-01", schoolId, "মোঃ রফিকুল ইসলাম", "প্রতিষ্ঠাতা ও অ্যাডমিন", "01711223344", "admin@school.edu.bd", RoleManager.ROLE_SUPER_ADMIN, true, "সকল শ্রেণি", defaultPassHash),
                UserEntity("USR-02", schoolId, "ড. সালমা খাতুন", "প্রধান শিক্ষক", "01711223345", "principal@school.edu.bd", RoleManager.ROLE_PRINCIPAL, true, "সকল শ্রেণি", defaultPassHash),
                UserEntity("USR-03", schoolId, "তানভীর আহমেদ", "অফিস অ্যাডমিন", "01711223346", "office@school.edu.bd", RoleManager.ROLE_OFFICE_ADMIN, true, "ভর্তি ও অফিস", defaultPassHash),
                UserEntity("USR-04", schoolId, "কামরুল হাসান", "প্রধান হিসাবরক্ষক", "01711223347", "accounts@school.edu.bd", RoleManager.ROLE_ACCOUNTANT, true, "হিসাব শাখা", defaultPassHash),
                UserEntity("USR-05", schoolId, "ফারজানা ইয়াসমিন", "সহকারী শিক্ষক (গণিত ও বিজ্ঞান)", "01711445566", "teacher@school.edu.bd", RoleManager.ROLE_TEACHER, true, "পঞ্চম শ্রেণি (ক),চতুর্থ শ্রেণি (খ)", defaultPassHash),
                UserEntity("USR-06", schoolId, "মাহমুদুল হক", "পরীক্ষা ও সনদ সমন্বয়ক", "01711223349", "staff@school.edu.bd", RoleManager.ROLE_CUSTOM_STAFF, true, "পরীক্ষা শাখা", defaultPassHash)
            )
        )

        studentDao.upsertStudents(initialStudents.map { it.toEntity(schoolId) })
        teacherDao.upsertTeachers(initialTeachers.map { it.toEntity() })
        routineDao.upsertSlots(initialRoutine.map { it.toEntity() })
        feeReceiptDao.insertReceipts(initialReceipts.mapIndexed { idx, r -> r.toEntity(System.currentTimeMillis() - idx * 60_000L) })
        markEntryDao.upsertMarks(initialMarks.map { it.toEntity() })
        questionDao.upsertQuestions(initialQuestions.mapIndexed { idx, q -> q.toEntity(idx) })
        certificateDao.insertCertificates(initialCertificates.mapIndexed { idx, c -> c.toEntity(System.currentTimeMillis() - idx * 60_000L) })
        noticeDao.insertNotices(initialNotices.mapIndexed { idx, n -> n.toEntity(System.currentTimeMillis() - idx * 60_000L) })
        smsLogDao.insertSmsLogs(initialSms.mapIndexed { idx, s -> s.toEntity(System.currentTimeMillis() - idx * 60_000L) })

        val todayKey = SchoolDateUtil.todayKey()
        val attEntities = initialAttendance.entries.mapIndexed { idx, (studentId, st) ->
            AttendanceRecordEntity(
                recordKey = "${todayKey}_$studentId",
                studentId = studentId,
                dateKey = todayKey,
                status = st.name,
                timeIn = if (st == AttendanceStatus.ABSENT) "—" else if (st == AttendanceStatus.LATE) "০৮:২১ AM" else "০৮:0${(idx % 9) + 1} AM"
            )
        }
        attendanceDao.upsertRecords(attEntities)

        val settingEntities = buildList {
            initialClasses.forEach { (k, v) -> add(AppSettingEntity("CLASS_$k", v.toString())) }
            initialPermissions.forEach { (k, v) -> add(AppSettingEntity("PERM_$k", v.toString())) }
            add(AppSettingEntity("FEE_প্লে গ্রুপ", "500"))
            add(AppSettingEntity("FEE_প্রথম শ্রেণি", "600"))
            add(AppSettingEntity("FEE_দ্বিতীয় শ্রেণি", "600"))
            add(AppSettingEntity("FEE_তৃতীয় শ্রেণি", "650"))
            add(AppSettingEntity("FEE_চতুর্থ শ্রেণি", "700"))
            add(AppSettingEntity("FEE_পঞ্চম শ্রেণি", "800"))
            add(AppSettingEntity("RESULT_PUBLISHED", "false"))
            add(AppSettingEntity("DARK_THEME", "false"))
        }
        appSettingDao.upsertSettings(settingEntities)

        initialSync.forEach {
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    operationId = it.id,
                    entityType = it.typeBn,
                    detailBn = it.detailBn,
                    statusBn = it.statusBn,
                    createdAtLabel = it.createdAt
                )
            )
        }
    }

    private fun normalizeIdentifier(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.contains("@")) trimmed.lowercase() else {
            trimmed.replace("-", "")
                .replace('০', '0').replace('১', '1').replace('২', '2')
                .replace('৩', '3').replace('৪', '4').replace('৫', '5')
                .replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
        }
    }

    suspend fun verifyCredentials(identifier: String, rawPassword: String): UserEntity? {
        val cleanId = normalizeIdentifier(identifier)
        val user = userDao.findByIdentifier(cleanId) ?: return null
        if (!user.isActive) return null
        val hash = sha256(rawPassword)
        return if (user.passwordHash == hash) user else null
    }

    suspend fun registerUser(
        fullName: String,
        email: String,
        mobile: String,
        rawPassword: String,
        role: UserRole
    ): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val cleanMobile = normalizeIdentifier(mobile).ifBlank { "017${(10000000..99999999).random()}" }
        if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("সঠিক ইমেইল ঠিকানা লিখুন"))
        }
        if (rawPassword.length < 4) {
            return Result.failure(IllegalArgumentException("কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন"))
        }
        val existingByEmail = userDao.findByIdentifier(cleanEmail)
        if (existingByEmail != null) {
            return Result.failure(IllegalArgumentException("এই ইমেইল দিয়ে ইতোমধ্যে অ্যাকাউন্ট রয়েছে"))
        }
        val existingByMobile = userDao.findByIdentifier(cleanMobile)
        if (existingByMobile != null) {
            return Result.failure(IllegalArgumentException("এই মোবাইল নম্বরটি ইতোমধ্যে নিবন্ধিত"))
        }
        val newUser = UserEntity(
            userId = "USR-${System.currentTimeMillis() % 100000}",
            schoolId = "SCH-DHAKA-108421",
            fullNameBn = fullName.trim().ifBlank { cleanEmail.substringBefore("@") },
            designationBn = role.designationBn,
            mobile = cleanMobile,
            email = cleanEmail,
            roleCode = RoleManager.roleConstantFor(role),
            isActive = true,
            assignedClassesCsv = "সকল শ্রেণি",
            passwordHash = sha256(rawPassword)
        )
        userDao.upsertUser(newUser)
        return Result.success(newUser)
    }

    suspend fun resetPasswordForMobile(identifier: String, newPassword: String): Boolean {
        val cleanId = normalizeIdentifier(identifier)
        val user = userDao.findByIdentifier(cleanId) ?: return false
        userDao.upsertUser(user.copy(passwordHash = sha256(newPassword)))
        return true
    }

    suspend fun saveStudent(student: StudentRecord, isOffline: Boolean) {
        studentDao.upsertStudent(
            student.toEntity(
                schoolId = "SCH-DHAKA-108421",
                syncState = if (isOffline) "PENDING_SYNC" else "SYNCED"
            )
        )
        if (isOffline) {
            enqueuePending("অফলাইন ভর্তি ড্রাফট", "${student.nameBn} (${student.className})")
        }
    }

    suspend fun deleteStudent(studentId: String) {
        studentDao.deleteStudentById(studentId)
    }

    suspend fun changeStudentId(oldId: String, updatedStudent: StudentRecord) {
        studentDao.deleteStudentById(oldId)
        studentDao.upsertStudent(updatedStudent.toEntity(schoolId = "SCH-DHAKA-108421", syncState = "SYNCED"))
    }

    suspend fun updateStudentPhoto(studentId: String, photoPath: String?) {
        studentDao.updateStudentPhoto(studentId, photoPath)
    }

    suspend fun saveFeePayment(
        studentId: String,
        paidThisMonth: Int,
        totalDue: Int,
        receipt: FeeReceipt,
        isOffline: Boolean
    ) {
        studentDao.updateStudentFeeBalance(studentId, paidThisMonth, totalDue)
        feeReceiptDao.insertReceipt(receipt.toEntity(System.currentTimeMillis()))
        if (isOffline) {
            enqueuePending("অফলাইন বেতন রসিদ", "${receipt.receiptNo} • ৳${receipt.paidAmount}")
        }
    }

    suspend fun saveAttendanceBatch(
        dateKey: String,
        attendanceMap: Map<String, AttendanceStatus>,
        isOffline: Boolean
    ) {
        val timeLabel = SchoolDateUtil.currentTimeBn()
        val entities = attendanceMap.map { (id, status) ->
            AttendanceRecordEntity(
                recordKey = "${dateKey}_$id",
                studentId = id,
                dateKey = dateKey,
                status = status.name,
                timeIn = if (status == AttendanceStatus.ABSENT) "—" else timeLabel
            )
        }
        attendanceDao.upsertRecords(entities)
        if (isOffline) {
            enqueuePending("অফলাইন হাজিরা রেকর্ড", "${entities.size} জন শিক্ষার্থী ($dateKey)")
        }
    }

    suspend fun saveTeacher(teacher: TeacherRecord) {
        teacherDao.upsertTeacher(teacher.toEntity())
    }

    suspend fun updateTeacherAttendance(teacherId: String, status: AttendanceStatus, timeIn: String, timeOut: String) {
        teacherDao.updateTeacherAttendance(teacherId, status.name, timeIn, timeOut)
    }

    suspend fun toggleTeacherActive(teacherId: String, active: Boolean) {
        teacherDao.setTeacherActive(teacherId, active)
    }

    suspend fun saveRoutineSlot(slot: RoutineSlot) {
        routineDao.upsertSlot(slot.toEntity())
    }

    suspend fun saveMarkEntry(row: MarkEntryRow) {
        markEntryDao.upsertMark(row.toEntity())
    }

    suspend fun saveAllMarks(rows: List<MarkEntryRow>, isOffline: Boolean) {
        markEntryDao.upsertMarks(rows.map { it.toEntity() })
        if (isOffline) {
            enqueuePending("অফলাইন নম্বর এন্ট্রি", "${rows.size} জন শিক্ষার্থীর নম্বর")
        }
    }

    suspend fun saveQuestion(question: QuestionItem, order: Int) {
        questionDao.upsertQuestion(question.toEntity(order))
    }

    suspend fun deleteQuestion(questionId: String) {
        questionDao.deleteQuestion(questionId)
    }

    suspend fun reorderQuestions(items: List<QuestionItem>) {
        questionDao.upsertQuestions(items.mapIndexed { idx, q -> q.toEntity(idx) })
    }

    suspend fun saveCertificate(certificate: CertificateRecord) {
        certificateDao.insertCertificate(certificate.toEntity(System.currentTimeMillis()))
    }

    suspend fun saveNotice(notice: NoticeItem) {
        noticeDao.insertNotice(notice.toEntity(System.currentTimeMillis()))
    }

    suspend fun saveSmsLog(log: SmsLogItem) {
        smsLogDao.insertSmsLog(log.toEntity(System.currentTimeMillis()))
    }

    suspend fun saveSetting(key: String, value: String) {
        appSettingDao.upsertSetting(AppSettingEntity(key, value))
    }

    suspend fun updateSchool(profile: SchoolProfile) {
        schoolDao.upsertSchool(
            SchoolEntity(
                schoolId = "SCH-DHAKA-108421",
                nameBn = profile.nameBn,
                eiin = profile.eiin,
                addressBn = profile.addressBn,
                phone = profile.phone,
                principalName = profile.principalName,
                academicYear = profile.academicYear
            )
        )
    }

    suspend fun syncAllPending() {
        studentDao.markAllStudentsSynced()
        syncQueueDao.markAllSynced()
    }

    private suspend fun enqueuePending(typeBn: String, detailBn: String) {
        syncQueueDao.enqueue(
            SyncQueueEntity(
                operationId = "OP-${System.currentTimeMillis() % 100000}",
                entityType = typeBn,
                detailBn = detailBn,
                statusBn = "সিঙ্ক অপেক্ষমাণ",
                createdAtLabel = SchoolDateUtil.currentTimeBn()
            )
        )
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

private fun StudentEntity.toDomain() = StudentRecord(
    id = studentId,
    registrationNo = registrationNumber,
    nameBn = nameBn,
    roll = roll,
    className = className,
    section = section,
    shift = shift,
    academicYear = academicYear,
    dob = dob,
    gender = gender,
    bloodGroup = bloodGroup,
    address = address,
    birthRegNo = jonmoNibondhonNumber,
    birthRegPin = jonmoNibondhonPin,
    fatherName = fatherName,
    motherName = motherName,
    guardianName = guardianName,
    guardianMobile = guardianMobile,
    guardianOccupation = guardianOccupation,
    guardianRelation = guardianRelation,
    attendancePercent = attendancePercent,
    monthlyFee = monthlyFee,
    paidThisMonth = paidThisMonth,
    totalDue = totalDue,
    status = status,
    photoPath = photoPath
)

private fun StudentRecord.toEntity(schoolId: String, syncState: String = "SYNCED") = StudentEntity(
    studentId = id,
    schoolId = schoolId,
    registrationNumber = registrationNo,
    nameBn = nameBn,
    roll = roll,
    className = className,
    section = section,
    shift = shift,
    academicYear = academicYear,
    dob = dob,
    gender = gender,
    bloodGroup = bloodGroup,
    address = address,
    jonmoNibondhonNumber = birthRegNo,
    jonmoNibondhonPin = birthRegPin,
    fatherName = fatherName,
    motherName = motherName,
    guardianName = guardianName,
    guardianMobile = guardianMobile,
    guardianOccupation = guardianOccupation,
    guardianRelation = guardianRelation,
    attendancePercent = attendancePercent,
    monthlyFee = monthlyFee,
    paidThisMonth = paidThisMonth,
    totalDue = totalDue,
    status = status,
    photoPath = photoPath,
    syncState = syncState
)

private fun TeacherEntity.toDomain() = TeacherRecord(
    id = teacherId,
    nameBn = nameBn,
    subjectBn = subjectBn,
    mobile = mobile,
    assignedClasses = assignedClassesCsv.split("|").filter { it.isNotBlank() },
    attendancePercent = attendancePercent,
    salaryAmount = salaryAmount,
    salaryStatus = salaryStatus,
    joiningDate = joiningDate,
    accountActive = accountActive,
    timeInToday = timeInToday,
    timeOutToday = timeOutToday,
    todayStatus = runCatching { AttendanceStatus.valueOf(todayStatus) }.getOrDefault(AttendanceStatus.PRESENT),
    photoPath = photoPath
)

private fun TeacherRecord.toEntity() = TeacherEntity(
    teacherId = id,
    nameBn = nameBn,
    subjectBn = subjectBn,
    mobile = mobile,
    assignedClassesCsv = assignedClasses.joinToString("|"),
    attendancePercent = attendancePercent,
    salaryAmount = salaryAmount,
    salaryStatus = salaryStatus,
    joiningDate = joiningDate,
    accountActive = accountActive,
    timeInToday = timeInToday,
    timeOutToday = timeOutToday,
    todayStatus = todayStatus.name,
    photoPath = photoPath
)

private fun RoutineSlotEntity.toDomain() = RoutineSlot(
    id = slotId,
    dayBn = dayBn,
    period = period,
    timeRange = timeRange,
    className = className,
    section = section,
    subject = subject,
    teacherName = teacherName,
    hasConflict = hasConflict
)

private fun RoutineSlot.toEntity() = RoutineSlotEntity(
    slotId = id,
    dayBn = dayBn,
    period = period,
    timeRange = timeRange,
    className = className,
    section = section,
    subject = subject,
    teacherName = teacherName,
    hasConflict = hasConflict
)

private fun FeeReceiptEntity.toDomain() = FeeReceipt(
    receiptNo = receiptNo,
    studentId = studentId,
    studentName = studentName,
    roll = roll,
    className = className,
    monthsBn = monthsBn,
    feeType = feeType,
    totalFee = totalFee,
    paidAmount = paidAmount,
    remainingDue = remainingDue,
    method = runCatching { PaymentMethod.valueOf(method) }.getOrDefault(PaymentMethod.CASH),
    dateBn = dateBn,
    receiverName = receiverName,
    remarks = remarks
)

private fun FeeReceipt.toEntity(createdAtMs: Long) = FeeReceiptEntity(
    receiptNo = receiptNo,
    studentId = studentId,
    studentName = studentName,
    roll = roll,
    className = className,
    monthsBn = monthsBn,
    feeType = feeType,
    totalFee = totalFee,
    paidAmount = paidAmount,
    remainingDue = remainingDue,
    method = method.name,
    dateBn = dateBn,
    receiverName = receiverName,
    remarks = remarks,
    createdAtMs = createdAtMs
)

private fun MarkEntryEntity.toDomain() = MarkEntryRow(
    studentId = studentId,
    nameBn = nameBn,
    roll = roll,
    examName = examName,
    subjectName = subjectName,
    fullMarks = fullMarks,
    obtainedMarks = obtainedMarks,
    isDraft = isDraft
)

private fun MarkEntryRow.toEntity() = MarkEntryEntity(
    entryKey = "${examName}_${subjectName}_$studentId",
    studentId = studentId,
    nameBn = nameBn,
    roll = roll,
    examName = examName,
    subjectName = subjectName,
    fullMarks = fullMarks,
    obtainedMarks = obtainedMarks,
    isDraft = isDraft
)

private fun QuestionEntity.toDomain() = QuestionItem(
    id = questionId,
    type = runCatching { QuestionType.valueOf(type) }.getOrDefault(QuestionType.MCQ),
    promptBn = promptBn,
    answerBn = answerBn,
    marks = marks,
    boardRef = boardRef,
    sortOrder = sortOrder
)

private fun QuestionItem.toEntity(order: Int) = QuestionEntity(
    questionId = id,
    type = type.name,
    promptBn = promptBn,
    answerBn = answerBn,
    marks = marks,
    boardRef = boardRef,
    sortOrder = order
)

private fun CertificateEntity.toDomain() = CertificateRecord(
    certNo = certNo,
    typeBn = typeBn,
    studentId = studentId,
    studentName = studentName,
    className = className,
    dateBn = dateBn
)

private fun CertificateRecord.toEntity(createdAtMs: Long) = CertificateEntity(
    certNo = certNo,
    typeBn = typeBn,
    studentId = studentId,
    studentName = studentName,
    className = className,
    dateBn = dateBn,
    createdAtMs = createdAtMs
)

private fun NoticeEntity.toDomain() = NoticeItem(
    id = noticeId,
    titleBn = titleBn,
    bodyBn = bodyBn,
    audienceBn = audienceBn,
    dateBn = dateBn,
    hasAttachment = hasAttachment
)

private fun NoticeItem.toEntity(createdAtMs: Long) = NoticeEntity(
    noticeId = id,
    titleBn = titleBn,
    bodyBn = bodyBn,
    audienceBn = audienceBn,
    dateBn = dateBn,
    hasAttachment = hasAttachment,
    createdAtMs = createdAtMs
)

private fun SmsLogEntity.toDomain() = SmsLogItem(
    id = smsId,
    templateBn = templateBn,
    recipientBn = recipientBn,
    count = count,
    statusBn = statusBn,
    timeBn = timeBn
)

private fun SmsLogItem.toEntity(createdAtMs: Long) = SmsLogEntity(
    smsId = id,
    templateBn = templateBn,
    recipientBn = recipientBn,
    count = count,
    statusBn = statusBn,
    timeBn = timeBn,
    createdAtMs = createdAtMs
)
