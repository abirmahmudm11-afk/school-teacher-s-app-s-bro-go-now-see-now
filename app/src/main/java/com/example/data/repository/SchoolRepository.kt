package com.example.data.repository

import com.example.data.local.*
import com.example.data.remote.RemoteSyncSnapshot
import com.example.model.*
import com.example.security.RoleManager
import com.example.util.SchoolDateUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SchoolRepository(
    private val schoolDao: SchoolDao,
    private val userDao: UserDao,
    private val studentDao: StudentDao,
    private val teacherDao: TeacherDao,
    private val routineDao: RoutineDao,
    private val examDao: ExamDao,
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
                institutionType = it.institutionType,
                eiin = it.eiin,
                addressBn = it.addressBn,
                phone = it.phone,
                principalName = it.principalName,
                academicYear = it.academicYear,
                logoPath = it.logoPath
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

    val examsFlow: Flow<List<ExamRecord>> = examDao.observeAllExams().map { list ->
        list.map { it.toDomain() }
    }

    val receiptsFlow: Flow<List<FeeReceipt>> = feeReceiptDao.observeAllReceipts().map { list ->
        list.map { it.toDomain() }
    }

    fun attendanceForDateFlow(dateKey: String): Flow<List<AttendanceRecordEntity>> =
        attendanceDao.observeAttendanceForDate(dateKey)

    val allAttendanceRecordsFlow: Flow<List<AttendanceRecordEntity>> =
        attendanceDao.observeAllAttendanceRecords()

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
        initialClasses: Map<String, Boolean>,
        initialPermissions: Map<String, Boolean>
    ) {
        if (schoolDao.countSchools() > 0) return

        val schoolId = "SCH-DHAKA-108421"
        schoolDao.upsertSchool(
            SchoolEntity(
                schoolId = schoolId,
                nameBn = "আমার বিদ্যালয়",
                institutionType = "স্কুল",
                eiin = "",
                addressBn = "",
                phone = "",
                principalName = "",
                academicYear = SchoolDateUtil.currentYearBn()
            )
        )

        userDao.upsertUsers(
            listOf(
                UserEntity("USR-ABIR-116", schoolId, "আবির মাহমুদ", "প্রতিষ্ঠাতা ও সুপার অ্যাডমিন", "", "abirmahmudm116@gmail.com", RoleManager.ROLE_SUPER_ADMIN, true, "সকল শ্রেণি", ""),
                UserEntity("USR-ABIR", schoolId, "আবির মাহমুদ", "প্রতিষ্ঠাতা ও সুপার অ্যাডমিন", "", "abirmahmudm11@gmail.com", RoleManager.ROLE_SUPER_ADMIN, true, "সকল শ্রেণি", ""),
                UserEntity("USR-ASTRAX", schoolId, "সুপার অ্যাডমিন", "সিস্টেম অ্যাডমিনিস্ট্রেটর", "", "astrax27020@gmail.com", RoleManager.ROLE_SUPER_ADMIN, true, "সকল শ্রেণি", ""),
                UserEntity("USR-JAHID", schoolId, "মোঃ জাহিদুল ইসলাম", "সহকারী শিক্ষক", "", "jahidul08c@gmail.com", RoleManager.ROLE_TEACHER, true, "সকল শ্রেণি", "")
            )
        )

        val settingEntities = buildList {
            initialClasses.forEach { (k, v) -> add(AppSettingEntity("CLASS_$k", v.toString())) }
            initialPermissions.forEach { (k, v) -> add(AppSettingEntity("PERM_$k", v.toString())) }
            add(AppSettingEntity("FEE_প্লে গ্রুপ", "500"))
            add(AppSettingEntity("FEE_প্রথম শ্রেণি", "600"))
            add(AppSettingEntity("FEE_দ্বিতীয় শ্রেণি", "600"))
            add(AppSettingEntity("FEE_তৃতীয় শ্রেণি", "650"))
            add(AppSettingEntity("FEE_চতুর্থ শ্রেণি", "700"))
            add(AppSettingEntity("FEE_পঞ্চম শ্রেণি", "800"))
            add(AppSettingEntity("ADMFEE_প্লে গ্রুপ", "2000"))
            add(AppSettingEntity("ADMFEE_প্রথম শ্রেণি", "2200"))
            add(AppSettingEntity("ADMFEE_দ্বিতীয় শ্রেণি", "2200"))
            add(AppSettingEntity("ADMFEE_তৃতীয় শ্রেণি", "2500"))
            add(AppSettingEntity("ADMFEE_চতুর্থ শ্রেণি", "2500"))
            add(AppSettingEntity("ADMFEE_পঞ্চম শ্রেণি", "2800"))
            add(AppSettingEntity("EXAMFEE_প্লে গ্রুপ", "300"))
            add(AppSettingEntity("EXAMFEE_প্রথম শ্রেণি", "350"))
            add(AppSettingEntity("EXAMFEE_দ্বিতীয় শ্রেণি", "350"))
            add(AppSettingEntity("EXAMFEE_তৃতীয় শ্রেণি", "400"))
            add(AppSettingEntity("EXAMFEE_চতুর্থ শ্রেণি", "400"))
            add(AppSettingEntity("EXAMFEE_পঞ্চম শ্রেণি", "500"))
            add(AppSettingEntity("RESULT_PUBLISHED", "false"))
            add(AppSettingEntity("DARK_THEME", "false"))
        }
        appSettingDao.upsertSettings(settingEntities)
    }

    suspend fun upsertStaffUser(user: UserEntity) {
        userDao.upsertUser(user)
    }

    suspend fun setUserActiveByEmail(email: String, active: Boolean) {
        val clean = email.trim().lowercase()
        if (clean.isNotBlank()) {
            userDao.setUserActiveByEmail(clean, active)
        }
    }

    suspend fun findUserByEmail(email: String): UserEntity? =
        userDao.findByEmail(email.trim().lowercase())

    suspend fun applyRemoteSnapshot(snapshot: RemoteSyncSnapshot) {
        val schoolId = "SCH-DHAKA-108421"
        snapshot.schoolProfile?.let { profile ->
            schoolDao.upsertSchool(
                SchoolEntity(
                    schoolId = schoolId,
                    nameBn = profile.nameBn,
                    institutionType = profile.institutionType,
                    eiin = profile.eiin,
                    addressBn = profile.addressBn,
                    phone = profile.phone,
                    principalName = profile.principalName,
                    academicYear = profile.academicYear,
                    logoPath = profile.logoPath
                )
            )
        }
        snapshot.isResultPublished?.let { published ->
            appSettingDao.upsertSetting(AppSettingEntity("RESULT_PUBLISHED", published.toString()))
        }
        snapshot.staffUsers?.takeIf { it.isNotEmpty() }?.let { users ->
            userDao.upsertUsers(users)
        }
        snapshot.students?.takeIf { it.isNotEmpty() }?.let { list ->
            studentDao.upsertStudents(list.map { it.toEntity(schoolId) })
        }
        snapshot.teachers?.takeIf { it.isNotEmpty() }?.let { list ->
            teacherDao.upsertTeachers(list.map { it.toEntity() })
        }
        snapshot.exams?.takeIf { it.isNotEmpty() }?.let { list ->
            examDao.upsertExams(list.mapIndexed { idx, ex -> ex.toEntity(System.currentTimeMillis() - idx * 1000L) })
        }
        snapshot.receipts?.takeIf { it.isNotEmpty() }?.let { list ->
            feeReceiptDao.insertReceipts(list.mapIndexed { idx, r -> r.toEntity(System.currentTimeMillis() - idx * 1000L) })
        }
        snapshot.marks?.takeIf { it.isNotEmpty() }?.let { list ->
            markEntryDao.upsertMarks(list.map { it.toEntity() })
        }
        snapshot.attendanceRecords?.takeIf { it.isNotEmpty() }?.let { list ->
            attendanceDao.upsertRecords(list)
        }
        snapshot.notices?.takeIf { it.isNotEmpty() }?.let { list ->
            noticeDao.insertNotices(list.mapIndexed { idx, n -> n.toEntity(System.currentTimeMillis() - idx * 1000L) })
        }
        snapshot.routineSlots?.takeIf { it.isNotEmpty() }?.let { list ->
            routineDao.upsertSlots(list.map { it.toEntity() })
        }
        snapshot.questions?.takeIf { it.isNotEmpty() }?.let { list ->
            questionDao.upsertQuestions(list.mapIndexed { idx, q -> q.toEntity(q.sortOrder.takeIf { it > 0 } ?: idx) })
        }
        snapshot.certificates?.takeIf { it.isNotEmpty() }?.let { list ->
            certificateDao.insertCertificates(list.mapIndexed { idx, c -> c.toEntity(System.currentTimeMillis() - idx * 1000L) })
        }
        snapshot.settings?.takeIf { it.isNotEmpty() }?.let { map ->
            appSettingDao.upsertSettings(map.map { (k, v) -> AppSettingEntity(k, v) })
        }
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
        feeReceiptDao.updateStudentId(oldId, updatedStudent.id)
        attendanceDao.updateStudentId(oldId, updatedStudent.id)
        markEntryDao.updateStudentId(oldId, updatedStudent.id)
        certificateDao.updateStudentId(oldId, updatedStudent.id)
    }

    suspend fun updateStudentPhoto(studentId: String, photoPath: String?) {
        studentDao.updateStudentPhoto(studentId, photoPath)
    }

    suspend fun saveFeePayment(
        studentId: String,
        paidThisMonth: Int,
        totalDue: Int,
        advanceBalance: Int,
        waiverAmount: Int,
        receipt: FeeReceipt,
        isOffline: Boolean
    ) {
        studentDao.updateStudentFeeBalance(studentId, paidThisMonth, totalDue, advanceBalance, waiverAmount)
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

    suspend fun payTeacherSalary(teacherId: String, salaryStatus: String = "পরিশোধিত") {
        teacherDao.updateSalaryStatus(teacherId, salaryStatus)
    }

    suspend fun deleteTeacher(teacherId: String) {
        teacherDao.deleteTeacher(teacherId)
    }

    suspend fun saveRoutineSlot(slot: RoutineSlot) {
        routineDao.upsertSlot(slot.toEntity())
    }

    suspend fun deleteRoutineSlot(slotId: String) {
        routineDao.deleteSlot(slotId)
    }

    suspend fun saveExam(exam: ExamRecord) {
        examDao.upsertExam(exam.toEntity(System.currentTimeMillis()))
    }

    suspend fun saveExams(exams: List<ExamRecord>) {
        examDao.upsertExams(exams.mapIndexed { idx, ex -> ex.toEntity(System.currentTimeMillis() - idx * 1000L) })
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

    suspend fun deleteNotice(noticeId: String) {
        noticeDao.deleteNotice(noticeId)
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
                institutionType = profile.institutionType,
                eiin = profile.eiin,
                addressBn = profile.addressBn,
                phone = profile.phone,
                principalName = profile.principalName,
                academicYear = profile.academicYear,
                logoPath = profile.logoPath
            )
        )
    }

    suspend fun syncAllPending() {
        studentDao.markAllStudentsSynced()
        syncQueueDao.markAllSynced()
    }

    suspend fun restoreBackup(backup: com.example.util.SchoolBackupData) {
        updateSchool(backup.schoolProfile)
        if (backup.staffUsers.isNotEmpty()) userDao.upsertUsers(backup.staffUsers)
        if (backup.students.isNotEmpty()) studentDao.upsertStudents(backup.students.map { it.toEntity("SCH-DHAKA-108421") })
        if (backup.teachers.isNotEmpty()) teacherDao.upsertTeachers(backup.teachers.map { it.toEntity() })
        if (backup.routineSlots.isNotEmpty()) routineDao.upsertSlots(backup.routineSlots.map { it.toEntity() })
        if (backup.exams.isNotEmpty()) examDao.upsertExams(backup.exams.mapIndexed { idx, ex -> ex.toEntity(System.currentTimeMillis() - idx * 1000L) })
        if (backup.receipts.isNotEmpty()) feeReceiptDao.insertReceipts(backup.receipts.mapIndexed { idx, r -> r.toEntity(System.currentTimeMillis() - idx * 1000L) })
        if (backup.marks.isNotEmpty()) markEntryDao.upsertMarks(backup.marks.map { it.toEntity() })
        if (backup.questions.isNotEmpty()) questionDao.upsertQuestions(backup.questions.mapIndexed { idx, q -> q.toEntity(q.sortOrder.takeIf { it > 0 } ?: idx) })
        if (backup.certificates.isNotEmpty()) certificateDao.insertCertificates(backup.certificates.mapIndexed { idx, c -> c.toEntity(System.currentTimeMillis() - idx * 1000L) })
        if (backup.notices.isNotEmpty()) noticeDao.insertNotices(backup.notices.mapIndexed { idx, n -> n.toEntity(System.currentTimeMillis() - idx * 1000L) })
        if (backup.attendanceRecords.isNotEmpty()) attendanceDao.upsertRecords(backup.attendanceRecords)
        if (backup.settings.isNotEmpty()) {
            appSettingDao.upsertSettings(backup.settings.map { (k, v) -> AppSettingEntity(k, v) })
        }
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
}

private fun StudentEntity.toDomain() = StudentRecord(
    id = studentId,
    registrationNo = registrationNumber,
    abedonNumber = abedonNumber,
    abedonPin = abedonPin,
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
    advanceBalance = advanceBalance,
    waiverAmount = waiverAmount,
    status = status,
    admissionDateBn = admissionDateBn,
    photoPath = photoPath,
    birthCertPhotoPath = birthCertPhotoPath
)

private fun StudentRecord.toEntity(schoolId: String, syncState: String = "SYNCED") = StudentEntity(
    studentId = id,
    schoolId = schoolId,
    registrationNumber = registrationNo,
    abedonNumber = abedonNumber,
    abedonPin = abedonPin,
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
    advanceBalance = advanceBalance,
    waiverAmount = waiverAmount,
    status = status,
    admissionDateBn = admissionDateBn,
    photoPath = photoPath,
    birthCertPhotoPath = birthCertPhotoPath,
    syncState = syncState
)

private fun TeacherEntity.toDomain() = TeacherRecord(
    id = teacherId,
    nameBn = nameBn,
    subjectBn = subjectBn,
    mobile = mobile,
    email = email,
    address = address,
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
    email = email.trim().lowercase(),
    address = address,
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
    roomNo = roomNo,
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
    roomNo = roomNo,
    hasConflict = hasConflict
)

private fun ExamEntity.toDomain() = ExamRecord(
    id = examId,
    examName = examName,
    examType = examType,
    academicYear = academicYear,
    className = className,
    examDateBn = examDateBn,
    status = status,
    resultLink = resultLink,
    linkActive = linkActive
)

private fun ExamRecord.toEntity(createdAtMs: Long) = ExamEntity(
    examId = id,
    examName = examName,
    examType = examType,
    academicYear = academicYear,
    className = className,
    examDateBn = examDateBn,
    status = status,
    resultLink = resultLink,
    linkActive = linkActive,
    createdAtMs = createdAtMs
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
    waiverAmount = waiverAmount,
    transactionId = transactionId,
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
    waiverAmount = waiverAmount,
    transactionId = transactionId,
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
    subjectBn = subjectBn,
    className = className,
    boardName = boardName,
    yearBn = yearBn,
    optionA = optionA,
    optionB = optionB,
    optionC = optionC,
    optionD = optionD,
    sortOrder = sortOrder
)

private fun QuestionItem.toEntity(order: Int) = QuestionEntity(
    questionId = id,
    type = type.name,
    promptBn = promptBn,
    answerBn = answerBn,
    marks = marks,
    boardRef = boardRef,
    subjectBn = subjectBn,
    className = className,
    boardName = boardName,
    yearBn = yearBn,
    optionA = optionA,
    optionB = optionB,
    optionC = optionC,
    optionD = optionD,
    sortOrder = order
)

private fun CertificateEntity.toDomain() = CertificateRecord(
    certNo = certNo,
    typeBn = typeBn,
    studentId = studentId,
    studentName = studentName,
    className = className,
    dateBn = dateBn,
    purposeBn = purposeBn
)

private fun CertificateRecord.toEntity(createdAtMs: Long) = CertificateEntity(
    certNo = certNo,
    typeBn = typeBn,
    studentId = studentId,
    studentName = studentName,
    className = className,
    dateBn = dateBn,
    purposeBn = purposeBn,
    createdAtMs = createdAtMs
)

private fun NoticeEntity.toDomain() = NoticeItem(
    id = noticeId,
    titleBn = titleBn,
    bodyBn = bodyBn,
    audienceBn = audienceBn,
    dateBn = dateBn,
    hasAttachment = hasAttachment,
    isPinned = isPinned
)

private fun NoticeItem.toEntity(createdAtMs: Long) = NoticeEntity(
    noticeId = id,
    titleBn = titleBn,
    bodyBn = bodyBn,
    audienceBn = audienceBn,
    dateBn = dateBn,
    hasAttachment = hasAttachment,
    isPinned = isPinned,
    createdAtMs = createdAtMs
)

private fun SmsLogEntity.toDomain() = SmsLogItem(
    id = smsId,
    templateBn = templateBn,
    recipientBn = recipientBn,
    messageBody = messageBody,
    count = count,
    statusBn = statusBn,
    timeBn = timeBn
)

private fun SmsLogItem.toEntity(createdAtMs: Long) = SmsLogEntity(
    smsId = id,
    templateBn = templateBn,
    recipientBn = recipientBn,
    messageBody = messageBody,
    count = count,
    statusBn = statusBn,
    timeBn = timeBn,
    createdAtMs = createdAtMs
)
