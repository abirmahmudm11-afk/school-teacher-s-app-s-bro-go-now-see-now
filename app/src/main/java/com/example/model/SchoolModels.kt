package com.example.model

enum class UserRole(
    val titleBn: String,
    val subtitleBn: String,
    val staffNameBn: String,
    val designationBn: String,
    val badgeCode: String
) {
    SUPER_ADMIN(
        titleBn = "সুপার অ্যাডমিন",
        subtitleBn = "প্রতিষ্ঠান মালিক • পূর্ণ নিয়ন্ত্রণ",
        staffNameBn = "মোঃ রফিকুল ইসলাম",
        designationBn = "প্রতিষ্ঠাতা ও অ্যাডমিন",
        badgeCode = "ADMIN"
    ),
    PRINCIPAL(
        titleBn = "প্রধান শিক্ষক",
        subtitleBn = "শিক্ষা ও ফলাফল অনুমোদন",
        staffNameBn = "ড. সালমা খাতুন",
        designationBn = "প্রধান শিক্ষক",
        badgeCode = "HEAD"
    ),
    OFFICE(
        titleBn = "অফিস সহকারী",
        subtitleBn = "ভর্তি, শিক্ষার্থী ও রসিদ",
        staffNameBn = "তানভীর আহমেদ",
        designationBn = "অফিস অ্যাডমিন",
        badgeCode = "OFFICE"
    ),
    ACCOUNTANT(
        titleBn = "হিসাবরক্ষক",
        subtitleBn = "বেতন আদায়, বকেয়া ও আয়-ব্যয়",
        staffNameBn = "কামরুল হাসান",
        designationBn = "প্রধান হিসাবরক্ষক",
        badgeCode = "ACCNT"
    ),
    TEACHER(
        titleBn = "শিক্ষক",
        subtitleBn = "নির্ধারিত শ্রেণি, হাজিরা ও নম্বর",
        staffNameBn = "ফারজানা ইয়াসমিন",
        designationBn = "সহকারী শিক্ষক (গণিত ও বিজ্ঞান)",
        badgeCode = "TEACH"
    ),
    CUSTOM_STAFF(
        titleBn = "কাস্টম স্টাফ",
        subtitleBn = "নির্ধারিত অনুমোদিত অনুমতি",
        staffNameBn = "মাহমুদুল হক",
        designationBn = "পরীক্ষা ও সনদ সমন্বয়ক",
        badgeCode = "STAFF"
    );

    val isTeacherOnly: Boolean get() = this == TEACHER
    val canAccessAdmission: Boolean get() = this in setOf(SUPER_ADMIN, PRINCIPAL, OFFICE)
    val canAccessFees: Boolean get() = this in setOf(SUPER_ADMIN, OFFICE, ACCOUNTANT)
    val canPublishResults: Boolean get() = this in setOf(SUPER_ADMIN, PRINCIPAL)
    val canManageTeachers: Boolean get() = this in setOf(SUPER_ADMIN, PRINCIPAL)
    val canManageSettings: Boolean get() = this == SUPER_ADMIN
}

enum class MainTab(val labelBn: String) {
    DASHBOARD("ড্যাশবোর্ড"),
    STUDENTS("শিক্ষার্থী"),
    ATTENDANCE("হাজিরা"),
    FEES("ফি ও হিসাব"),
    MARKS("নম্বর এন্ট্রি"),
    QUESTIONS("প্রশ্ন ও রুটিন"),
    MORE("আরও")
}

enum class SubScreen(val titleBn: String) {
    NONE(""),
    ADMISSION_WIZARD("নতুন শিক্ষার্থী ভর্তি"),
    STUDENT_PROFILE("শিক্ষার্থীর পূর্ণ প্রোফাইল"),
    TEACHER_MANAGEMENT("শিক্ষক ব্যবস্থাপনা"),
    CLASS_ROUTINE("শ্রেণি, শাখা ও রুটিন"),
    MARKS_ENTRY("বিষয়ভিত্তিক নম্বর এন্ট্রি"),
    RESULT_PUBLICATION("ফলাফল প্রকাশ ও মার্কশিট"),
    QUESTION_PAPER("প্রশ্নপত্র জেনারেটর"),
    CERTIFICATE_GENERATOR("প্রত্যয়নপত্র ও সনদ"),
    NOTICE_SMS("নোটিশ ও এসএমএস"),
    REPORTS_HUB("সকল রিপোর্ট ও এক্সপোর্ট"),
    SETTINGS_PERMISSIONS("প্রতিষ্ঠান সেটিংস ও অনুমতি"),
    SYNC_QUEUE("অফলাইন ও সিঙ্ক স্ট্যাটাস")
}

enum class UiPreviewMode(val labelBn: String) {
    NORMAL("স্বাভাবিক"),
    LOADING("লোডিং"),
    OFFLINE("অফলাইন"),
    EMPTY("খালি অবস্থা")
}

enum class AttendanceStatus(val labelBn: String) {
    PRESENT("উপস্থিত"),
    ABSENT("অনুপস্থিত"),
    LATE("দেরিতে")
}

enum class PaymentMethod(val labelBn: String) {
    CASH("নগদ (Cash)"),
    BKASH("বিকাশ (ম্যানুয়াল)"),
    NAGAD("নগদ (ম্যানুয়াল)")
}

enum class FeeStatus(val labelBn: String) {
    PAID("পরিশোধিত"),
    PARTIAL("আংশিক"),
    DUE("বকেয়া")
}

data class StudentRecord(
    val id: String,
    val registrationNo: String,
    val nameBn: String,
    val roll: Int,
    val className: String,
    val section: String,
    val shift: String,
    val academicYear: String,
    val dob: String,
    val gender: String,
    val bloodGroup: String,
    val address: String,
    val birthRegNo: String,
    val birthRegPin: String = "",
    val fatherName: String,
    val motherName: String,
    val guardianName: String,
    val guardianMobile: String,
    val guardianOccupation: String,
    val guardianRelation: String,
    val attendancePercent: Int,
    val monthlyFee: Int,
    val paidThisMonth: Int,
    val totalDue: Int,
    val status: String = "সক্রিয়",
    val photoPath: String? = null
) {
    val feeStatus: FeeStatus
        get() = when {
            totalDue <= 0 -> FeeStatus.PAID
            paidThisMonth > 0 -> FeeStatus.PARTIAL
            else -> FeeStatus.DUE
        }
}

data class LiveAttendanceLog(
    val studentId: String = "",
    val studentName: String,
    val roll: Int,
    val className: String,
    val section: String,
    val timeIn: String,
    val status: AttendanceStatus
)

data class TeacherRecord(
    val id: String,
    val nameBn: String,
    val subjectBn: String,
    val mobile: String,
    val assignedClasses: List<String>,
    val attendancePercent: Int,
    val salaryAmount: Int,
    val salaryStatus: String,
    val joiningDate: String,
    val accountActive: Boolean,
    val timeInToday: String,
    val timeOutToday: String,
    val todayStatus: AttendanceStatus,
    val photoPath: String? = null
)

data class RoutineSlot(
    val id: String,
    val dayBn: String,
    val period: Int,
    val timeRange: String,
    val className: String,
    val section: String,
    val subject: String,
    val teacherName: String,
    val hasConflict: Boolean = false
)

data class FeeReceipt(
    val receiptNo: String,
    val studentId: String,
    val studentName: String,
    val roll: Int,
    val className: String,
    val monthsBn: String,
    val feeType: String,
    val totalFee: Int,
    val paidAmount: Int,
    val remainingDue: Int,
    val method: PaymentMethod,
    val dateBn: String,
    val receiverName: String,
    val remarks: String
)

data class MarkEntryRow(
    val studentId: String,
    val nameBn: String,
    val roll: Int,
    val examName: String = "বার্ষিক পরীক্ষা ২০২৬",
    val subjectName: String = "গণিত",
    val fullMarks: Int = 100,
    val obtainedMarks: Int,
    val isDraft: Boolean = false
) {
    val gpa: String
        get() = when {
            obtainedMarks >= 80 -> "৫.০০"
            obtainedMarks >= 70 -> "৪.০০"
            obtainedMarks >= 60 -> "৩.৫০"
            obtainedMarks >= 50 -> "৩.০০"
            obtainedMarks >= 40 -> "২.০০"
            obtainedMarks >= 33 -> "১.০০"
            else -> "০.০০"
        }

    val grade: String
        get() = when {
            obtainedMarks >= 80 -> "A+"
            obtainedMarks >= 70 -> "A"
            obtainedMarks >= 60 -> "A-"
            obtainedMarks >= 50 -> "B"
            obtainedMarks >= 40 -> "C"
            obtainedMarks >= 33 -> "D"
            else -> "F"
        }
}

enum class QuestionType(val labelBn: String) {
    MCQ("বহুনির্বাচনি (MCQ)"),
    SHORT("সংক্ষিপ্ত প্রশ্ন"),
    ESSAY("রচনামূলক প্রশ্ন")
}

data class QuestionItem(
    val id: String,
    val type: QuestionType,
    val promptBn: String,
    val answerBn: String,
    val marks: Int,
    val boardRef: String = "",
    val sortOrder: Int = 0
)

data class CertificateRecord(
    val certNo: String,
    val typeBn: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val dateBn: String
)

data class NoticeItem(
    val id: String,
    val titleBn: String,
    val bodyBn: String,
    val audienceBn: String,
    val dateBn: String,
    val hasAttachment: Boolean
)

data class SmsLogItem(
    val id: String,
    val templateBn: String,
    val recipientBn: String,
    val count: Int,
    val statusBn: String,
    val timeBn: String
)

data class SyncQueueItem(
    val id: String,
    val typeBn: String,
    val detailBn: String,
    val statusBn: String,
    val createdAt: String
)

data class SchoolProfile(
    val nameBn: String = "আদর্শ বিদ্যাপীঠ, ঢাকা",
    val eiin: String = "১০৮৪২১",
    val addressBn: String = "মিরপুর-১০, ঢাকা-১২১৬",
    val phone: String = "০১৭১১-২২৩৩৪৪",
    val principalName: String = "ড. সালমা খাতুন",
    val academicYear: String = "২০২৬"
)

data class DocumentPreviewData(
    val title: String,
    val subtitle: String,
    val filePrefix: String,
    val badge: String,
    val lines: List<Pair<String, String>>,
    val bodyParagraph: String? = null,
    val footerLeft: String = "বিদ্যালয়ের সিল",
    val footerRight: String = "প্রধান শিক্ষকের স্বাক্ষর"
)
