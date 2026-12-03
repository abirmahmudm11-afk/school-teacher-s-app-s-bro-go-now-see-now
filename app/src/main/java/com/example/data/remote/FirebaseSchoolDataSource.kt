package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.auth.UnauthorizedStaffException
import com.example.data.local.AttendanceRecordEntity
import com.example.data.local.UserEntity
import com.example.model.*
import com.example.security.RoleManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

enum class FirestoreOperationType { CREATE, UPDATE, DELETE, LIST, GET, WRITE }

@Keep
@IgnoreExtraProperties
data class StaffAllowlistDto(
    val schoolId: String = "SCH-DHAKA-108421",
    val email: String = "",
    val fullNameBn: String = "",
    val designationBn: String = "",
    val mobile: String = "",
    val roleCode: String = RoleManager.ROLE_TEACHER,
    val isActive: Boolean = true,
    val assignedClasses: List<String> = emptyList()
)

data class RemoteSyncSnapshot(
    val schoolProfile: SchoolProfile? = null,
    val isResultPublished: Boolean? = null,
    val staffUsers: List<UserEntity>? = null,
    val students: List<StudentRecord>? = null,
    val teachers: List<TeacherRecord>? = null,
    val exams: List<ExamRecord>? = null,
    val receipts: List<FeeReceipt>? = null,
    val marks: List<MarkEntryRow>? = null,
    val notices: List<NoticeItem>? = null,
    val routineSlots: List<RoutineSlot>? = null,
    val questions: List<QuestionItem>? = null,
    val certificates: List<CertificateRecord>? = null,
    val attendanceRecords: List<AttendanceRecordEntity>? = null,
    val settings: Map<String, String>? = null
)

class FirebaseSchoolDataSource(private val context: Context) {
    companion object {
        private const val TAG = "FirebaseSchoolDataSource"
        const val DEFAULT_SCHOOL_ID = "SCH-DHAKA-108421"

        val BOOTSTRAP_ADMIN_EMAILS = setOf(
            "abirmahmudm116@gmail.com",
            "abirmahmudm11@gmail.com",
            "astrax27020@gmail.com"
        )

        val BOOTSTRAP_TEACHER_EMAILS = setOf(
            "jahidul08c@gmail.com"
        )
    }

    private val db: FirebaseFirestore by lazy {
        val dbId = context.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    private val activeListeners = mutableListOf<ListenerRegistration>()

    fun requireUserId(): String =
        Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন অবস্থায় নেই (uid missing)")

    fun stopListening() {
        activeListeners.forEach { reg ->
            runCatching { reg.remove() }
        }
        activeListeners.clear()
    }

    fun handleFirestoreError(
        exception: Exception,
        operationType: FirestoreOperationType,
        path: String
    ) {
        val user = Firebase.auth.currentUser
        val code = (exception as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"
        val json = JSONObject().apply {
            put("error", exception.localizedMessage ?: exception.toString())
            put("code", code)
            put("operationType", operationType.name)
            put("path", path)
            put("uid", user?.uid ?: "null")
            put("email", user?.email ?: "null")
        }
        Log.e("FirestoreError", json.toString(), exception)
    }

    suspend fun verifyAndResolveStaff(
        firebaseUser: FirebaseUser,
        localUsers: List<UserEntity>
    ): Result<UserEntity> {
        val email = firebaseUser.email?.trim()?.lowercase().orEmpty()
        if (email.isBlank()) {
            return Result.failure(UnauthorizedStaffException("অজানা ইমেইল"))
        }

        return try {
            var fetchError: Exception? = null
            val staffRef = db.collection("authorized_staff").document(email)
            val snap = try {
                staffRef.get().await()
            } catch (err: Exception) {
                if (err is CancellationException) throw err
                fetchError = err
                handleFirestoreError(err, FirestoreOperationType.GET, "authorized_staff/$email")
                null
            }

            if (snap != null && snap.exists()) {
                val active = snap.getBoolean("isActive") ?: true
                if (!active) {
                    return Result.failure(UnauthorizedStaffException(email))
                }
                val roleCode = snap.getString("roleCode") ?: RoleManager.ROLE_TEACHER
                val role = RoleManager.fromRoleConstant(roleCode)
                val fullName = snap.getString("fullNameBn")
                    ?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: role.staffNameBn
                val designation = snap.getString("designationBn")
                    ?.takeIf { it.isNotBlank() }
                    ?: role.designationBn
                val mobile = snap.getString("mobile").orEmpty()
                val classes = (snap.get("assignedClasses") as? List<*>)
                    ?.mapNotNull { it?.toString() }
                    ?.joinToString(",")
                    .orEmpty()
                val resolved = UserEntity(
                    userId = "USR-${email.hashCode().and(0xFFFF)}",
                    schoolId = snap.getString("schoolId") ?: DEFAULT_SCHOOL_ID,
                    fullNameBn = fullName,
                    designationBn = designation,
                    mobile = mobile,
                    email = email,
                    roleCode = RoleManager.roleConstantFor(role),
                    isActive = true,
                    assignedClassesCsv = classes.ifBlank { if (role == UserRole.STUDENT) "" else "সকল শ্রেণি" },
                    passwordHash = ""
                )
                upsertUserProfile(firebaseUser, resolved)
                return Result.success(resolved)
            }

            val userDocSnap = try {
                db.collection("users").document(firebaseUser.uid).get().await()
            } catch (err: Exception) {
                if (err is CancellationException) throw err
                if (fetchError == null) fetchError = err
                handleFirestoreError(err, FirestoreOperationType.GET, "users/${firebaseUser.uid}")
                null
            }

            if (userDocSnap != null && userDocSnap.exists()) {
                val active = userDocSnap.getBoolean("isActive") ?: true
                if (!active) {
                    return Result.failure(UnauthorizedStaffException(email))
                }
                val rawRoleCode = userDocSnap.getString("roleCode")
                    ?: userDocSnap.getString("role")
                    ?: RoleManager.ROLE_TEACHER
                val role = RoleManager.fromRoleConstant(rawRoleCode)
                val fullName = userDocSnap.getString("displayName")
                    ?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.displayName?.takeIf { it.isNotBlank() }
                    ?: role.staffNameBn
                val classes = (userDocSnap.get("assignedClasses") as? List<*>)
                    ?.mapNotNull { it?.toString() }
                    ?.joinToString(",")
                    .orEmpty()
                val linkedStudentId = userDocSnap.getString("studentId").orEmpty()
                return Result.success(
                    UserEntity(
                        userId = linkedStudentId.ifBlank { "USR-${email.hashCode().and(0xFFFF)}" },
                        schoolId = userDocSnap.getString("schoolId") ?: DEFAULT_SCHOOL_ID,
                        fullNameBn = fullName,
                        designationBn = role.designationBn,
                        mobile = "",
                        email = email,
                        roleCode = RoleManager.roleConstantFor(role),
                        isActive = true,
                        assignedClassesCsv = classes.ifBlank { if (role == UserRole.STUDENT) "" else "সকল শ্রেণি" },
                        passwordHash = ""
                    )
                )
            }

            if (email in BOOTSTRAP_ADMIN_EMAILS) {
                val localMatch = localUsers.find { it.email.equals(email, ignoreCase = true) }
                val adminUser = localMatch ?: UserEntity(
                    userId = "USR-ADMIN-${email.hashCode().and(0xFFFF)}",
                    schoolId = DEFAULT_SCHOOL_ID,
                    fullNameBn = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "সুপার অ্যাডমিন",
                    designationBn = UserRole.SUPER_ADMIN.designationBn,
                    mobile = "",
                    email = email,
                    roleCode = RoleManager.ROLE_SUPER_ADMIN,
                    isActive = true,
                    assignedClassesCsv = "সকল শ্রেণি",
                    passwordHash = ""
                )
                upsertAuthorizedStaff(adminUser)
                upsertUserProfile(firebaseUser, adminUser)
                return Result.success(adminUser)
            }

            if (email in BOOTSTRAP_TEACHER_EMAILS) {
                val localMatch = localUsers.find { it.email.equals(email, ignoreCase = true) }
                val teacherUser = localMatch ?: UserEntity(
                    userId = "USR-TCH-${email.hashCode().and(0xFFFF)}",
                    schoolId = DEFAULT_SCHOOL_ID,
                    fullNameBn = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: "সহকারী শিক্ষক",
                    designationBn = UserRole.TEACHER.designationBn,
                    mobile = "",
                    email = email,
                    roleCode = RoleManager.ROLE_TEACHER,
                    isActive = true,
                    assignedClassesCsv = "সকল শ্রেণি",
                    passwordHash = ""
                )
                upsertUserProfile(firebaseUser, teacherUser)
                return Result.success(teacherUser)
            }

            val localStaff = localUsers.find { it.email.equals(email, ignoreCase = true) && it.isActive }
            if (localStaff != null && snap == null) {
                return Result.success(localStaff)
            }

            if (fetchError != null) {
                val fsErr = fetchError as? FirebaseFirestoreException
                val msg = if (fsErr?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    "Firestore অনুমতি ত্রুটি (PERMISSION_DENIED): Firebase প্রজেক্টে নিরাপত্তা রুলস ডিপ্লয় ও ব্যবহারকারীর রোল যাচাই করুন।"
                } else {
                    "ক্লাউড সার্ভারের সাথে সংযোগ করা যায়নি। ইন্টারনেট সংযোগ পরীক্ষা করে আবার চেষ্টা করুন।"
                }
                return Result.failure(IllegalStateException(msg))
            }

            Result.failure(UnauthorizedStaffException(email))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, "users/${firebaseUser.uid}")
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        firebaseUser: FirebaseUser,
        user: UserEntity,
        linkedStudentId: String = ""
    ): Result<Unit> {
        val uid = firebaseUser.uid.ifBlank { return Result.success(Unit) }
        val path = "users/$uid"
        return try {
            val role = RoleManager.fromRoleConstant(user.roleCode)
            val firestoreRole = RoleManager.firestoreRoleFor(role).name
            val payload = mapOf(
                "uid" to uid,
                "schoolId" to user.schoolId.ifBlank { DEFAULT_SCHOOL_ID },
                "email" to user.email.trim().lowercase(),
                "displayName" to user.fullNameBn.ifBlank { firebaseUser.displayName ?: role.staffNameBn },
                "role" to firestoreRole,
                "roleCode" to RoleManager.roleConstantFor(role),
                "studentId" to linkedStudentId,
                "assignedClasses" to user.assignedClassesCsv.split(",", "|").map { it.trim() }.filter { it.isNotBlank() },
                "isActive" to user.isActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun startRealtimeSync(
        role: UserRole = UserRole.SUPER_ADMIN,
        uid: String = "",
        onSnapshot: (RemoteSyncSnapshot) -> Unit
    ) {
        stopListening()
        val currentUser = Firebase.auth.currentUser ?: return
        val effectiveUid = uid.ifBlank { currentUser.uid }
        val isStudentRole = role == UserRole.STUDENT

        activeListeners += db.collection("schools").document(DEFAULT_SCHOOL_ID)
            .addSnapshotListener { doc, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.GET, "schools/$DEFAULT_SCHOOL_ID")
                    return@addSnapshotListener
                }
                if (doc != null && doc.exists()) {
                    val profile = SchoolProfile(
                        nameBn = doc.getString("nameBn") ?: "আমার বিদ্যালয়",
                        institutionType = doc.getString("institutionType") ?: "স্কুল",
                        eiin = doc.getString("eiin").orEmpty(),
                        addressBn = doc.getString("addressBn").orEmpty(),
                        phone = doc.getString("phone").orEmpty(),
                        principalName = doc.getString("principalName").orEmpty(),
                        academicYear = doc.getString("academicYear") ?: "২০২৬"
                    )
                    val published = doc.getBoolean("resultPublished")
                    onSnapshot(RemoteSyncSnapshot(schoolProfile = profile, isResultPublished = published))
                }
            }

        if (!isStudentRole) {
            activeListeners += db.collection("authorized_staff")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, FirestoreOperationType.LIST, "authorized_staff")
                        return@addSnapshotListener
                    }
                if (snap != null && !snap.isEmpty) {
                    val users = snap.documents.mapNotNull { d ->
                        val email = (d.getString("email") ?: d.id).trim().lowercase()
                        if (email.isBlank()) return@mapNotNull null
                        val roleCode = d.getString("roleCode") ?: RoleManager.ROLE_TEACHER
                        val classes = (d.get("assignedClasses") as? List<*>)?.mapNotNull { it?.toString() }?.joinToString(",") ?: "সকল শ্রেণি"
                        UserEntity(
                            userId = "USR-${email.hashCode().and(0xFFFF)}",
                            schoolId = d.getString("schoolId") ?: DEFAULT_SCHOOL_ID,
                            fullNameBn = d.getString("fullNameBn") ?: email.substringBefore("@"),
                            designationBn = d.getString("designationBn") ?: RoleManager.fromRoleConstant(roleCode).designationBn,
                            mobile = d.getString("mobile").orEmpty(),
                            email = email,
                            roleCode = roleCode,
                            isActive = d.getBoolean("isActive") ?: true,
                            assignedClassesCsv = classes,
                            passwordHash = ""
                        )
                    }
                    if (users.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(staffUsers = users))
                }
            }
        }

        val studentsQuery = if (isStudentRole) {
            db.collection("students").whereEqualTo("guardianUid", effectiveUid)
        } else {
            db.collection("students")
        }
        activeListeners += studentsQuery
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "students")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val name = d.getString("nameBn") ?: return@mapNotNull null
                        StudentRecord(
                            id = d.id,
                            registrationNo = d.getString("registrationNo") ?: "REG-${d.id.takeLast(6)}",
                            abedonNumber = d.getString("abedonNumber") ?: "",
                            abedonPin = d.getString("abedonPin") ?: "",
                            nameBn = name,
                            roll = (d.getLong("roll") ?: 1L).toInt(),
                            className = d.getString("className") ?: "পঞ্চম শ্রেণি",
                            section = d.getString("section") ?: "ক",
                            shift = d.getString("shift") ?: "প্রভাতি",
                            academicYear = d.getString("academicYear") ?: "২০২৬",
                            dob = d.getString("dob").orEmpty(),
                            gender = d.getString("gender").orEmpty(),
                            bloodGroup = d.getString("bloodGroup").orEmpty(),
                            address = d.getString("address").orEmpty(),
                            birthRegNo = d.getString("birthRegNo") ?: "",
                            birthRegPin = d.getString("birthRegPin") ?: "",
                            fatherName = d.getString("fatherName") ?: "",
                            motherName = d.getString("motherName") ?: "",
                            guardianName = d.getString("guardianName") ?: "",
                            guardianMobile = d.getString("guardianMobile") ?: "",
                            guardianOccupation = d.getString("guardianOccupation") ?: "",
                            guardianRelation = d.getString("guardianRelation") ?: "পিতা",
                            attendancePercent = (d.getLong("attendancePercent") ?: 100L).toInt(),
                            monthlyFee = (d.getLong("monthlyFee") ?: 600L).toInt(),
                            paidThisMonth = (d.getLong("paidThisMonth") ?: 0L).toInt(),
                            totalDue = (d.getLong("totalDue") ?: 0L).toInt(),
                            advanceBalance = (d.getLong("advanceBalance") ?: 0L).toInt(),
                            waiverAmount = (d.getLong("waiverAmount") ?: 0L).toInt(),
                            status = d.getString("status") ?: "সক্রিয়",
                            admissionDateBn = d.getString("admissionDateBn") ?: ""
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(students = list))
                }
            }

        if (!isStudentRole) {
            activeListeners += db.collection("teachers")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, FirestoreOperationType.LIST, "teachers")
                        return@addSnapshotListener
                    }
                    if (snap != null && !snap.isEmpty) {
                        val list = snap.documents.mapNotNull { d ->
                            val name = d.getString("nameBn") ?: return@mapNotNull null
                            val assigned = (d.get("assignedClasses") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                            TeacherRecord(
                                id = d.id,
                                nameBn = name,
                                subjectBn = d.getString("subjectBn") ?: "সাধারণ",
                                mobile = d.getString("mobile") ?: "",
                                email = d.getString("email") ?: "",
                                address = d.getString("address").orEmpty(),
                                assignedClasses = assigned,
                                attendancePercent = (d.getLong("attendancePercent") ?: 100L).toInt(),
                                salaryAmount = (d.getLong("salaryAmount") ?: 20000L).toInt(),
                                salaryStatus = d.getString("salaryStatus") ?: "সক্রিয়",
                                joiningDate = d.getString("joiningDate") ?: "",
                                accountActive = d.getBoolean("accountActive") ?: true,
                                timeInToday = d.getString("timeInToday") ?: "—",
                                timeOutToday = d.getString("timeOutToday") ?: "—",
                                todayStatus = runCatching { AttendanceStatus.valueOf(d.getString("todayStatus") ?: "PRESENT") }
                                    .getOrDefault(AttendanceStatus.PRESENT)
                            )
                        }
                        if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(teachers = list))
                    }
                }
        }

        val examsQuery = if (isStudentRole) {
            db.collection("exams").whereEqualTo("status", "PUBLISHED").whereEqualTo("linkActive", true)
        } else {
            db.collection("exams")
        }
        activeListeners += examsQuery
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "exams")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val name = d.getString("examName") ?: return@mapNotNull null
                        ExamRecord(
                            id = d.id,
                            examName = name,
                            examType = d.getString("examType") ?: "বার্ষিক",
                            academicYear = d.getString("academicYear") ?: "২০২৬",
                            className = d.getString("className") ?: "পঞ্চম শ্রেণি",
                            examDateBn = d.getString("examDateBn") ?: "",
                            status = d.getString("status") ?: "DRAFT",
                            resultLink = d.getString("resultLink") ?: "",
                            linkActive = d.getBoolean("linkActive") ?: true
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(exams = list))
                }
            }

        val receiptsQuery = if (isStudentRole) {
            db.collection("fee_receipts").whereEqualTo("guardianUid", effectiveUid)
        } else {
            db.collection("fee_receipts")
        }
        activeListeners += receiptsQuery
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "fee_receipts")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val studentId = d.getString("studentId") ?: return@mapNotNull null
                        FeeReceipt(
                            receiptNo = d.id,
                            studentId = studentId,
                            studentName = d.getString("studentName") ?: "",
                            roll = (d.getLong("roll") ?: 1L).toInt(),
                            className = d.getString("className") ?: "",
                            monthsBn = d.getString("monthsBn") ?: "",
                            feeType = d.getString("feeType") ?: "মাসিক বেতন",
                            totalFee = (d.getLong("totalFee") ?: 0L).toInt(),
                            paidAmount = (d.getLong("paidAmount") ?: 0L).toInt(),
                            remainingDue = (d.getLong("remainingDue") ?: 0L).toInt(),
                            waiverAmount = (d.getLong("waiverAmount") ?: 0L).toInt(),
                            transactionId = d.getString("transactionId") ?: "",
                            method = runCatching { PaymentMethod.valueOf(d.getString("method") ?: "CASH") }
                                .getOrDefault(PaymentMethod.CASH),
                            dateBn = d.getString("dateBn") ?: "",
                            receiverName = d.getString("receiverName") ?: "",
                            remarks = d.getString("remarks") ?: ""
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(receipts = list))
                }
            }

        val marksQuery = if (isStudentRole) {
            db.collection("marks").whereEqualTo("published", true)
        } else {
            db.collection("marks")
        }
        activeListeners += marksQuery
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "marks")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val studentId = d.getString("studentId") ?: return@mapNotNull null
                        MarkEntryRow(
                            studentId = studentId,
                            nameBn = d.getString("nameBn") ?: "",
                            roll = (d.getLong("roll") ?: 1L).toInt(),
                            examName = d.getString("examName").orEmpty(),
                            subjectName = d.getString("subjectName").orEmpty(),
                            fullMarks = (d.getLong("fullMarks") ?: 100L).toInt(),
                            obtainedMarks = (d.getLong("obtainedMarks") ?: 0L).toInt(),
                            isDraft = d.getBoolean("isDraft") ?: false
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(marks = list))
                }
            }

        val attendanceQuery = if (isStudentRole) {
            db.collection("attendance").whereEqualTo("guardianUid", effectiveUid)
        } else {
            db.collection("attendance")
        }
        activeListeners += attendanceQuery
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "attendance")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val studentId = d.getString("studentId") ?: return@mapNotNull null
                        val dateKey = d.getString("dateKey") ?: return@mapNotNull null
                        val ts = d.getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
                            ?: System.currentTimeMillis()
                        AttendanceRecordEntity(
                            recordKey = d.id,
                            studentId = studentId,
                            dateKey = dateKey,
                            status = d.getString("status") ?: AttendanceStatus.PRESENT.name,
                            timeIn = d.getString("timeIn") ?: "—",
                            updatedAtMs = ts
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(attendanceRecords = list))
                }
            }

        activeListeners += db.collection("notices")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "notices")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val title = d.getString("titleBn") ?: return@mapNotNull null
                        NoticeItem(
                            id = d.id,
                            titleBn = title,
                            bodyBn = d.getString("bodyBn") ?: "",
                            audienceBn = d.getString("audienceBn") ?: "সকল শিক্ষার্থী",
                            dateBn = d.getString("dateBn") ?: "",
                            hasAttachment = d.getBoolean("hasAttachment") ?: false,
                            isPinned = d.getBoolean("isPinned") ?: false
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(notices = list))
                }
            }

        activeListeners += db.collection("routine_slots")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "routine_slots")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val list = snap.documents.mapNotNull { d ->
                        val day = d.getString("dayBn") ?: return@mapNotNull null
                        RoutineSlot(
                            id = d.id,
                            dayBn = day,
                            period = (d.getLong("period") ?: 1L).toInt(),
                            timeRange = d.getString("timeRange") ?: "",
                            className = d.getString("className") ?: "",
                            section = d.getString("section") ?: "",
                            subject = d.getString("subject") ?: "",
                            teacherName = d.getString("teacherName") ?: "",
                            roomNo = d.getString("roomNo").orEmpty(),
                            hasConflict = d.getBoolean("hasConflict") ?: false
                        )
                    }
                    if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(routineSlots = list))
                }
            }

        if (!isStudentRole) {
            activeListeners += db.collection("questions")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, FirestoreOperationType.LIST, "questions")
                        return@addSnapshotListener
                    }
                    if (snap != null && !snap.isEmpty) {
                        val list = snap.documents.mapNotNull { d ->
                            val prompt = d.getString("promptBn") ?: return@mapNotNull null
                            QuestionItem(
                                id = d.id,
                                type = runCatching { QuestionType.valueOf(d.getString("type") ?: "MCQ") }
                                    .getOrDefault(QuestionType.MCQ),
                                promptBn = prompt,
                                answerBn = d.getString("answerBn") ?: "",
                                marks = (d.getLong("marks") ?: 1L).toInt(),
                                boardRef = d.getString("boardRef") ?: "",
                                subjectBn = d.getString("subjectBn").orEmpty(),
                                className = d.getString("className").orEmpty(),
                                boardName = d.getString("boardName").orEmpty(),
                                yearBn = d.getString("yearBn").orEmpty(),
                                optionA = d.getString("optionA") ?: "",
                                optionB = d.getString("optionB") ?: "",
                                optionC = d.getString("optionC") ?: "",
                                optionD = d.getString("optionD") ?: "",
                                sortOrder = (d.getLong("sortOrder") ?: 0L).toInt()
                            )
                        }
                        if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(questions = list))
                    }
                }

            activeListeners += db.collection("certificates")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, FirestoreOperationType.LIST, "certificates")
                        return@addSnapshotListener
                    }
                    if (snap != null && !snap.isEmpty) {
                        val list = snap.documents.mapNotNull { d ->
                            val studentId = d.getString("studentId") ?: return@mapNotNull null
                            CertificateRecord(
                                certNo = d.id,
                                typeBn = d.getString("typeBn") ?: "প্রত্যয়নপত্র",
                                studentId = studentId,
                                studentName = d.getString("studentName") ?: "",
                                className = d.getString("className") ?: "",
                                dateBn = d.getString("dateBn") ?: "",
                                purposeBn = d.getString("purposeBn").orEmpty()
                            )
                        }
                        if (list.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(certificates = list))
                    }
                }
        }

        activeListeners += db.collection("settings")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, FirestoreOperationType.LIST, "settings")
                    return@addSnapshotListener
                }
                if (snap != null && !snap.isEmpty) {
                    val map = snap.documents.mapNotNull { d ->
                        val value = d.getString("settingValue") ?: return@mapNotNull null
                        d.id to value
                    }.toMap()
                    if (map.isNotEmpty()) onSnapshot(RemoteSyncSnapshot(settings = map))
                }
            }
    }

    suspend fun upsertAuthorizedStaff(user: UserEntity): Result<Unit> {
        val emailKey = user.email.trim().lowercase()
        if (emailKey.isBlank()) return Result.success(Unit)
        val path = "authorized_staff/$emailKey"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to user.schoolId.ifBlank { DEFAULT_SCHOOL_ID },
                "email" to emailKey,
                "fullNameBn" to user.fullNameBn,
                "designationBn" to user.designationBn,
                "mobile" to user.mobile,
                "roleCode" to user.roleCode,
                "isActive" to user.isActive,
                "assignedClasses" to user.assignedClassesCsv.split(",", "|").map { it.trim() }.filter { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSchool(profile: SchoolProfile, resultPublished: Boolean): Result<Unit> {
        val path = "schools/$DEFAULT_SCHOOL_ID"
        return try {
            requireUserId()
            val payload = mapOf(
                "nameBn" to profile.nameBn,
                "institutionType" to profile.institutionType,
                "eiin" to profile.eiin,
                "addressBn" to profile.addressBn,
                "phone" to profile.phone,
                "principalName" to profile.principalName,
                "academicYear" to profile.academicYear,
                "resultPublished" to resultPublished,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertStudent(student: StudentRecord): Result<Unit> {
        val path = "students/${student.id}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "registrationNo" to student.registrationNo,
                "abedonNumber" to student.abedonNumber,
                "abedonPin" to student.abedonPin,
                "nameBn" to student.nameBn,
                "roll" to student.roll,
                "className" to student.className,
                "section" to student.section,
                "shift" to student.shift,
                "academicYear" to student.academicYear,
                "dob" to student.dob,
                "gender" to student.gender,
                "bloodGroup" to student.bloodGroup,
                "address" to student.address,
                "birthRegNo" to student.birthRegNo,
                "birthRegPin" to student.birthRegPin,
                "fatherName" to student.fatherName,
                "motherName" to student.motherName,
                "guardianName" to student.guardianName,
                "guardianMobile" to student.guardianMobile,
                "guardianOccupation" to student.guardianOccupation,
                "guardianRelation" to student.guardianRelation,
                "attendancePercent" to student.attendancePercent,
                "monthlyFee" to student.monthlyFee,
                "paidThisMonth" to student.paidThisMonth,
                "totalDue" to student.totalDue,
                "advanceBalance" to student.advanceBalance,
                "waiverAmount" to student.waiverAmount,
                "status" to student.status,
                "admissionDateBn" to student.admissionDateBn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(studentId: String): Result<Unit> {
        val path = "students/$studentId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertTeacher(teacher: TeacherRecord): Result<Unit> {
        val path = "teachers/${teacher.id}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "nameBn" to teacher.nameBn,
                "subjectBn" to teacher.subjectBn,
                "mobile" to teacher.mobile,
                "email" to teacher.email.trim().lowercase(),
                "address" to teacher.address,
                "assignedClasses" to teacher.assignedClasses,
                "attendancePercent" to teacher.attendancePercent,
                "salaryAmount" to teacher.salaryAmount,
                "salaryStatus" to teacher.salaryStatus,
                "joiningDate" to teacher.joiningDate,
                "accountActive" to teacher.accountActive,
                "timeInToday" to teacher.timeInToday,
                "timeOutToday" to teacher.timeOutToday,
                "todayStatus" to teacher.todayStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacherId: String): Result<Unit> {
        val path = "teachers/$teacherId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertExam(exam: ExamRecord): Result<Unit> {
        val safeId = sanitizeDocId(exam.id)
        val path = "exams/$safeId"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "examName" to exam.examName,
                "examType" to exam.examType,
                "academicYear" to exam.academicYear,
                "className" to exam.className,
                "examDateBn" to exam.examDateBn,
                "status" to exam.status,
                "resultLink" to exam.resultLink,
                "linkActive" to exam.linkActive,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAttendanceBatch(records: List<AttendanceRecordEntity>): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            records.forEach { rec ->
                val ref = db.collection("attendance").document(rec.recordKey)
                batch.set(
                    ref,
                    mapOf(
                        "schoolId" to DEFAULT_SCHOOL_ID,
                        "studentId" to rec.studentId,
                        "dateKey" to rec.dateKey,
                        "status" to rec.status,
                        "timeIn" to rec.timeIn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, "attendance/batch")
            Result.failure(e)
        }
    }

    suspend fun upsertFeeReceipt(receipt: FeeReceipt): Result<Unit> {
        val path = "fee_receipts/${receipt.receiptNo}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "studentId" to receipt.studentId,
                "studentName" to receipt.studentName,
                "roll" to receipt.roll,
                "className" to receipt.className,
                "monthsBn" to receipt.monthsBn,
                "feeType" to receipt.feeType,
                "totalFee" to receipt.totalFee,
                "paidAmount" to receipt.paidAmount,
                "remainingDue" to receipt.remainingDue,
                "waiverAmount" to receipt.waiverAmount,
                "transactionId" to receipt.transactionId,
                "method" to receipt.method.name,
                "dateBn" to receipt.dateBn,
                "receiverName" to receipt.receiverName,
                "remarks" to receipt.remarks,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertMarks(rows: List<MarkEntryRow>, published: Boolean): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            rows.forEach { row ->
                val docId = sanitizeDocId("${row.examName}_${row.subjectName}_${row.studentId}")
                val ref = db.collection("marks").document(docId)
                batch.set(
                    ref,
                    mapOf(
                        "schoolId" to DEFAULT_SCHOOL_ID,
                        "studentId" to row.studentId,
                        "nameBn" to row.nameBn,
                        "roll" to row.roll,
                        "examName" to row.examName,
                        "subjectName" to row.subjectName,
                        "fullMarks" to row.fullMarks,
                        "obtainedMarks" to row.obtainedMarks,
                        "isDraft" to row.isDraft,
                        "published" to (published && !row.isDraft),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, "marks/batch")
            Result.failure(e)
        }
    }

    suspend fun upsertNotice(notice: NoticeItem): Result<Unit> {
        val path = "notices/${notice.id}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "titleBn" to notice.titleBn,
                "bodyBn" to notice.bodyBn,
                "audienceBn" to notice.audienceBn,
                "dateBn" to notice.dateBn,
                "hasAttachment" to notice.hasAttachment,
                "isPinned" to notice.isPinned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRoutineSlot(slot: RoutineSlot): Result<Unit> {
        val path = "routine_slots/${slot.id}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "dayBn" to slot.dayBn,
                "period" to slot.period,
                "timeRange" to slot.timeRange,
                "className" to slot.className,
                "section" to slot.section,
                "subject" to slot.subject,
                "teacherName" to slot.teacherName,
                "roomNo" to slot.roomNo,
                "hasConflict" to slot.hasConflict,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineSlot(slotId: String): Result<Unit> {
        val path = "routine_slots/$slotId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertQuestion(question: QuestionItem, sortOrder: Int): Result<Unit> {
        val path = "questions/${question.id}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "type" to question.type.name,
                "promptBn" to question.promptBn,
                "answerBn" to question.answerBn,
                "marks" to question.marks,
                "boardRef" to question.boardRef,
                "subjectBn" to question.subjectBn,
                "className" to question.className,
                "boardName" to question.boardName,
                "yearBn" to question.yearBn,
                "optionA" to question.optionA,
                "optionB" to question.optionB,
                "optionC" to question.optionC,
                "optionD" to question.optionD,
                "sortOrder" to sortOrder,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestion(questionId: String): Result<Unit> {
        val path = "questions/$questionId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertCertificate(cert: CertificateRecord): Result<Unit> {
        val path = "certificates/${cert.certNo}"
        return try {
            requireUserId()
            val payload = mapOf(
                "schoolId" to DEFAULT_SCHOOL_ID,
                "typeBn" to cert.typeBn,
                "studentId" to cert.studentId,
                "studentName" to cert.studentName,
                "className" to cert.className,
                "dateBn" to cert.dateBn,
                "purposeBn" to cert.purposeBn,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSetting(key: String, value: String): Result<Unit> {
        val safeKey = sanitizeDocId(key)
        val path = "settings/$safeKey"
        return try {
            requireUserId()
            db.document(path).set(
                mapOf(
                    "schoolId" to DEFAULT_SCHOOL_ID,
                    "settingValue" to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureCloudBaselineIfEmpty(
        school: SchoolProfile,
        users: List<UserEntity>,
        resultPublished: Boolean
    ) {
        try {
            requireUserId()
            val existingSchool = db.collection("schools").document(DEFAULT_SCHOOL_ID).get().await()
            if (existingSchool.exists()) return

            upsertSchool(school, resultPublished)
            users.forEach { if (it.email.isNotBlank()) upsertAuthorizedStaff(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.WRITE, "schools/seed")
        }
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace('/', '_').replace('\\', '_').ifBlank { "DOC" }
}
