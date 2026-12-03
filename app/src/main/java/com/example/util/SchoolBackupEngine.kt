package com.example.util

import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.UserEntity
import com.example.model.AttendanceStatus
import com.example.model.CertificateRecord
import com.example.model.ExamRecord
import com.example.model.FeeReceipt
import com.example.model.MarkEntryRow
import com.example.model.NoticeItem
import com.example.model.PaymentMethod
import com.example.model.QuestionItem
import com.example.model.QuestionType
import com.example.model.RoutineSlot
import com.example.model.SchoolProfile
import com.example.model.StudentRecord
import com.example.model.TeacherRecord
import com.example.security.RoleManager
import com.example.viewmodel.SchoolUiState
import org.json.JSONArray
import org.json.JSONObject

data class SchoolBackupData(
    val schoolProfile: SchoolProfile,
    val staffUsers: List<UserEntity>,
    val students: List<StudentRecord>,
    val teachers: List<TeacherRecord>,
    val routineSlots: List<RoutineSlot>,
    val exams: List<ExamRecord>,
    val receipts: List<FeeReceipt>,
    val marks: List<MarkEntryRow>,
    val questions: List<QuestionItem>,
    val certificates: List<CertificateRecord>,
    val notices: List<NoticeItem>,
    val attendanceRecords: List<AttendanceRecordEntity>,
    val settings: Map<String, String>
)

object SchoolBackupEngine {
    private const val BACKUP_FORMAT_VERSION = 1

    fun exportToJson(
        state: SchoolUiState,
        settingsSnapshot: Map<String, String>
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val schoolObj = JSONObject().apply {
            put("nameBn", state.schoolProfile.nameBn)
            put("institutionType", state.schoolProfile.institutionType)
            put("eiin", state.schoolProfile.eiin)
            put("addressBn", state.schoolProfile.addressBn)
            put("phone", state.schoolProfile.phone)
            put("principalName", state.schoolProfile.principalName)
            put("academicYear", state.schoolProfile.academicYear)
        }
        root.put("schoolProfile", schoolObj)

        root.put("staffUsers", JSONArray().apply {
            state.cachedUsers.forEach { u ->
                put(JSONObject().apply {
                    put("userId", u.userId)
                    put("schoolId", u.schoolId)
                    put("fullNameBn", u.fullNameBn)
                    put("designationBn", u.designationBn)
                    put("mobile", u.mobile)
                    put("email", u.email)
                    put("roleCode", u.roleCode)
                    put("isActive", u.isActive)
                    put("assignedClassesCsv", u.assignedClassesCsv)
                })
            }
        })

        root.put("students", JSONArray().apply {
            state.students.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("registrationNo", s.registrationNo)
                    put("abedonNumber", s.abedonNumber)
                    put("abedonPin", s.abedonPin)
                    put("nameBn", s.nameBn)
                    put("roll", s.roll)
                    put("className", s.className)
                    put("section", s.section)
                    put("shift", s.shift)
                    put("academicYear", s.academicYear)
                    put("dob", s.dob)
                    put("gender", s.gender)
                    put("bloodGroup", s.bloodGroup)
                    put("address", s.address)
                    put("birthRegNo", s.birthRegNo)
                    put("birthRegPin", s.birthRegPin)
                    put("fatherName", s.fatherName)
                    put("motherName", s.motherName)
                    put("guardianName", s.guardianName)
                    put("guardianMobile", s.guardianMobile)
                    put("guardianOccupation", s.guardianOccupation)
                    put("guardianRelation", s.guardianRelation)
                    put("attendancePercent", s.attendancePercent)
                    put("monthlyFee", s.monthlyFee)
                    put("paidThisMonth", s.paidThisMonth)
                    put("totalDue", s.totalDue)
                    put("advanceBalance", s.advanceBalance)
                    put("waiverAmount", s.waiverAmount)
                    put("status", s.status)
                    put("admissionDateBn", s.admissionDateBn)
                })
            }
        })

        root.put("teachers", JSONArray().apply {
            state.teachers.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("nameBn", t.nameBn)
                    put("subjectBn", t.subjectBn)
                    put("mobile", t.mobile)
                    put("email", t.email)
                    put("address", t.address)
                    put("assignedClasses", JSONArray(t.assignedClasses))
                    put("attendancePercent", t.attendancePercent)
                    put("salaryAmount", t.salaryAmount)
                    put("salaryStatus", t.salaryStatus)
                    put("joiningDate", t.joiningDate)
                    put("accountActive", t.accountActive)
                    put("timeInToday", t.timeInToday)
                    put("timeOutToday", t.timeOutToday)
                    put("todayStatus", t.todayStatus.name)
                })
            }
        })

        root.put("routineSlots", JSONArray().apply {
            state.routineSlots.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("dayBn", r.dayBn)
                    put("period", r.period)
                    put("timeRange", r.timeRange)
                    put("className", r.className)
                    put("section", r.section)
                    put("subject", r.subject)
                    put("teacherName", r.teacherName)
                    put("roomNo", r.roomNo)
                    put("hasConflict", r.hasConflict)
                })
            }
        })

        root.put("exams", JSONArray().apply {
            state.exams.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("examName", e.examName)
                    put("examType", e.examType)
                    put("academicYear", e.academicYear)
                    put("className", e.className)
                    put("examDateBn", e.examDateBn)
                    put("status", e.status)
                    put("resultLink", e.resultLink)
                    put("linkActive", e.linkActive)
                })
            }
        })

        root.put("receipts", JSONArray().apply {
            state.receipts.forEach { r ->
                put(JSONObject().apply {
                    put("receiptNo", r.receiptNo)
                    put("studentId", r.studentId)
                    put("studentName", r.studentName)
                    put("roll", r.roll)
                    put("className", r.className)
                    put("monthsBn", r.monthsBn)
                    put("feeType", r.feeType)
                    put("totalFee", r.totalFee)
                    put("paidAmount", r.paidAmount)
                    put("remainingDue", r.remainingDue)
                    put("waiverAmount", r.waiverAmount)
                    put("transactionId", r.transactionId)
                    put("method", r.method.name)
                    put("dateBn", r.dateBn)
                    put("receiverName", r.receiverName)
                    put("remarks", r.remarks)
                })
            }
        })

        root.put("marks", JSONArray().apply {
            state.marksRows.forEach { m ->
                put(JSONObject().apply {
                    put("studentId", m.studentId)
                    put("nameBn", m.nameBn)
                    put("roll", m.roll)
                    put("examName", m.examName)
                    put("subjectName", m.subjectName)
                    put("fullMarks", m.fullMarks)
                    put("obtainedMarks", m.obtainedMarks)
                    put("isDraft", m.isDraft)
                })
            }
        })

        root.put("questions", JSONArray().apply {
            state.questions.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("type", q.type.name)
                    put("promptBn", q.promptBn)
                    put("answerBn", q.answerBn)
                    put("marks", q.marks)
                    put("boardRef", q.boardRef)
                    put("subjectBn", q.subjectBn)
                    put("className", q.className)
                    put("boardName", q.boardName)
                    put("yearBn", q.yearBn)
                    put("optionA", q.optionA)
                    put("optionB", q.optionB)
                    put("optionC", q.optionC)
                    put("optionD", q.optionD)
                    put("sortOrder", q.sortOrder)
                })
            }
        })

        root.put("certificates", JSONArray().apply {
            state.certificates.forEach { c ->
                put(JSONObject().apply {
                    put("certNo", c.certNo)
                    put("typeBn", c.typeBn)
                    put("studentId", c.studentId)
                    put("studentName", c.studentName)
                    put("className", c.className)
                    put("dateBn", c.dateBn)
                    put("purposeBn", c.purposeBn)
                })
            }
        })

        root.put("notices", JSONArray().apply {
            state.notices.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("titleBn", n.titleBn)
                    put("bodyBn", n.bodyBn)
                    put("audienceBn", n.audienceBn)
                    put("dateBn", n.dateBn)
                    put("hasAttachment", n.hasAttachment)
                    put("isPinned", n.isPinned)
                })
            }
        })

        root.put("attendanceRecords", JSONArray().apply {
            state.allAttendanceRecords.forEach { a ->
                put(JSONObject().apply {
                    put("recordKey", a.recordKey)
                    put("studentId", a.studentId)
                    put("dateKey", a.dateKey)
                    put("status", a.status)
                    put("timeIn", a.timeIn)
                    put("updatedAtMs", a.updatedAtMs)
                })
            }
        })

        root.put("settings", JSONObject().apply {
            settingsSnapshot.forEach { (k, v) -> put(k, v) }
        })

        return root.toString(2)
    }

    fun importFromJson(rawJson: String): Result<SchoolBackupData> = runCatching {
        val root = JSONObject(rawJson)
        val schoolObj = root.optJSONObject("schoolProfile")
            ?: error("ব্যাকআপ ফাইলে বিদ্যালয়ের তথ্য পাওয়া যায়নি")
        val schoolProfile = SchoolProfile(
            nameBn = schoolObj.optString("nameBn", "আমার বিদ্যালয়"),
            institutionType = schoolObj.optString("institutionType", "স্কুল"),
            eiin = schoolObj.optString("eiin", ""),
            addressBn = schoolObj.optString("addressBn", ""),
            phone = schoolObj.optString("phone", ""),
            principalName = schoolObj.optString("principalName", ""),
            academicYear = schoolObj.optString("academicYear", SchoolDateUtil.currentYearBn())
        )

        val staffUsers = buildList {
            val arr = root.optJSONArray("staffUsers") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val email = o.optString("email").trim().lowercase()
                if (email.isBlank()) continue
                add(
                    UserEntity(
                        userId = o.optString("userId").ifBlank { "USR-${email.hashCode().and(0xFFFF)}" },
                        schoolId = o.optString("schoolId").ifBlank { "SCH-DHAKA-108421" },
                        fullNameBn = o.optString("fullNameBn").ifBlank { email.substringBefore("@") },
                        designationBn = o.optString("designationBn"),
                        mobile = o.optString("mobile"),
                        email = email,
                        roleCode = o.optString("roleCode", RoleManager.ROLE_TEACHER),
                        isActive = o.optBoolean("isActive", true),
                        assignedClassesCsv = o.optString("assignedClassesCsv", "সকল শ্রেণি"),
                        passwordHash = ""
                    )
                )
            }
        }

        val students = buildList {
            val arr = root.optJSONArray("students") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val name = o.optString("nameBn")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    StudentRecord(
                        id = id,
                        registrationNo = o.optString("registrationNo"),
                        abedonNumber = o.optString("abedonNumber"),
                        abedonPin = o.optString("abedonPin"),
                        nameBn = name,
                        roll = o.optInt("roll", 1),
                        className = o.optString("className"),
                        section = o.optString("section", "ক"),
                        shift = o.optString("shift", "প্রভাতি"),
                        academicYear = o.optString("academicYear", schoolProfile.academicYear),
                        dob = o.optString("dob"),
                        gender = o.optString("gender"),
                        bloodGroup = o.optString("bloodGroup"),
                        address = o.optString("address"),
                        birthRegNo = o.optString("birthRegNo"),
                        birthRegPin = o.optString("birthRegPin"),
                        fatherName = o.optString("fatherName"),
                        motherName = o.optString("motherName"),
                        guardianName = o.optString("guardianName"),
                        guardianMobile = o.optString("guardianMobile"),
                        guardianOccupation = o.optString("guardianOccupation"),
                        guardianRelation = o.optString("guardianRelation"),
                        attendancePercent = o.optInt("attendancePercent", 100),
                        monthlyFee = o.optInt("monthlyFee", 600),
                        paidThisMonth = o.optInt("paidThisMonth", 0),
                        totalDue = o.optInt("totalDue", 0),
                        advanceBalance = o.optInt("advanceBalance", 0),
                        waiverAmount = o.optInt("waiverAmount", 0),
                        status = o.optString("status", "সক্রিয়"),
                        admissionDateBn = o.optString("admissionDateBn")
                    )
                )
            }
        }

        val teachers = buildList {
            val arr = root.optJSONArray("teachers") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val name = o.optString("nameBn")
                if (id.isBlank() || name.isBlank()) continue
                val clsArr = o.optJSONArray("assignedClasses") ?: JSONArray()
                val classes = List(clsArr.length()) { idx -> clsArr.optString(idx) }.filter { it.isNotBlank() }
                add(
                    TeacherRecord(
                        id = id,
                        nameBn = name,
                        subjectBn = o.optString("subjectBn"),
                        mobile = o.optString("mobile"),
                        email = o.optString("email"),
                        address = o.optString("address"),
                        assignedClasses = classes,
                        attendancePercent = o.optInt("attendancePercent", 100),
                        salaryAmount = o.optInt("salaryAmount", 20000),
                        salaryStatus = o.optString("salaryStatus", "সক্রিয়"),
                        joiningDate = o.optString("joiningDate"),
                        accountActive = o.optBoolean("accountActive", true),
                        timeInToday = o.optString("timeInToday", "—"),
                        timeOutToday = o.optString("timeOutToday", "—"),
                        todayStatus = runCatching { AttendanceStatus.valueOf(o.optString("todayStatus", "PRESENT")) }
                            .getOrDefault(AttendanceStatus.PRESENT)
                    )
                )
            }
        }

        val routineSlots = buildList {
            val arr = root.optJSONArray("routineSlots") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                if (id.isBlank()) continue
                add(
                    RoutineSlot(
                        id = id,
                        dayBn = o.optString("dayBn"),
                        period = o.optInt("period", 1),
                        timeRange = o.optString("timeRange"),
                        className = o.optString("className"),
                        section = o.optString("section"),
                        subject = o.optString("subject"),
                        teacherName = o.optString("teacherName"),
                        roomNo = o.optString("roomNo"),
                        hasConflict = o.optBoolean("hasConflict", false)
                    )
                )
            }
        }

        val exams = buildList {
            val arr = root.optJSONArray("exams") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val name = o.optString("examName")
                if (id.isBlank() || name.isBlank()) continue
                add(
                    ExamRecord(
                        id = id,
                        examName = name,
                        examType = o.optString("examType", "বার্ষিক"),
                        academicYear = o.optString("academicYear", schoolProfile.academicYear),
                        className = o.optString("className"),
                        examDateBn = o.optString("examDateBn"),
                        status = o.optString("status", "DRAFT"),
                        resultLink = o.optString("resultLink"),
                        linkActive = o.optBoolean("linkActive", true)
                    )
                )
            }
        }

        val receipts = buildList {
            val arr = root.optJSONArray("receipts") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val no = o.optString("receiptNo")
                if (no.isBlank()) continue
                add(
                    FeeReceipt(
                        receiptNo = no,
                        studentId = o.optString("studentId"),
                        studentName = o.optString("studentName"),
                        roll = o.optInt("roll", 1),
                        className = o.optString("className"),
                        monthsBn = o.optString("monthsBn"),
                        feeType = o.optString("feeType"),
                        totalFee = o.optInt("totalFee", 0),
                        paidAmount = o.optInt("paidAmount", 0),
                        remainingDue = o.optInt("remainingDue", 0),
                        waiverAmount = o.optInt("waiverAmount", 0),
                        transactionId = o.optString("transactionId"),
                        method = runCatching { PaymentMethod.valueOf(o.optString("method", "CASH")) }
                            .getOrDefault(PaymentMethod.CASH),
                        dateBn = o.optString("dateBn"),
                        receiverName = o.optString("receiverName"),
                        remarks = o.optString("remarks")
                    )
                )
            }
        }

        val marks = buildList {
            val arr = root.optJSONArray("marks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val studentId = o.optString("studentId")
                if (studentId.isBlank()) continue
                add(
                    MarkEntryRow(
                        studentId = studentId,
                        nameBn = o.optString("nameBn"),
                        roll = o.optInt("roll", 1),
                        examName = o.optString("examName"),
                        subjectName = o.optString("subjectName"),
                        fullMarks = o.optInt("fullMarks", 100),
                        obtainedMarks = o.optInt("obtainedMarks", 0),
                        isDraft = o.optBoolean("isDraft", false)
                    )
                )
            }
        }

        val questions = buildList {
            val arr = root.optJSONArray("questions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val prompt = o.optString("promptBn")
                if (id.isBlank() || prompt.isBlank()) continue
                add(
                    QuestionItem(
                        id = id,
                        type = runCatching { QuestionType.valueOf(o.optString("type", "MCQ")) }
                            .getOrDefault(QuestionType.MCQ),
                        promptBn = prompt,
                        answerBn = o.optString("answerBn"),
                        marks = o.optInt("marks", 1),
                        boardRef = o.optString("boardRef"),
                        subjectBn = o.optString("subjectBn"),
                        className = o.optString("className"),
                        boardName = o.optString("boardName"),
                        yearBn = o.optString("yearBn"),
                        optionA = o.optString("optionA"),
                        optionB = o.optString("optionB"),
                        optionC = o.optString("optionC"),
                        optionD = o.optString("optionD"),
                        sortOrder = o.optInt("sortOrder", i)
                    )
                )
            }
        }

        val certificates = buildList {
            val arr = root.optJSONArray("certificates") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val certNo = o.optString("certNo")
                if (certNo.isBlank()) continue
                add(
                    CertificateRecord(
                        certNo = certNo,
                        typeBn = o.optString("typeBn"),
                        studentId = o.optString("studentId"),
                        studentName = o.optString("studentName"),
                        className = o.optString("className"),
                        dateBn = o.optString("dateBn"),
                        purposeBn = o.optString("purposeBn")
                    )
                )
            }
        }

        val notices = buildList {
            val arr = root.optJSONArray("notices") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id")
                val title = o.optString("titleBn")
                if (id.isBlank() || title.isBlank()) continue
                add(
                    NoticeItem(
                        id = id,
                        titleBn = title,
                        bodyBn = o.optString("bodyBn"),
                        audienceBn = o.optString("audienceBn"),
                        dateBn = o.optString("dateBn"),
                        hasAttachment = o.optBoolean("hasAttachment", false),
                        isPinned = o.optBoolean("isPinned", false)
                    )
                )
            }
        }

        val attendanceRecords = buildList {
            val arr = root.optJSONArray("attendanceRecords") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val key = o.optString("recordKey")
                val studentId = o.optString("studentId")
                val dateKey = o.optString("dateKey")
                if (key.isBlank() || studentId.isBlank() || dateKey.isBlank()) continue
                add(
                    AttendanceRecordEntity(
                        recordKey = key,
                        studentId = studentId,
                        dateKey = dateKey,
                        status = o.optString("status", AttendanceStatus.PRESENT.name),
                        timeIn = o.optString("timeIn", "—"),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                    )
                )
            }
        }

        val settings = buildMap {
            val obj = root.optJSONObject("settings") ?: JSONObject()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, obj.optString(k))
            }
        }

        SchoolBackupData(
            schoolProfile = schoolProfile,
            staffUsers = staffUsers,
            students = students,
            teachers = teachers,
            routineSlots = routineSlots,
            exams = exams,
            receipts = receipts,
            marks = marks,
            questions = questions,
            certificates = certificates,
            notices = notices,
            attendanceRecords = attendanceRecords,
            settings = settings
        )
    }
}
