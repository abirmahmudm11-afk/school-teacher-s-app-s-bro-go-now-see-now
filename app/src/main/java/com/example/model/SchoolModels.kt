package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

enum class AppThemeMode(val labelBn: String) {
    SYSTEM("সিস্টেম অটো (Dynamic)"),
    LIGHT("লাইট মোড"),
    DARK("ডার্ক মোড");

    fun resolveDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

enum class FirestoreUserRole(val labelBn: String) {
    ADMIN("অ্যাডমিন"),
    TEACHER("শিক্ষক"),
    STUDENT("শিক্ষার্থী")
}

@Keep
@IgnoreExtraProperties
data class SchoolUserProfile(
    val uid: String = "",
    val schoolId: String = "SCH-DHAKA-108421",
    val email: String = "",
    val displayName: String = "",
    val role: String = FirestoreUserRole.STUDENT.name,
    val roleCode: String = "STUDENT",
    val studentId: String = "",
    val assignedClasses: List<String> = emptyList(),
    val isActive: Boolean = true,
    val updatedAt: Timestamp? = null
)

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
        staffNameBn = "সুপার অ্যাডমিন",
        designationBn = "প্রতিষ্ঠাতা ও অ্যাডমিন",
        badgeCode = "ADMIN"
    ),
    PRINCIPAL(
        titleBn = "প্রধান শিক্ষক",
        subtitleBn = "শিক্ষা ও ফলাফল অনুমোদন",
        staffNameBn = "প্রধান শিক্ষক",
        designationBn = "প্রধান শিক্ষক",
        badgeCode = "HEAD"
    ),
    OFFICE(
        titleBn = "অফিস সহকারী",
        subtitleBn = "ভর্তি, শিক্ষার্থী ও রসিদ",
        staffNameBn = "অফিস সহকারী",
        designationBn = "অফিস অ্যাডমিন",
        badgeCode = "OFFICE"
    ),
    ACCOUNTANT(
        titleBn = "হিসাবরক্ষক",
        subtitleBn = "বেতন আদায়, বকেয়া ও আয়-ব্যয়",
        staffNameBn = "হিসাবরক্ষক",
        designationBn = "প্রধান হিসাবরক্ষক",
        badgeCode = "ACCNT"
    ),
    TEACHER(
        titleBn = "শিক্ষক",
        subtitleBn = "নির্ধারিত শ্রেণি, হাজিরা ও নম্বর",
        staffNameBn = "শিক্ষক",
        designationBn = "সহকারী শিক্ষক",
        badgeCode = "TEACH"
    ),
    CUSTOM_STAFF(
        titleBn = "কাস্টম স্টাফ",
        subtitleBn = "নির্ধারিত অনুমোদিত অনুমতি",
        staffNameBn = "কাস্টম স্টাফ",
        designationBn = "স্টাফ সদস্য",
        badgeCode = "STAFF"
    ),
    STUDENT(
        titleBn = "শিক্ষার্থী",
        subtitleBn = "নিজস্ব হাজিরা, রুটিন ও ফলাফল",
        staffNameBn = "শিক্ষার্থী",
        designationBn = "নিবন্ধিত শিক্ষার্থী",
        badgeCode = "STUDENT"
    );

    val isTeacherOnly: Boolean get() = this == TEACHER
    val isStudentOnly: Boolean get() = this == STUDENT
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
    SYNC_QUEUE("অফলাইন ও সিঙ্ক স্ট্যাটাস"),
    ABOUT("অ্যাপ সম্পর্কে")
}

enum class AttendanceStatus(val labelBn: String) {
    PRESENT("উপস্থিত"),
    ABSENT("অনুপস্থিত"),
    LATE("দেরিতে")
}

enum class PaymentMethod(val labelBn: String) {
    CASH("নগদ (Cash)"),
    BKASH("বিকাশ (bKash)"),
    NAGAD("নগদ (Nagad)")
}

enum class FeeStatus(val labelBn: String) {
    PAID("পরিশোধিত"),
    PARTIAL("আংশিক"),
    DUE("বকেয়া")
}

data class StudentRecord(
    val id: String,
    val registrationNo: String,
    val abedonNumber: String = "",
    val abedonPin: String = "",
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
    val advanceBalance: Int = 0,
    val waiverAmount: Int = 0,
    val status: String = "সক্রিয়",
    val admissionDateBn: String = "",
    val photoPath: String? = null,
    val birthCertPhotoPath: String? = null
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
    val email: String = "",
    val address: String = "",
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
    val roomNo: String = "",
    val hasConflict: Boolean = false
)

data class ClassConfig(
    val className: String,
    val enabled: Boolean = true,
    val sections: List<String> = listOf("ক", "খ"),
    val capacity: Int = 45,
    val shift: String = "প্রভাতি",
    val monthlyFee: Int = 700,
    val admissionFee: Int = 2500,
    val examFee: Int = 400
)

data class ExamRecord(
    val id: String,
    val examName: String,
    val examType: String = "বার্ষিক",
    val academicYear: String = "২০২৬",
    val className: String = "",
    val examDateBn: String = "",
    val status: String = "DRAFT", // DRAFT or PUBLISHED
    val resultLink: String = "",
    val linkActive: Boolean = true
) {
    val isPublished: Boolean get() = status == "PUBLISHED"
}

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
    val waiverAmount: Int = 0,
    val transactionId: String = "",
    val method: PaymentMethod,
    val dateBn: String,
    val receiverName: String,
    val remarks: String
)

data class MarkEntryRow(
    val studentId: String,
    val nameBn: String,
    val roll: Int,
    val examName: String = "",
    val subjectName: String = "",
    val fullMarks: Int = 100,
    val obtainedMarks: Int,
    val isDraft: Boolean = false
) {
    val percent: Int
        get() = if (fullMarks > 0) (obtainedMarks * 100) / fullMarks else 0

    val gpaValue: Double
        get() = when {
            percent >= 80 -> 5.0
            percent >= 70 -> 4.0
            percent >= 60 -> 3.5
            percent >= 50 -> 3.0
            percent >= 40 -> 2.0
            percent >= 33 -> 1.0
            else -> 0.0
        }

    val gpa: String
        get() = when {
            percent >= 80 -> "৫.০০"
            percent >= 70 -> "৪.০০"
            percent >= 60 -> "৩.৫০"
            percent >= 50 -> "৩.০০"
            percent >= 40 -> "২.০০"
            percent >= 33 -> "১.০০"
            else -> "০.০০"
        }

    val grade: String
        get() = when {
            percent >= 80 -> "A+"
            percent >= 70 -> "A"
            percent >= 60 -> "A-"
            percent >= 50 -> "B"
            percent >= 40 -> "C"
            percent >= 33 -> "D"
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
    val subjectBn: String = "",
    val className: String = "",
    val boardName: String = "",
    val yearBn: String = "২০২৬",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val sortOrder: Int = 0
)

data class CertificateRecord(
    val certNo: String,
    val typeBn: String,
    val studentId: String,
    val studentName: String,
    val className: String,
    val dateBn: String,
    val purposeBn: String = ""
)

data class NoticeItem(
    val id: String,
    val titleBn: String,
    val bodyBn: String,
    val audienceBn: String,
    val dateBn: String,
    val hasAttachment: Boolean,
    val isPinned: Boolean = false
)

data class SmsLogItem(
    val id: String,
    val templateBn: String,
    val recipientBn: String,
    val messageBody: String = "",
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
    val nameBn: String = "আমার বিদ্যালয়",
    val institutionType: String = "স্কুল",
    val eiin: String = "",
    val addressBn: String = "",
    val phone: String = "",
    val principalName: String = "",
    val academicYear: String = "২০২৬",
    val logoPath: String? = null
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
