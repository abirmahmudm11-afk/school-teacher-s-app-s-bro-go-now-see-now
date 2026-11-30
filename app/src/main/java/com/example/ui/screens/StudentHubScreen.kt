package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.security.RbacPermission
import com.example.security.RoleManager
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.util.SchoolMediaHelper
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudentHubScreen(
    state: SchoolUiState,
    onSelectStudent: (String) -> Unit,
    onStartAdmission: () -> Unit,
    onOpenFeeCollection: () -> Unit,
    onEditId: (String, String) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedSection by remember { mutableStateOf("সকল শাখা") }
    var selectedShift by remember { mutableStateOf("সকল শিফট") }
    var selectedStatus by remember { mutableStateOf("সকল অবস্থা") }
    var idCardStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val classOptions = listOf("সকল শ্রেণি", "প্লে গ্রুপ", "দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি", "চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি")
    val canAdmit = RoleManager.hasPermission(state.currentRole, RbacPermission.MANAGE_ADMISSIONS, state.customPermissions)
    val canCollectFees = RoleManager.hasPermission(state.currentRole, RbacPermission.COLLECT_FEES, state.customPermissions)

    val filtered = remember(state.students, searchQuery, selectedClass, selectedSection, selectedShift, selectedStatus) {
        state.students.filter { s ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                s.nameBn.contains(q, ignoreCase = true) ||
                s.id.contains(q, ignoreCase = true) ||
                s.registrationNo.contains(q, ignoreCase = true) ||
                s.guardianMobile.contains(q) ||
                s.roll.toString() == q
            val matchesClass = selectedClass == "সকল শ্রেণি" || s.className == selectedClass
            val matchesSection = selectedSection == "সকল শাখা" || s.section == selectedSection
            val matchesShift = selectedShift == "সকল শিফট" || s.shift == selectedShift
            val matchesStatus = selectedStatus == "সকল অবস্থা" || s.status == selectedStatus
            matchesQuery && matchesClass && matchesSection && matchesShift && matchesStatus
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(stringResource(R.string.students_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "তালিকাভুক্ত: ${filtered.size.toBn()} জন • শিক্ষাবর্ষ ${state.schoolProfile.academicYear}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (canAdmit) {
                Button(
                    onClick = onStartAdmission,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("start_admission_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_new_admission))
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.students_search_hint)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, contentDescription = null) }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("student_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            classOptions.forEach { cls ->
                FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
            }
            listOf("সকল শাখা", "ক", "খ", "গ").forEach { sec ->
                FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text(if (sec == "সকল শাখা") sec else "$sec শাখা") })
            }
            listOf("সকল শিফট", "প্রভাতি", "দিবা").forEach { sh ->
                FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) })
            }
            listOf("সকল অবস্থা", "সক্রিয়", "অনলাইন আবেদন").forEach { st ->
                FilterChip(selected = selectedStatus == st, onClick = { selectedStatus = st }, label = { Text(st) })
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.PersonSearch,
                title = stringResource(R.string.students_empty_title),
                subtitle = stringResource(R.string.students_empty_desc),
                actionLabel = "ফিল্টার রিসেট করুন",
                onAction = {
                    searchQuery = ""
                    selectedClass = "সকল শ্রেণি"
                    selectedSection = "সকল শাখা"
                    selectedShift = "সকল শিফট"
                    selectedStatus = "সকল অবস্থা"
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(filtered, key = { it.id }) { student ->
                    StudentListCard(
                        student = student,
                        canCollectFees = canCollectFees,
                        onClick = { onSelectStudent(student.id) },
                        onIdCardClick = { idCardStudent = student },
                        onFeeClick = onOpenFeeCollection
                    )
                }
            }
        }
    }

    if (idCardStudent != null) {
        StudentIdCardBottomSheet(
            student = idCardStudent!!,
            school = state.schoolProfile,
            onExportPdf = { onExportPdf(buildStudentIdDoc(idCardStudent!!)) },
            onPrintDoc = { onPrintDoc(buildStudentIdDoc(idCardStudent!!)) },
            onEditId = { newId ->
                onEditId(idCardStudent!!.id, newId)
                idCardStudent = null
            },
            onDismiss = { idCardStudent = null }
        )
    }
}

@Composable
private fun StudentListCard(
    student: StudentRecord,
    canCollectFees: Boolean,
    onClick: () -> Unit,
    onIdCardClick: () -> Unit,
    onFeeClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("student_card_${student.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarImage(
                    photoPath = student.photoPath,
                    fallbackResId = R.drawable.img_student_avatar,
                    contentDescription = student.nameBn,
                    size = 52.dp,
                    shape = RoundedCornerShape(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            student.nameBn,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        FeeStatusPill(status = student.feeStatus)
                    }
                    Text(
                        "${student.className} (${student.section}) • রোল: ${student.roll.toBn()} • ${student.shift}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "আইডি: ${student.id} • ${student.guardianMobile}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = { SchoolIntentActions.dialNumber(context, student.guardianMobile) },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "অভিভাবককে কল", tint = EmeraldPrimary)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("প্রোফাইল")
                }
                TextButton(onClick = onIdCardClick, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("আইডি কার্ড")
                }
                if (canCollectFees) {
                    FilledTonalButton(onClick = onFeeClick, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("বেতন")
                    }
                }
            }
        }
    }
}

@Composable
fun StudentProfileScreen(
    student: StudentRecord,
    school: SchoolProfile,
    receipts: List<FeeReceipt>,
    marksRows: List<MarkEntryRow>,
    onBack: () -> Unit,
    onOpenFees: () -> Unit,
    onOpenSms: () -> Unit,
    onUpdatePhoto: (Uri) -> Unit,
    onUpdateStudent: (StudentRecord) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onEditId: (String, String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showIdCard by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUpdatePhoto(uri)
    }

    val profileDoc = remember(student, school) {
        DocumentPreviewData(
            title = "শিক্ষার্থীর পূর্ণাঙ্গ পরিচিতি ফাইল",
            subtitle = "শিক্ষার্থী আইডি: ${student.id} • রেজিঃ ${student.registrationNo}",
            filePrefix = "Profile_${student.id}",
            badge = student.status,
            lines = listOf(
                "শিক্ষার্থীর নাম" to student.nameBn,
                "শ্রেণি ও রোল" to "${student.className} (${student.section}) • রোল ${student.roll.toBn()}",
                "পিতার নাম" to student.fatherName,
                "মাতার নাম" to student.motherName,
                "অভিভাবকের মোবাইল" to student.guardianMobile,
                "জন্ম তারিখ ও রক্তের গ্রুপ" to "${student.dob} • ${student.bloodGroup}",
                "জন্ম নিবন্ধন" to student.birthRegNo,
                "বর্তমান ঠিকানা" to student.address,
                "মাসিক বেতন / বকেয়া" to "৳${student.monthlyFee.toBn()} / ৳${student.totalDue.toBn()}"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Text(stringResource(R.string.student_profile_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary, EmeraldVibrant)))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AvatarImage(
                            photoPath = student.photoPath,
                            fallbackResId = R.drawable.img_student_avatar,
                            contentDescription = student.nameBn,
                            size = 74.dp,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        )
                        Surface(
                            shape = CircleShape,
                            color = AcademicAmberContainer,
                            modifier = Modifier
                                .size(26.dp)
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = "ছবি পরিবর্তন", tint = OnAcademicAmberContainer, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(student.nameBn, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${student.className} (${student.section}) • রোল: ${student.roll.toBn()} • ${student.shift}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        Text("আইডি: ${student.id} • রেজিঃ ${student.registrationNo}", style = MaterialTheme.typography.labelSmall, color = AcademicAmberContainer)
                    }
                }
            }
        }

        // Real Action Buttons: Call Guardian, SMS Guardian, ID Card, Fees
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { SchoolIntentActions.dialNumber(context, student.guardianMobile) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("কল করুন")
            }
            FilledTonalButton(
                onClick = {
                    SchoolIntentActions.sendSmsApp(
                        context,
                        student.guardianMobile,
                        "${school.nameBn}: শিক্ষার্থী ${student.nameBn} (${student.className}) সংক্রান্ত বার্তা।"
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("SMS অ্যাপ")
            }
            OutlinedButton(
                onClick = { showIdCard = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("আইডি কার্ড")
            }
        }

        ProfileSectionCard("১. ব্যক্তিগত তথ্য", listOf("জন্ম তারিখ" to student.dob, "লিঙ্গ" to student.gender, "রক্তের গ্রুপ" to student.bloodGroup, "ঠিকানা" to student.address))
        ProfileSectionCard("২. ভর্তি ও শ্রেণি তথ্য", listOf("শিক্ষাবর্ষ" to student.academicYear, "শ্রেণি ও শাখা" to "${student.className} (${student.section})", "শিফট" to student.shift, "অবস্থা" to student.status))
        ProfileSectionCard("৩-৫. পিতা, মাতা ও অভিভাবকের তথ্য", listOf("পিতার নাম" to student.fatherName, "মাতার নাম" to student.motherName, "অভিভাবকের নাম" to "${student.guardianName} (${student.guardianRelation})", "মোবাইল ও পেশা" to "${student.guardianMobile} • ${student.guardianOccupation}"))
        ProfileSectionCard("৬. জন্ম নিবন্ধন রেফারেন্স", listOf("জন্ম নিবন্ধন নম্বর" to student.birthRegNo, "জন্ম নিবন্ধন PIN" to student.birthRegPin.ifBlank { "—" }, "যাচাই অবস্থা" to "Room ডাটাবেজে সংরক্ষিত"))
        ProfileSectionCard("৭-৮. উপস্থিতি ও বেতন সারসংক্ষেপ", listOf("বার্ষিক উপস্থিতি হার" to "${student.attendancePercent.toBn()}%", "মাসিক বেতন" to "৳ ${student.monthlyFee.toBn()}", "চলতি মাসে পরিশোধ" to "৳ ${student.paidThisMonth.toBn()}", "মোট বকেয়া" to "৳ ${student.totalDue.toBn()}"))

        if (marksRows.isNotEmpty()) {
            ProfileSectionCard(
                "ফলাফল ইতিহাস (${marksRows.size.toBn()}টি)",
                marksRows.map { "${it.examName} (${it.subjectName})" to "${it.obtainedMarks.toBn()}/${it.fullMarks.toBn()} • GPA ${it.gpa} (${it.grade})" }
            )
        }

        if (receipts.isNotEmpty()) {
            ProfileSectionCard(
                "৯. রসিদের ইতিহাস (${receipts.size.toBn()}টি)",
                receipts.map { "${it.receiptNo} (${it.dateBn})" to "৳${it.paidAmount.toBn()} • ${it.method.labelBn}" }
            )
        }

        DocumentActionButtons(
            onPreview = { onPreviewDoc(profileDoc) },
            onPdfDownload = { onExportPdf(profileDoc) },
            onPrint = { onPrintDoc(profileDoc) }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOpenFees, modifier = Modifier.weight(1f)) { Text("বেতন আদায়") }
            OutlinedButton(onClick = { showEditDialog = true }, modifier = Modifier.weight(1f)) { Text("সম্পাদনা") }
            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsentRed),
                modifier = Modifier.weight(1f)
            ) { Text("মুছুন") }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showIdCard) {
        StudentIdCardBottomSheet(
            student = student,
            school = school,
            onExportPdf = { onExportPdf(buildStudentIdDoc(student)) },
            onPrintDoc = { onPrintDoc(buildStudentIdDoc(student)) },
            onEditId = { newId ->
                onEditId(student.id, newId)
                showIdCard = false
            },
            onDismiss = { showIdCard = false }
        )
    }

    if (showEditDialog) {
        var editName by remember(student) { mutableStateOf(student.nameBn) }
        var editRoll by remember(student) { mutableStateOf(student.roll.toString()) }
        var editMobile by remember(student) { mutableStateOf(student.guardianMobile) }
        var editAddress by remember(student) { mutableStateOf(student.address) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("শিক্ষার্থীর তথ্য সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("শিক্ষার্থীর নাম") }, singleLine = true)
                    OutlinedTextField(value = editRoll, onValueChange = { editRoll = it.filter(Char::isDigit) }, label = { Text("রোল নম্বর") }, singleLine = true)
                    OutlinedTextField(value = editMobile, onValueChange = { editMobile = it }, label = { Text("অভিভাবকের মোবাইল") }, singleLine = true)
                    OutlinedTextField(value = editAddress, onValueChange = { editAddress = it }, label = { Text("ঠিকানা") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateStudent(
                        student.copy(
                            nameBn = editName.ifBlank { student.nameBn },
                            roll = editRoll.toIntOrNull() ?: student.roll,
                            guardianMobile = editMobile.ifBlank { student.guardianMobile },
                            address = editAddress.ifBlank { student.address }
                        )
                    )
                    showEditDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("বাতিল") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("শিক্ষার্থী মুছে ফেলুন?") },
            text = { Text("${student.nameBn} (${student.id})-কে তালিকা থেকে স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = { showDeleteConfirm = false; onDeleteStudent(student.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAbsentRed)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("বাতিল") } }
        )
    }
}

private fun buildStudentIdDoc(student: StudentRecord) = DocumentPreviewData(
    title = "অফিশিয়াল স্টুডেন্ট আইডি কার্ড",
    subtitle = "শিক্ষার্থী আইডি: ${student.id} • শিক্ষাবর্ষ ${student.academicYear}",
    filePrefix = "ID_Card_${student.id}",
    badge = "ID CARD",
    lines = listOf(
        "শিক্ষার্থীর নাম" to student.nameBn,
        "শ্রেণি ও শাখা" to "${student.className} (${student.section})",
        "রোল নম্বর" to student.roll.toBn(),
        "শিফট" to student.shift,
        "রক্তের গ্রুপ" to student.bloodGroup,
        "জন্ম তারিখ" to student.dob,
        "অভিভাবকের নাম" to student.guardianName,
        "জরুরি যোগাযোগ" to student.guardianMobile
    ),
    bodyParagraph = "এই আইডি কার্ডটি হারিয়ে গেলে অনুগ্রহ করে বিদ্যালয়ের অফিসে জমা দেওয়ার জন্য অনুরোধ করা হলো।"
)

@Composable
private fun ProfileSectionCard(title: String, rows: List<Pair<String, String>>) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            rows.forEach { (k, v) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text(v, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentIdCardBottomSheet(
    student: StudentRecord,
    school: SchoolProfile,
    onExportPdf: () -> Unit,
    onPrintDoc: () -> Unit,
    onEditId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showEditIdDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.student_id_card_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, EmeraldPrimary),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(EmeraldDeep, EmeraldPrimary)))
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_school_crest),
                                contentDescription = null,
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White)
                            )
                            Column {
                                Text(school.nameBn, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("অফিশিয়াল স্টুডেন্ট আইডি • ${student.academicYear}", color = AcademicAmberContainer, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AvatarImage(
                            photoPath = student.photoPath,
                            fallbackResId = R.drawable.img_student_avatar,
                            contentDescription = student.nameBn,
                            size = 84.dp,
                            shape = RoundedCornerShape(16.dp)
                        )
                        Text(student.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                        Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(50)) {
                            Text("আইডি: ${student.id}", style = MaterialTheme.typography.labelMedium, color = OnEmeraldPrimaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("শ্রেণি: ${student.className} (${student.section})", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                                Text("রোল: ${student.roll.toBn()} • রক্তের গ্রুপ: ${student.bloodGroup}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                                Text("অভিভাবক: ${student.guardianMobile}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                            }
                            QrCodeCanvas(seed = student.id, modifier = Modifier.size(66.dp))
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportPdf, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF")
                }
                FilledTonalButton(onClick = onPrintDoc, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("প্রিন্ট")
                }
                OutlinedButton(onClick = { showEditIdDialog = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit ID")
                }
            }
        }
    }

    if (showEditIdDialog) {
        var newIdInput by remember(student.id) { mutableStateOf(student.id) }
        AlertDialog(
            onDismissRequest = { showEditIdDialog = false },
            title = { Text("শিক্ষার্থী আইডি সম্পাদনা") },
            text = {
                OutlinedTextField(
                    value = newIdInput,
                    onValueChange = { newIdInput = it },
                    label = { Text("নতুন শিক্ষার্থী আইডি") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    showEditIdDialog = false
                    onEditId(newIdInput)
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showEditIdDialog = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun AdmissionWizardScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onSubmitAdmission: (
        className: String, section: String, shift: String,
        nameBn: String, roll: Int, dob: String, gender: String, bloodGroup: String, address: String, birthRegNo: String, birthRegPin: String,
        fatherName: String, motherName: String, guardianName: String, guardianMobile: String, occupation: String, relation: String,
        photoPath: String?,
        isOnlineApplication: Boolean
    ) -> Pair<StudentRecord, FeeReceipt>,
    onApproveOnlineApplication: (String) -> Unit,
    onOpenStudentProfile: (String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var admissionMode by remember { mutableIntStateOf(0) } // 0 = Office/Offline Wizard, 1 = Online Applications & Approval
    var step by remember { mutableIntStateOf(1) }

    var selectedClass by remember { mutableStateOf("পঞ্চম শ্রেণি") }
    var selectedSection by remember { mutableStateOf("ক") }
    var selectedShift by remember { mutableStateOf("প্রভাতি") }
    var studentName by remember { mutableStateOf("") }
    var rollText by remember { mutableStateOf((state.students.size + 1).toString()) }
    var dob by remember { mutableStateOf("১৫/০৪/২০১৬") }
    var gender by remember { mutableStateOf("ছেলে") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var address by remember { mutableStateOf("মিরপুর-১০, ঢাকা") }
    var birthRegNo by remember { mutableStateOf("২০১৬২৬১১২২৩৩৪৪৫৫৬") }
    var birthRegPin by remember { mutableStateOf("4829") }
    var fatherName by remember { mutableStateOf("") }
    var motherName by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var guardianMobile by remember { mutableStateOf("০১৭") }
    var occupation by remember { mutableStateOf("ব্যবসা") }
    var relation by remember { mutableStateOf("পিতা") }
    var pickedPhotoPath by remember { mutableStateOf<String?>(null) }
    var createdResult by remember { mutableStateOf<Pair<StudentRecord, FeeReceipt>?>(null) }
    var showIdCardPreview by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    SchoolMediaHelper.saveAvatarFromUri(context, uri, "ADM_${System.currentTimeMillis()}")
                }
                pickedPhotoPath = saved
            }
        }
    }

    val activeClasses = state.enabledClasses.filterValues { it }.keys.toList()
        .ifEmpty { listOf("প্লে গ্রুপ", "প্রথম শ্রেণি", "দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি", "চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Column {
                Text(stringResource(R.string.admission_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    if (state.isOffline) "অফলাইন ড্রাফট মোড সক্রিয় (Room)" else "অফিস ও অনলাইন অনুমোদিত ভর্তি",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isOffline) StatusLateAmber else MaterialTheme.colorScheme.primary
                )
            }
        }

        if (createdResult != null) {
            val (student, receipt) = createdResult!!
            val receiptDoc = DocumentPreviewData(
                title = "ভর্তি ও প্রথম মাসের বেতন রসিদ",
                subtitle = "রসিদ নং: ${receipt.receiptNo} • তারিখ: ${SchoolDateUtil.todayBnSlash()}",
                filePrefix = "Admission_Receipt_${receipt.receiptNo}",
                badge = "PAID",
                lines = listOf(
                    "শিক্ষার্থী" to "${student.nameBn} (${student.id})",
                    "শ্রেণি ও রোল" to "${student.className} (${student.section}) • রোল ${student.roll.toBn()}",
                    "ভর্তি ফি" to "৳ ${receipt.paidAmount.toBn()}",
                    "আদায়কারী" to receipt.receiverName
                )
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = StatusPresentBg,
                border = BorderStroke(1.dp, StatusPresentGreen)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = StatusPresentGreen, modifier = Modifier.size(54.dp))
                    Text(
                        if (student.status == "অনলাইন আবেদন") "অনলাইন আবেদন গৃহীত" else stringResource(R.string.admission_success_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = StatusPresentGreen
                    )
                    Text("শিক্ষার্থী: ${student.nameBn}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("আইডি: ${student.id} • রসিদ: ${receipt.receiptNo}", style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                    Text("রোল: ${student.roll.toBn()} • ${student.className} (${student.section})", style = MaterialTheme.typography.bodyMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpenStudentProfile(student.id) }, modifier = Modifier.weight(1f)) { Text("প্রোফাইল") }
                        OutlinedButton(onClick = { showIdCardPreview = true }, modifier = Modifier.weight(1f)) { Text("আইডি কার্ড") }
                    }
                    DocumentActionButtons(
                        onPreview = { onPreviewDoc(receiptDoc) },
                        onPdfDownload = { onExportPdf(receiptDoc) },
                        onPrint = { onPrintDoc(receiptDoc) }
                    )
                }
            }
            if (showIdCardPreview) {
                StudentIdCardBottomSheet(
                    student = student,
                    school = state.schoolProfile,
                    onExportPdf = { onExportPdf(buildStudentIdDoc(student)) },
                    onPrintDoc = { onPrintDoc(buildStudentIdDoc(student)) },
                    onEditId = {},
                    onDismiss = { showIdCardPreview = false }
                )
            }
            return
        }

        SegmentedPillBar(
            options = listOf("অফিস / অফলাইন ভর্তি", "অনলাইন আবেদন ও অনুমোদন"),
            selectedIndex = admissionMode,
            onSelect = { admissionMode = it }
        )

        if (admissionMode == 1) {
            val pendingApps = state.students.filter { it.status == "অনলাইন আবেদন" }
            if (pendingApps.isNotEmpty()) {
                SectionHeader(title = "অপেক্ষমাণ অনলাইন আবেদন (${pendingApps.size.toBn()} জন)")
                pendingApps.forEach { appStudent ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, AcademicAmber)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${appStudent.nameBn} (${appStudent.id})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${appStudent.className} • ${appStudent.guardianMobile}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = { onApproveOnlineApplication(appStudent.id) }, shape = RoundedCornerShape(12.dp)) {
                                Text("অনুমোদন করুন")
                            }
                        }
                    }
                }
            }
        }

        SegmentedPillBar(
            options = listOf(
                stringResource(R.string.admission_step_1),
                stringResource(R.string.admission_step_2),
                stringResource(R.string.admission_step_3),
                stringResource(R.string.admission_step_4)
            ),
            selectedIndex = step - 1,
            onSelect = { idx -> if (idx + 1 <= step) step = idx + 1 }
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (step) {
                    1 -> {
                        val existingInClass = state.students.count { it.className == selectedClass && it.section == selectedSection }
                        Text("ধাপ ১ — শ্রেণি নির্বাচন (${state.schoolProfile.academicYear})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeClasses.forEach { cls -> FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ক", "খ", "গ").forEach { sec -> FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text("$sec শাখা") }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("প্রভাতি", "দিবা").forEach { sh -> FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) }) }
                        }
                        Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(12.dp)) {
                            Text(
                                "লাইভ আসন: $selectedClass ($selectedSection) — বর্তমান শিক্ষার্থী ${existingInClass.toBn()} জন (ধারণক্ষমতা ৪০)",
                                style = MaterialTheme.typography.bodySmall,
                                color = OnEmeraldPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    2 -> {
                        Text("ধাপ ২ — শিক্ষার্থীর তথ্য ও ছবি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AvatarImage(
                                photoPath = pickedPhotoPath,
                                fallbackResId = R.drawable.img_student_avatar,
                                contentDescription = "শিক্ষার্থীর ছবি",
                                size = 60.dp,
                                shape = RoundedCornerShape(16.dp)
                            )
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (pickedPhotoPath == null) "গ্যালারি থেকে ছবি দিন" else "ছবি পরিবর্তন করুন")
                            }
                        }
                        OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("শিক্ষার্থীর পূর্ণ নাম") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rollText, onValueChange = { rollText = it }, label = { Text("রোল নং") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("জন্ম তারিখ") }, modifier = Modifier.weight(1.4f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ছেলে", "মেয়ে").forEach { g -> FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) }) }
                            listOf("A+", "B+", "O+", "AB+").forEach { bg -> FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = birthRegNo, onValueChange = { birthRegNo = it }, label = { Text("জন্ম নিবন্ধন নম্বর") }, modifier = Modifier.weight(1.6f))
                            OutlinedTextField(value = birthRegPin, onValueChange = { birthRegPin = it }, label = { Text("PIN") }, modifier = Modifier.weight(0.8f))
                        }
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                    }
                    3 -> {
                        Text("ধাপ ৩ — অভিভাবকের তথ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("পিতার নাম") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("মাতার নাম") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("অভিভাবকের নাম") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = guardianMobile, onValueChange = { guardianMobile = it }, label = { Text("অভিভাবকের মোবাইল") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = occupation, onValueChange = { occupation = it }, label = { Text("পেশা") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("সম্পর্ক") }, modifier = Modifier.weight(1f))
                        }
                    }
                    4 -> {
                        Text("ধাপ ৪ — যাচাই ও জমা", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ProfileSectionCard(
                            title = "ভর্তি সারাংশ",
                            rows = listOf(
                                "শ্রেণি ও শিফট" to "$selectedClass ($selectedSection) • $selectedShift",
                                "শিক্ষার্থী" to studentName.ifBlank { "নতুন শিক্ষার্থী" },
                                "রোল ও জন্ম তারিখ" to "$rollText • $dob",
                                "জন্ম নিবন্ধন ও PIN" to "$birthRegNo • PIN $birthRegPin",
                                "অভিভাবকের মোবাইল" to guardianMobile
                            )
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step > 1) {
                        OutlinedButton(onClick = { step-- }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("পূর্ববর্তী") }
                    }
                    Button(
                        onClick = {
                            if (step < 4) step++ else {
                                createdResult = onSubmitAdmission(
                                    selectedClass, selectedSection, selectedShift,
                                    studentName, rollText.toIntOrNull() ?: 10, dob, gender, bloodGroup, address, birthRegNo, birthRegPin,
                                    fatherName, motherName, guardianName, guardianMobile, occupation, relation,
                                    pickedPhotoPath,
                                    admissionMode == 1
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("admission_next_submit_button")
                    ) {
                        Text(if (step < 4) "পরবর্তী ধাপ" else if (admissionMode == 1) "অনলাইন আবেদন জমা দিন" else "ভর্তি নিশ্চিত করুন")
                    }
                }
            }
        }
    }
}
