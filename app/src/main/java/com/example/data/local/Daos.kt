package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
    @Query("SELECT * FROM schools LIMIT 1")
    fun observePrimarySchool(): Flow<SchoolEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchool(school: SchoolEntity)

    @Query("SELECT COUNT(*) FROM schools")
    suspend fun countSchools(): Int
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY full_name_bn ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role_code = :roleCode LIMIT 1")
    suspend fun getUserByRole(roleCode: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR mobile = :identifier OR user_id = :identifier LIMIT 1")
    suspend fun findByIdentifier(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("UPDATE users SET is_active = :active WHERE LOWER(email) = LOWER(:email)")
    suspend fun setUserActiveByEmail(email: String, active: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserEntity>)
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY roll ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudent(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudents(students: List<StudentEntity>)

    @Query("UPDATE students SET paid_this_month = :paidThisMonth, total_due = :totalDue, advance_balance = :advanceBalance, waiver_amount = :waiverAmount WHERE student_id = :studentId")
    suspend fun updateStudentFeeBalance(studentId: String, paidThisMonth: Int, totalDue: Int, advanceBalance: Int = 0, waiverAmount: Int = 0)

    @Query("UPDATE students SET photo_path = :photoPath WHERE student_id = :studentId")
    suspend fun updateStudentPhoto(studentId: String, photoPath: String?)

    @Query("UPDATE students SET sync_state = 'SYNCED', status = 'সক্রিয়' WHERE sync_state != 'SYNCED' AND status != 'অনলাইন আবেদন' AND status != 'প্রত্যাখ্যাত'")
    suspend fun markAllStudentsSynced()

    @Query("DELETE FROM students WHERE student_id = :studentId")
    suspend fun deleteStudentById(studentId: String)
}

@Dao
interface TeacherDao {
    @Query("SELECT * FROM teachers ORDER BY teacher_id ASC")
    fun observeAllTeachers(): Flow<List<TeacherEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeacher(teacher: TeacherEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeachers(teachers: List<TeacherEntity>)

    @Query("UPDATE teachers SET today_status = :status, time_in_today = :timeIn, time_out_today = :timeOut WHERE teacher_id = :teacherId")
    suspend fun updateTeacherAttendance(teacherId: String, status: String, timeIn: String, timeOut: String)

    @Query("UPDATE teachers SET account_active = :active WHERE teacher_id = :teacherId")
    suspend fun setTeacherActive(teacherId: String, active: Boolean)

    @Query("UPDATE teachers SET salary_status = :salaryStatus WHERE teacher_id = :teacherId")
    suspend fun updateSalaryStatus(teacherId: String, salaryStatus: String)

    @Query("DELETE FROM teachers WHERE teacher_id = :teacherId")
    suspend fun deleteTeacher(teacherId: String)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_slots ORDER BY period ASC")
    fun observeAllSlots(): Flow<List<RoutineSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(slot: RoutineSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<RoutineSlotEntity>)

    @Query("DELETE FROM routine_slots WHERE slot_id = :slotId")
    suspend fun deleteSlot(slotId: String)
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY created_at_ms DESC")
    fun observeAllExams(): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: ExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExams(exams: List<ExamEntity>)
}

@Dao
interface FeeReceiptDao {
    @Query("SELECT * FROM fee_receipts ORDER BY created_at_ms DESC")
    fun observeAllReceipts(): Flow<List<FeeReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: FeeReceiptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipts(receipts: List<FeeReceiptEntity>)

    @Query("UPDATE fee_receipts SET student_id = :newId WHERE student_id = :oldId")
    suspend fun updateStudentId(oldId: String, newId: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records WHERE date_key = :dateKey ORDER BY updated_at_ms DESC")
    fun observeAttendanceForDate(dateKey: String): Flow<List<AttendanceRecordEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY date_key DESC, updated_at_ms DESC")
    fun observeAllAttendanceRecords(): Flow<List<AttendanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<AttendanceRecordEntity>)

    @Query("UPDATE attendance_records SET student_id = :newId WHERE student_id = :oldId")
    suspend fun updateStudentId(oldId: String, newId: String)
}

@Dao
interface MarkEntryDao {
    @Query("SELECT * FROM mark_entries ORDER BY roll ASC")
    fun observeAllMarks(): Flow<List<MarkEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMark(mark: MarkEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarks(marks: List<MarkEntryEntity>)

    @Query("UPDATE mark_entries SET student_id = :newId WHERE student_id = :oldId")
    suspend fun updateStudentId(oldId: String, newId: String)
}

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions ORDER BY sort_order ASC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(question: QuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE question_id = :questionId")
    suspend fun deleteQuestion(questionId: String)
}

@Dao
interface CertificateDao {
    @Query("SELECT * FROM certificates ORDER BY created_at_ms DESC")
    fun observeAllCertificates(): Flow<List<CertificateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificate(certificate: CertificateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCertificates(certificates: List<CertificateEntity>)

    @Query("UPDATE certificates SET student_id = :newId WHERE student_id = :oldId")
    suspend fun updateStudentId(oldId: String, newId: String)
}

@Dao
interface NoticeDao {
    @Query("SELECT * FROM notices ORDER BY is_pinned DESC, created_at_ms DESC")
    fun observeAllNotices(): Flow<List<NoticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotice(notice: NoticeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotices(notices: List<NoticeEntity>)

    @Query("DELETE FROM notices WHERE notice_id = :noticeId")
    suspend fun deleteNotice(noticeId: String)
}

@Dao
interface SmsLogDao {
    @Query("SELECT * FROM sms_logs ORDER BY created_at_ms DESC")
    fun observeAllSmsLogs(): Flow<List<SmsLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLog(log: SmsLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSmsLogs(logs: List<SmsLogEntity>)
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings")
    fun observeAllSettings(): Flow<List<AppSettingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: AppSettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: List<AppSettingEntity>)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY created_at_ms DESC")
    fun observeQueue(): Flow<List<SyncQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status_bn = 'সিঙ্ক সম্পন্ন'")
    suspend fun markAllSynced()
}
