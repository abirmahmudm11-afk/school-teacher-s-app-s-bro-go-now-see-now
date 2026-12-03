package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "schools")
data class SchoolEntity(
    @PrimaryKey
    @ColumnInfo(name = "school_id")
    val schoolId: String,
    @ColumnInfo(name = "name_bn")
    val nameBn: String,
    @ColumnInfo(name = "institution_type")
    val institutionType: String = "স্কুল",
    @ColumnInfo(name = "eiin")
    val eiin: String,
    @ColumnInfo(name = "address_bn")
    val addressBn: String,
    @ColumnInfo(name = "phone")
    val phone: String,
    @ColumnInfo(name = "principal_name")
    val principalName: String,
    @ColumnInfo(name = "academic_year")
    val academicYear: String,
    @ColumnInfo(name = "logo_path")
    val logoPath: String? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "users",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["school_id"],
            childColumns = ["school_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["school_id"]), Index(value = ["mobile"]), Index(value = ["email"])]
)
data class UserEntity(
    @PrimaryKey
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "school_id")
    val schoolId: String,
    @ColumnInfo(name = "full_name_bn")
    val fullNameBn: String,
    @ColumnInfo(name = "designation_bn")
    val designationBn: String,
    @ColumnInfo(name = "mobile")
    val mobile: String,
    @ColumnInfo(name = "email")
    val email: String = "",
    @ColumnInfo(name = "role_code")
    val roleCode: String,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,
    @ColumnInfo(name = "assigned_classes_csv")
    val assignedClassesCsv: String = "",
    @ColumnInfo(name = "password_hash")
    val passwordHash: String,
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = SchoolEntity::class,
            parentColumns = ["school_id"],
            childColumns = ["school_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["school_id"]),
        Index(value = ["registration_number"], unique = true),
        Index(value = ["class_name", "section", "roll"])
    ]
)
data class StudentEntity(
    @PrimaryKey
    @ColumnInfo(name = "student_id")
    val studentId: String,
    @ColumnInfo(name = "school_id")
    val schoolId: String,
    @ColumnInfo(name = "registration_number")
    val registrationNumber: String,
    @ColumnInfo(name = "abedon_number")
    val abedonNumber: String = "",
    @ColumnInfo(name = "abedon_pin")
    val abedonPin: String = "",
    @ColumnInfo(name = "name_bn")
    val nameBn: String,
    @ColumnInfo(name = "roll")
    val roll: Int,
    @ColumnInfo(name = "class_name")
    val className: String,
    @ColumnInfo(name = "section")
    val section: String,
    @ColumnInfo(name = "shift")
    val shift: String,
    @ColumnInfo(name = "academic_year")
    val academicYear: String,
    @ColumnInfo(name = "dob")
    val dob: String,
    @ColumnInfo(name = "gender")
    val gender: String,
    @ColumnInfo(name = "blood_group")
    val bloodGroup: String,
    @ColumnInfo(name = "address")
    val address: String,
    @ColumnInfo(name = "jonmo_nibondhon_number")
    val jonmoNibondhonNumber: String,
    @ColumnInfo(name = "jonmo_nibondhon_pin")
    val jonmoNibondhonPin: String = "",
    @ColumnInfo(name = "father_name")
    val fatherName: String,
    @ColumnInfo(name = "mother_name")
    val motherName: String,
    @ColumnInfo(name = "guardian_name")
    val guardianName: String,
    @ColumnInfo(name = "guardian_mobile")
    val guardianMobile: String,
    @ColumnInfo(name = "guardian_occupation")
    val guardianOccupation: String,
    @ColumnInfo(name = "guardian_relation")
    val guardianRelation: String,
    @ColumnInfo(name = "attendance_percent")
    val attendancePercent: Int,
    @ColumnInfo(name = "monthly_fee")
    val monthlyFee: Int,
    @ColumnInfo(name = "paid_this_month")
    val paidThisMonth: Int,
    @ColumnInfo(name = "total_due")
    val totalDue: Int,
    @ColumnInfo(name = "advance_balance")
    val advanceBalance: Int = 0,
    @ColumnInfo(name = "waiver_amount")
    val waiverAmount: Int = 0,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "admission_date_bn")
    val admissionDateBn: String = "",
    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,
    @ColumnInfo(name = "birth_cert_photo_path")
    val birthCertPhotoPath: String? = null,
    @ColumnInfo(name = "sync_state")
    val syncState: String = "SYNCED"
)

@Entity(tableName = "teachers")
data class TeacherEntity(
    @PrimaryKey
    @ColumnInfo(name = "teacher_id")
    val teacherId: String,
    @ColumnInfo(name = "name_bn")
    val nameBn: String,
    @ColumnInfo(name = "subject_bn")
    val subjectBn: String,
    @ColumnInfo(name = "mobile")
    val mobile: String,
    @ColumnInfo(name = "email")
    val email: String = "",
    @ColumnInfo(name = "address")
    val address: String = "",
    @ColumnInfo(name = "assigned_classes_csv")
    val assignedClassesCsv: String,
    @ColumnInfo(name = "attendance_percent")
    val attendancePercent: Int,
    @ColumnInfo(name = "salary_amount")
    val salaryAmount: Int,
    @ColumnInfo(name = "salary_status")
    val salaryStatus: String,
    @ColumnInfo(name = "joining_date")
    val joiningDate: String,
    @ColumnInfo(name = "account_active")
    val accountActive: Boolean,
    @ColumnInfo(name = "time_in_today")
    val timeInToday: String,
    @ColumnInfo(name = "time_out_today")
    val timeOutToday: String,
    @ColumnInfo(name = "today_status")
    val todayStatus: String,
    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null
)

@Entity(tableName = "routine_slots")
data class RoutineSlotEntity(
    @PrimaryKey
    @ColumnInfo(name = "slot_id")
    val slotId: String,
    @ColumnInfo(name = "day_bn")
    val dayBn: String,
    @ColumnInfo(name = "period")
    val period: Int,
    @ColumnInfo(name = "time_range")
    val timeRange: String,
    @ColumnInfo(name = "class_name")
    val className: String,
    @ColumnInfo(name = "section")
    val section: String,
    @ColumnInfo(name = "subject")
    val subject: String,
    @ColumnInfo(name = "teacher_name")
    val teacherName: String,
    @ColumnInfo(name = "room_no")
    val roomNo: String = "",
    @ColumnInfo(name = "has_conflict")
    val hasConflict: Boolean
)

@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey
    @ColumnInfo(name = "exam_id")
    val examId: String,
    @ColumnInfo(name = "exam_name")
    val examName: String,
    @ColumnInfo(name = "exam_type")
    val examType: String,
    @ColumnInfo(name = "academic_year")
    val academicYear: String,
    @ColumnInfo(name = "class_name")
    val className: String,
    @ColumnInfo(name = "exam_date_bn")
    val examDateBn: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "result_link")
    val resultLink: String,
    @ColumnInfo(name = "link_active")
    val linkActive: Boolean = true,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "fee_receipts")
data class FeeReceiptEntity(
    @PrimaryKey
    @ColumnInfo(name = "receipt_no")
    val receiptNo: String,
    @ColumnInfo(name = "student_id")
    val studentId: String,
    @ColumnInfo(name = "student_name")
    val studentName: String,
    @ColumnInfo(name = "roll")
    val roll: Int,
    @ColumnInfo(name = "class_name")
    val className: String,
    @ColumnInfo(name = "months_bn")
    val monthsBn: String,
    @ColumnInfo(name = "fee_type")
    val feeType: String,
    @ColumnInfo(name = "total_fee")
    val totalFee: Int,
    @ColumnInfo(name = "paid_amount")
    val paidAmount: Int,
    @ColumnInfo(name = "remaining_due")
    val remainingDue: Int,
    @ColumnInfo(name = "waiver_amount")
    val waiverAmount: Int = 0,
    @ColumnInfo(name = "transaction_id")
    val transactionId: String = "",
    @ColumnInfo(name = "method")
    val method: String,
    @ColumnInfo(name = "date_bn")
    val dateBn: String,
    @ColumnInfo(name = "receiver_name")
    val receiverName: String,
    @ColumnInfo(name = "remarks")
    val remarks: String,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "attendance_records")
data class AttendanceRecordEntity(
    @PrimaryKey
    @ColumnInfo(name = "record_key")
    val recordKey: String,
    @ColumnInfo(name = "student_id")
    val studentId: String,
    @ColumnInfo(name = "date_key")
    val dateKey: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "time_in")
    val timeIn: String,
    @ColumnInfo(name = "updated_at_ms")
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "mark_entries")
data class MarkEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "entry_key")
    val entryKey: String,
    @ColumnInfo(name = "student_id")
    val studentId: String,
    @ColumnInfo(name = "name_bn")
    val nameBn: String,
    @ColumnInfo(name = "roll")
    val roll: Int,
    @ColumnInfo(name = "exam_name")
    val examName: String,
    @ColumnInfo(name = "subject_name")
    val subjectName: String,
    @ColumnInfo(name = "full_marks")
    val fullMarks: Int,
    @ColumnInfo(name = "obtained_marks")
    val obtainedMarks: Int,
    @ColumnInfo(name = "is_draft")
    val isDraft: Boolean
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey
    @ColumnInfo(name = "question_id")
    val questionId: String,
    @ColumnInfo(name = "type")
    val type: String,
    @ColumnInfo(name = "prompt_bn")
    val promptBn: String,
    @ColumnInfo(name = "answer_bn")
    val answerBn: String,
    @ColumnInfo(name = "marks")
    val marks: Int,
    @ColumnInfo(name = "board_ref")
    val boardRef: String,
    @ColumnInfo(name = "subject_bn")
    val subjectBn: String = "",
    @ColumnInfo(name = "class_name")
    val className: String = "",
    @ColumnInfo(name = "board_name")
    val boardName: String = "",
    @ColumnInfo(name = "year_bn")
    val yearBn: String = "২০২৬",
    @ColumnInfo(name = "option_a")
    val optionA: String = "",
    @ColumnInfo(name = "option_b")
    val optionB: String = "",
    @ColumnInfo(name = "option_c")
    val optionC: String = "",
    @ColumnInfo(name = "option_d")
    val optionD: String = "",
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int
)

@Entity(tableName = "certificates")
data class CertificateEntity(
    @PrimaryKey
    @ColumnInfo(name = "cert_no")
    val certNo: String,
    @ColumnInfo(name = "type_bn")
    val typeBn: String,
    @ColumnInfo(name = "student_id")
    val studentId: String,
    @ColumnInfo(name = "student_name")
    val studentName: String,
    @ColumnInfo(name = "class_name")
    val className: String,
    @ColumnInfo(name = "date_bn")
    val dateBn: String,
    @ColumnInfo(name = "purpose_bn")
    val purposeBn: String = "",
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "notices")
data class NoticeEntity(
    @PrimaryKey
    @ColumnInfo(name = "notice_id")
    val noticeId: String,
    @ColumnInfo(name = "title_bn")
    val titleBn: String,
    @ColumnInfo(name = "body_bn")
    val bodyBn: String,
    @ColumnInfo(name = "audience_bn")
    val audienceBn: String,
    @ColumnInfo(name = "date_bn")
    val dateBn: String,
    @ColumnInfo(name = "has_attachment")
    val hasAttachment: Boolean,
    @ColumnInfo(name = "is_pinned")
    val isPinned: Boolean = false,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "sms_logs")
data class SmsLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "sms_id")
    val smsId: String,
    @ColumnInfo(name = "template_bn")
    val templateBn: String,
    @ColumnInfo(name = "recipient_bn")
    val recipientBn: String,
    @ColumnInfo(name = "message_body")
    val messageBody: String = "",
    @ColumnInfo(name = "count")
    val count: Int,
    @ColumnInfo(name = "status_bn")
    val statusBn: String,
    @ColumnInfo(name = "time_bn")
    val timeBn: String,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "setting_key")
    val settingKey: String,
    @ColumnInfo(name = "setting_value")
    val settingValue: String
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey
    @ColumnInfo(name = "operation_id")
    val operationId: String,
    @ColumnInfo(name = "entity_type")
    val entityType: String,
    @ColumnInfo(name = "detail_bn")
    val detailBn: String,
    @ColumnInfo(name = "status_bn")
    val statusBn: String,
    @ColumnInfo(name = "created_at_label")
    val createdAtLabel: String,
    @ColumnInfo(name = "created_at_ms")
    val createdAtMs: Long = System.currentTimeMillis()
)
