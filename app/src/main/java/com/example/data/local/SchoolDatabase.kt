package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SchoolEntity::class,
        UserEntity::class,
        StudentEntity::class,
        TeacherEntity::class,
        RoutineSlotEntity::class,
        ExamEntity::class,
        FeeReceiptEntity::class,
        AttendanceRecordEntity::class,
        MarkEntryEntity::class,
        QuestionEntity::class,
        CertificateEntity::class,
        NoticeEntity::class,
        SmsLogEntity::class,
        AppSettingEntity::class,
        SyncQueueEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class SchoolDatabase : RoomDatabase() {
    abstract fun schoolDao(): SchoolDao
    abstract fun userDao(): UserDao
    abstract fun studentDao(): StudentDao
    abstract fun teacherDao(): TeacherDao
    abstract fun routineDao(): RoutineDao
    abstract fun examDao(): ExamDao
    abstract fun feeReceiptDao(): FeeReceiptDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun markEntryDao(): MarkEntryDao
    abstract fun questionDao(): QuestionDao
    abstract fun certificateDao(): CertificateDao
    abstract fun noticeDao(): NoticeDao
    abstract fun smsLogDao(): SmsLogDao
    abstract fun appSettingDao(): AppSettingDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var INSTANCE: SchoolDatabase? = null

        fun getInstance(context: Context): SchoolDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SchoolDatabase::class.java,
                    "school_manage_local.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
