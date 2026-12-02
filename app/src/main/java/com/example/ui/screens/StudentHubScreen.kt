package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
    onUpdateStudent: (StudentRecord) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onEditId: (String, String) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onExportCsv: (String, String, List<String>, List<List<String>>) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedSection by remember { mutableStateOf("সকল শাখা") }
    var selectedShift by remember { mutableStateOf("সকল শিফট") }
    var selectedStatus by remember { mutableStateOf("সকল অবস্থা") }
    var currentPage by remember { mutableIntStateOf(0) }
    val pageSize = 6
    var idCardStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var deletingStudent by remember { mutableStateOf<StudentRecord?>(null) }

    val classOptions = remember(state.enabledClasses, state.students) {
        val active = state.enabledClasses.filterValues { it }.keys.toList()
        val fromStudents = state.students.map { it.className }.distinct()
        listOf("সকল শ্রেণি") + (active + fromStudents).distinct()
    }
    val canAdmit = RoleManager.hasPermission(state.currentRole, RbacPermission.MANAGE_ADMISSIONS, state.customPermissions)
    val canCollectFees = RoleManager.hasPermission(state.currentRole, RbacPermission.COLLECT_FEES, state.customPermissions)

    val filtered = remember(state.students, searchQuery, selectedClass, selectedSection, selectedShift, selectedStatus) {
        state.students.filter { s ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                s.nameBn.contains(q, ignoreCase = true) ||
                s.id.contains(q, ignoreCase = true) ||
                s.registrationNo.contains(q, ignoreCase = true) ||
                s.abedonNumber.contains(q, ignoreCase = true) ||
                s.guardianMobile.contains(q) ||
                s.roll.toString() == q ||
                s.roll.toBn() == q
            val matchesClass = selectedClass == "সকল শ্রেণি" || s.className == selectedClass
            val matchesSection = selectedSection == "সকল শাখা" || s.section == selectedSection
            val matchesShift = selectedShift == "সকল শিফট" || s.shift == selectedShift
            val matchesStatus = when (selectedStatus) {
                "সকল অবস্থা" -> true
                "বকেয়া" -> s.totalDue > 0
                else -> s.status == selectedStatus
            }
            matchesQuery && matchesClass && matchesSection && matchesShift && matchesStatus
        }
    }

    val totalPages = ((filtered.size - 1).coerceAtLeast(0) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val pagedStudents = remember(filtered, safePage) {
        val start = safePage * pageSize
        filtered.drop(start).take(pageSize)
    }

    LaunchedEffect(searchQuery, selectedClass, selectedSection, selectedShift, selectedStatus) {
        currentPage = 0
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
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.students_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "মোট ${filtered.size.toBn()} জন • পৃষ্ঠা ${(safePage + 1).toBn()}/${totalPages.toBn()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        val doc = DocumentPreviewData(
                            title = "শিক্ষার্থী তালিকা (${selectedClass})",
                            subtitle = "মোট ${filtered.size.toBn()} জন • শিক্ষাবর্ষ ${state.schoolProfile.academicYear}",
                            filePrefix = "Student_List",
                            badge = "LIST",
                            lines = filtered.map { "${it.id} (রোল ${it.roll.toBn()})" to "${it.nameBn} • ${it.className} (${it.section}) • ${it.guardianMobile}" }
                        )
                        onExportPdf(doc)
                    }
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "PDF তালিকা", tint = EmeraldPrimary)
                }
                IconButton(
                    onClick = {
                        onExportCsv(
                            "শিক্ষার্থী তালিকা",
                            "Students_List",
                            listOf("ID", "RegNo", "Name", "Class", "Section", "Roll", "GuardianMobile", "Due", "Status"),
                            filtered.map { listOf(it.id, it.registrationNo, it.nameBn, it.className, it.section, it.roll.toString(), it.guardianMobile, it.totalDue.toString(), it.status) }
                        )
                    }
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = "CSV তালিকা", tint = SlateIndigo)
                }
                if (canAdmit) {
                    Button(
                        onClick = onStartAdmission,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("start_admission_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_new_admission))
                    }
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
            listOf("সকল শিফট", "প্রভাতি", "দিবা", "দিবারাত্রি").forEach { sh ->
                FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) })
            }
            listOf("সকল অবস্থা", "সক্রিয়", "বকেয়া", "অনলাইন আবেদন", "অফলাইন ড্রাফট", "প্রত্যাখ্যাত").forEach { st ->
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
                items(pagedStudents, key = { it.id }) { student ->
                    StudentListCard(
                        student = student,
                        canCollectFees = canCollectFees,
                        onClick = { onSelectStudent(student.id) },
                        onIdCardClick = { idCardStudent = student },
                        onFeeClick = onOpenFeeCollection,
                        onEditClick = { editingStudent = student },
                        onDeleteClick = { deletingStudent = student },
                        onSmsClick = {
                            SchoolIntentActions.sendSmsApp(
                                context,
                                student.guardianMobile,
                                "${state.schoolProfile.nameBn}: শিক্ষার্থী ${student.nameBn} (${student.className}) সংক্রান্ত তথ্য।"
                            )
                        }
                    )
                }
                if (totalPages > 1) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { if (safePage > 0) currentPage = safePage - 1 },
                                enabled = safePage > 0,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("পূর্ববর্তী")
                            }
                            Text(
                                "পৃষ্ঠা ${(safePage + 1).toBn()} / ${totalPages.toBn()}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
                                enabled = safePage < totalPages - 1,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("পরবর্তী")
                            }
                        }
                    }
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

    if (editingStudent != null) {
        StudentQuickEditDialog(
            student = editingStudent!!,
            onDismiss = { editingStudent = null },
            onSave = { updated ->
                onUpdateStudent(updated)
                editingStudent = null
            }
        )
    }

    if (deletingStudent != null) {
        val target = deletingStudent!!
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text("শিক্ষার্থী মুছে ফেলুন?") },
            text = { Text("${target.nameBn} (${target.id})-কে তালিকা থেকে স্থায়ীভাবে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudent(target.id)
                        deletingStudent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAbsentRed)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = { TextButton(onClick = { deletingStudent = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
private fun StudentListCard(
    student: StudentRecord,
    canCollectFees: Boolean,
    onClick: () -> Unit,
    onIdCardClick: () -> Unit,
    onFeeClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSmsClick: () -> Unit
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
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${student.className} (${student.section}) • রোল: ${student.roll.toBn()} • ${student.shift}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = if (student.status == "সক্রিয়") StatusPresentBg else if (student.status == "প্রত্যাখ্যাত") StatusAbsentBg else AcademicAmberContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                student.status,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (student.status == "সক্রিয়") StatusPresentGreen else if (student.status == "প্রত্যাখ্যাত") StatusAbsentRed else OnAcademicAmberContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        "আইডি: ${student.id} • ${student.guardianMobile}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (student.guardianMobile.isNotBlank()) {
                    IconButton(
                        onClick = { SchoolIntentActions.dialNumber(context, student.guardianMobile) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "অভিভাবককে কল", tint = EmeraldPrimary)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("প্রোফাইল", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = onIdCardClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("ID কার্ড", style = MaterialTheme.typography.labelMedium)
                }
                if (canCollectFees) {
                    TextButton(onClick = onFeeClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("বেতন", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Row {
                    IconButton(onClick = onSmsClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Sms, contentDescription = "SMS", modifier = Modifier.size(17.dp), tint = SlateIndigo)
                    }
                    IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(17.dp), tint = EmeraldPrimary)
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", modifier = Modifier.size(17.dp), tint = StatusAbsentRed)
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
    attendancePercent: Int?,
    receipts: List<FeeReceipt>,
    marksRows: List<MarkEntryRow>,
    certificates: List<CertificateRecord>,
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
    var profileTab by remember { mutableIntStateOf(0) } // 5 tabs: সারসংক্ষেপ, হাজিরা, ফলাফল, বেতন, প্রত্যয়ন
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

        Surface(shape = RoundedCornerShape(24.dp), color = Color.Transparent) {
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

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { SchoolIntentActions.dialNumber(context, student.guardianMobile) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("কল")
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
                Text("SMS")
            }
            OutlinedButton(
                onClick = { showIdCard = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ID কার্ড")
            }
        }

        // 5-Tab Navigation
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("সারসংক্ষেপ", "হাজিরা", "ফলাফল", "বেতন", "প্রত্যয়ন").forEachIndexed { idx, label ->
                FilterChip(
                    selected = profileTab == idx,
                    onClick = { profileTab = idx },
                    label = { Text(label) }
                )
            }
        }

        when (profileTab) {
            0 -> {
                ProfileSectionCard("১. ব্যক্তিগত তথ্য", listOf("জন্ম তারিখ" to student.dob, "লিঙ্গ" to student.gender, "রক্তের গ্রুপ" to student.bloodGroup, "ঠিকানা" to student.address))
                ProfileSectionCard("২. ভর্তি ও শ্রেণি তথ্য", listOf("শিক্ষাবর্ষ" to student.academicYear, "শ্রেণি ও শাখা" to "${student.className} (${student.section})", "শিফট" to student.shift, "আবেদন নম্বর" to student.abedonNumber.ifBlank { "—" }, "অবস্থা" to student.status))
                ProfileSectionCard("৩. পিতা, মাতা ও অভিভাবক", listOf("পিতার নাম" to student.fatherName, "মাতার নাম" to student.motherName, "অভিভাবকের নাম" to "${student.guardianName} (${student.guardianRelation})", "মোবাইল ও পেশা" to "${student.guardianMobile} • ${student.guardianOccupation}"))
                ProfileSectionCard("৪. জন্ম নিবন্ধন রেফারেন্স", listOf("জন্ম নিবন্ধন নম্বর" to student.birthRegNo, "জন্ম নিবন্ধন PIN" to student.birthRegPin.ifBlank { "—" }))
                if (!student.birthCertPhotoPath.isNullOrBlank()) {
                    ProfileSectionCard("সংযুক্ত জন্ম সনদ ছবি", listOf("ফাইল" to "আপলোডকৃত কপি সংরক্ষিত আছে"))
                }
            }
            1 -> {
                ProfileSectionCard(
                    "উপস্থিতি ইতিহাস",
                    listOf(
                        "বার্ষিক উপস্থিতি হার" to (attendancePercent?.let { "${it.toBn()}%" } ?: "হাজিরা রেকর্ড নেই"),
                        "ভর্তির তারিখ" to student.admissionDateBn,
                        "শিক্ষাবর্ষ" to student.academicYear
                    )
                )
            }
            2 -> {
                if (marksRows.isEmpty()) {
                    ProfileSectionCard("ফলাফল ইতিহাস", listOf("তথ্য" to "এই শিক্ষার্থীর কোনো পরীক্ষার নম্বর এখনো এন্ট্রি হয়নি"))
                } else {
                    ProfileSectionCard(
                        "ফলাফল ইতিহাস (${marksRows.size.toBn()}টি বিষয়)",
                        marksRows.map { "${it.examName} (${it.subjectName})" to "${it.obtainedMarks.toBn()}/${it.fullMarks.toBn()} • ${it.grade} (GPA ${it.gpa})" }
                    )
                }
            }
            3 -> {
                ProfileSectionCard(
                    "বেতন সারসংক্ষেপ",
                    listOf(
                        "মাসিক বেতন" to "৳ ${student.monthlyFee.toBn()}",
                        "চলতি মাসে পরিশোধ" to "৳ ${student.paidThisMonth.toBn()}",
                        "মোট বকেয়া" to "৳ ${student.totalDue.toBn()}",
                        "অগ্রিম জমা" to "৳ ${student.advanceBalance.toBn()}"
                    )
                )
                if (receipts.isNotEmpty()) {
                    ProfileSectionCard(
                        "রসিদের ইতিহাস (${receipts.size.toBn()}টি)",
                        receipts.map { "${it.receiptNo} (${it.dateBn})" to "৳${it.paidAmount.toBn()} • ${it.method.labelBn}" }
                    )
                }
            }
            else -> {
                if (certificates.isEmpty()) {
                    ProfileSectionCard("প্রত্যয়ন ও সনদ ইতিহাস", listOf("তথ্য" to "এখনো কোনো প্রত্যয়নপত্র ইস্যু করা হয়নি"))
                } else {
                    ProfileSectionCard(
                        "প্রত্যয়ন ও সনদ ইতিহাস (${certificates.size.toBn()}টি)",
                        certificates.map { "${it.certNo} • ${it.typeBn}" to "${it.dateBn} (${it.purposeBn})" }
                    )
                }
            }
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
        StudentQuickEditDialog(
            student = student,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                onUpdateStudent(updated)
                showEditDialog = false
            }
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

@Composable
private fun StudentQuickEditDialog(
    student: StudentRecord,
    onDismiss: () -> Unit,
    onSave: (StudentRecord) -> Unit
) {
    var editName by remember(student) { mutableStateOf(student.nameBn) }
    var editRoll by remember(student) { mutableStateOf(student.roll.toString()) }
    var editMobile by remember(student) { mutableStateOf(student.guardianMobile) }
    var editAddress by remember(student) { mutableStateOf(student.address) }
    var editClass by remember(student) { mutableStateOf(student.className) }
    var editSection by remember(student) { mutableStateOf(student.section) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("শিক্ষার্থীর তথ্য সম্পাদনা") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("শিক্ষার্থীর নাম") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editClass, onValueChange = { editClass = it }, label = { Text("শ্রেণি") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = editSection, onValueChange = { editSection = it }, label = { Text("শাখা") }, singleLine = true, modifier = Modifier.weight(0.6f))
                }
                OutlinedTextField(value = editRoll, onValueChange = { editRoll = it.filter(Char::isDigit) }, label = { Text("রোল নম্বর") }, singleLine = true)
                OutlinedTextField(value = editMobile, onValueChange = { editMobile = it }, label = { Text("অভিভাবকের মোবাইল") }, singleLine = true)
                OutlinedTextField(value = editAddress, onValueChange = { editAddress = it }, label = { Text("ঠিকানা") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    student.copy(
                        nameBn = editName.ifBlank { student.nameBn },
                        className = editClass.ifBlank { student.className },
                        section = editSection.ifBlank { student.section },
                        roll = editRoll.toIntOrNull() ?: student.roll,
                        guardianMobile = editMobile.ifBlank { student.guardianMobile },
                        address = editAddress.ifBlank { student.address }
                    )
                )
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

private fun buildStudentIdDoc(student: StudentRecord) = DocumentPreviewData(
    title = "অফিশিয়াল স্টুডেন্ট আইডি কার্ড",
    subtitle = "শিক্ষার্থী আইডি: ${student.id} • মেয়াদ: ৩১/১২/${student.academicYear}",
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
        "জরুরি যোগাযোগ" to student.guardianMobile,
        "কার্ডের মেয়াদ" to "৩১/১২/${student.academicYear}"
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
                            AvatarImage(
                                photoPath = school.logoPath,
                                fallbackResId = R.drawable.img_school_crest,
                                contentDescription = school.nameBn,
                                size = 38.dp,
                                shape = CircleShape,
                                modifier = Modifier.background(Color.White, CircleShape)
                            )
                            Column {
                                Text(school.nameBn, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("অফিশিয়াল স্টুডেন্ট আইডি • মেয়াদ: ৩১/১২/${student.academicYear}", color = AcademicAmberContainer, style = MaterialTheme.typography.labelSmall)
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
                                Text("মেয়াদ: ৩১/১২/${student.academicYear}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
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
        photoPath: String?, birthCertPhotoPath: String?,
        isOnlineApplication: Boolean
    ) -> Pair<StudentRecord, FeeReceipt>,
    onApproveOnlineApplication: (String) -> Unit,
    onRejectOnlineApplication: (String) -> Unit,
    onOpenStudentProfile: (String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var admissionMode by remember { mutableIntStateOf(0) } // 0 = Office 1-min Wizard, 1 = Online Applications & Approval
    var step by remember { mutableIntStateOf(1) }

    val activeClasses = remember(state.enabledClasses, state.classConfigs) {
        state.enabledClasses.filterValues { it }.keys.toList()
            .ifEmpty { listOf("প্লে গ্রুপ", "প্রথম শ্রেণি", "দ্বিতীয় শ্রেণি", "তৃতীয় শ্রেণি", "চতুর্থ শ্রেণি", "পঞ্চম শ্রেণি") }
    }

    var selectedClass by remember(activeClasses) { mutableStateOf(activeClasses.firstOrNull { it == "পঞ্চম শ্রেণি" } ?: activeClasses.first()) }
    var selectedSection by remember { mutableStateOf("ক") }
    var selectedShift by remember { mutableStateOf("প্রভাতি") }
    var studentName by remember { mutableStateOf("") }
    var rollText by remember { mutableStateOf(if (state.students.isEmpty()) "1" else (state.students.size + 1).toString()) }
    var dob by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("ছেলে") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var address by remember { mutableStateOf("") }
    var birthRegNo by remember { mutableStateOf("") }
    var birthRegPin by remember { mutableStateOf("") }
    var fatherName by remember { mutableStateOf("") }
    var motherName by remember { mutableStateOf("") }
    var guardianName by remember { mutableStateOf("") }
    var guardianMobile by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var relation by remember { mutableStateOf("") }
    var pickedPhotoPath by remember { mutableStateOf<String?>(null) }
    var birthCertPhotoPath by remember { mutableStateOf<String?>(null) }
    var createdResult by remember { mutableStateOf<Pair<StudentRecord, FeeReceipt>?>(null) }
    var showIdCardPreview by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    SchoolMediaHelper.saveAvatarFromUri(context, uri, "ADM_${System.currentTimeMillis()}")
                }
                pickedPhotoPath = saved
            }
        }
    }

    val birthCertPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    SchoolMediaHelper.saveAvatarFromUri(context, uri, "BCERT_${System.currentTimeMillis()}")
                }
                birthCertPhotoPath = saved
            }
        }
    }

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
                    if (state.isOffline) "অফলাইন ড্রাফট মোড সক্রিয় (Room)" else "১-মিনিটে অফিস ভর্তি ও অনলাইন আবেদন",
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
                badge = if (student.status == "অনলাইন আবেদন") "PENDING" else "PAID",
                lines = listOf(
                    "শিক্ষার্থী" to "${student.nameBn} (${student.id})",
                    "রেজিঃ ও আবেদন নং" to "${student.registrationNo} • ${student.abedonNumber}",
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
                    Text("আইডি: ${student.id} • রেজিঃ ${student.registrationNo}", style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary)
                    Text("আবেদন নং: ${student.abedonNumber} (PIN: ${student.abedonPin}) • রসিদ: ${receipt.receiptNo}", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onOpenStudentProfile(student.id) }, modifier = Modifier.weight(1f)) { Text("প্রোফাইল") }
                        OutlinedButton(onClick = { showIdCardPreview = true }, modifier = Modifier.weight(1f)) { Text("আইডি কার্ড") }
                    }
                    DocumentActionButtons(
                        onPreview = { onPreviewDoc(receiptDoc) },
                        onPdfDownload = { onExportPdf(receiptDoc) },
                        onPrint = { onPrintDoc(receiptDoc) }
                    )
                    FilledTonalButton(
                        onClick = {
                            createdResult = null
                            step = 1
                            studentName = ""
                            rollText = (state.students.size + 2).toString()
                            pickedPhotoPath = null
                            birthCertPhotoPath = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("আরেকজন নতুন ভর্তি করুন")
                    }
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

        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        var expressMode by remember { mutableStateOf(false) }
        var lookupAbedon by remember { mutableStateOf("") }
        var lookupPin by remember { mutableStateOf("") }

        SegmentedPillBar(
            options = listOf("অফিস / অফলাইন ভর্তি", "অনলাইন আবেদন ও অনুমোদন"),
            selectedIndex = admissionMode,
            onSelect = { admissionMode = it }
        )

        val classShiftCount = state.students.count {
            it.className == selectedClass && it.section == selectedSection && it.shift == selectedShift && it.status != "প্রত্যাখ্যাত"
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = EmeraldPrimaryContainer.copy(alpha = 0.6f),
            border = BorderStroke(0.8.dp, EmeraldPrimary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("নিবন্ধনের সারসংক্ষেপ (${state.schoolProfile.academicYear})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OnEmeraldPrimaryContainer)
                    Text("$selectedClass-$selectedSection-$selectedShift", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                }
                Text("মোট ${classShiftCount.toBn()} জন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
            }
        }

        if (admissionMode == 1) {
            val publicAdmissionUrl = "schoolmanage://admission?eiin=${state.schoolProfile.eiin}&year=${state.schoolProfile.academicYear}"
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("অনলাইন ভর্তি আবেদন লিংক (আগত আবেদন এখানে জমা হবে)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(publicAdmissionUrl, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(publicAdmissionUrl))
                                onShowMessage("অনলাইন ভর্তি লিংক কপি হয়েছে")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("লিংক কপি") }
                        Button(
                            onClick = {
                                SchoolIntentActions.openWhatsApp(context, null, "${state.schoolProfile.nameBn} অনলাইন ভর্তি আবেদন লিংক: $publicAdmissionUrl")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("WhatsApp শেয়ার") }
                    }
                }
            }

            // Abedon Number + PIN status check
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("আবেদন নম্বর ও PIN দিয়ে স্ট্যাটাস যাচাই", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lookupAbedon,
                            onValueChange = { lookupAbedon = it },
                            label = { Text("আবেদন নং (ADM-...)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = lookupPin,
                            onValueChange = { lookupPin = it.filter(Char::isDigit).take(6) },
                            label = { Text("PIN") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    if (lookupAbedon.isNotBlank() && lookupPin.length >= 4) {
                        val matchedApp = state.students.find {
                            it.abedonNumber.equals(lookupAbedon.trim(), ignoreCase = true) && it.abedonPin == lookupPin.trim()
                        }
                        Surface(
                            color = if (matchedApp != null) StatusPresentBg else StatusAbsentBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (matchedApp != null) {
                                    "${matchedApp.nameBn} (${matchedApp.className}) — অবস্থা: ${matchedApp.status} • আইডি: ${matchedApp.id}"
                                } else {
                                    "সঠিক আবেদন নম্বর ও ৬-ডিজিট PIN দিন"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (matchedApp != null) StatusPresentGreen else StatusAbsentRed,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                }
            }

            val pendingApps = state.students.filter { it.status == "অনলাইন আবেদন" }
            if (pendingApps.isEmpty()) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Text(
                        "কোনো অপেক্ষমাণ অনলাইন আবেদন নেই",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    )
                }
            } else {
                SectionHeader(title = "অপেক্ষমাণ অনলাইন আবেদন (${pendingApps.size.toBn()} জন)")
                pendingApps.forEach { appStudent ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, AcademicAmber)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${appStudent.nameBn} (${appStudent.abedonNumber.ifBlank { appStudent.id }})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${appStudent.className} (${appStudent.section}) • মোবাইল: ${appStudent.guardianMobile}", style = MaterialTheme.typography.bodySmall)
                                    Text("PIN: ${appStudent.abedonPin} • জন্ম নিবন্ধন: ${appStudent.birthRegNo.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApproveOnlineApplication(appStudent.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("অনুমোদন করুন")
                                }
                                OutlinedButton(
                                    onClick = { onRejectOnlineApplication(appStudent.id) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusAbsentRed),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("প্রত্যাখ্যান")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("১-মিনিট দ্রুত মোড (মাত্র ৩ তথ্য)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text("নাম, রোল ও ১১-ডিজিট মোবাইল দিয়েই তাৎক্ষণিক ভর্তি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = expressMode, onCheckedChange = { expressMode = it })
                }
            }
        }

        if (admissionMode == 0 && expressMode) {
            val admFeeExpress = state.admissionFeePerClass[selectedClass] ?: state.classConfigs[selectedClass]?.admissionFee ?: 2500
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("১-মিনিটে দ্রুত ভর্তি — $selectedClass ($selectedSection • $selectedShift)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeClasses.forEach { cls -> FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (state.classConfigs[selectedClass]?.sections ?: listOf("ক", "খ", "গ")).forEach { sec ->
                            FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text("$sec শাখা") })
                        }
                    }
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("১. শিক্ষার্থীর নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rollText, onValueChange = { rollText = it.filter(Char::isDigit) }, label = { Text("২. রোল নম্বর *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = guardianMobile, onValueChange = { guardianMobile = it }, label = { Text("৩. অভিভাবকের ১১ ডিজিট মোবাইল *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("অটো ভর্তি ফি: ৳${admFeeExpress.toBn()} (বাকি তথ্য পরে প্রোফাইল থেকে যোগ করা যাবে)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = {
                            when {
                                studentName.isBlank() -> onShowMessage("শিক্ষার্থীর নাম লিখুন")
                                rollText.isBlank() -> onShowMessage("রোল নম্বর লিখুন")
                                guardianMobile.filter(Char::isDigit).length < 11 -> onShowMessage("সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন")
                                else -> {
                                    createdResult = onSubmitAdmission(
                                        selectedClass, selectedSection, selectedShift,
                                        studentName, rollText.toIntOrNull() ?: 1, dob, gender, bloodGroup, address, birthRegNo, birthRegPin,
                                        fatherName, motherName, guardianName, guardianMobile, occupation, relation,
                                        pickedPhotoPath, birthCertPhotoPath,
                                        false
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("তাৎক্ষণিক ভর্তি ও আইডি তৈরি করুন")
                    }
                }
            }
            return
        }

        // Step Progress Bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("১-মিনিট দ্রুত ভর্তি ফর্ম", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("ধাপ ${step.toBn()}/৪", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = { step / 4f }, modifier = Modifier.fillMaxWidth())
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

        val classConfig = state.classConfigs[selectedClass]
        val sections = classConfig?.sections ?: listOf("ক", "খ", "গ")
        val capacity = classConfig?.capacity ?: 45
        val admFee = state.admissionFeePerClass[selectedClass] ?: classConfig?.admissionFee ?: 2500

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
                            sections.forEach { sec -> FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text("$sec শাখা") }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("প্রভাতি", "দিবা", "দিবারাত্রি").forEach { sh -> FilterChip(selected = selectedShift == sh, onClick = { selectedShift = sh }, label = { Text(sh) }) }
                        }
                        Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(12.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "লাইভ আসন: $selectedClass ($selectedSection) — বর্তমান ${existingInClass.toBn()} / ধারণক্ষমতা ${capacity.toBn()} জন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnEmeraldPrimaryContainer
                                )
                                Text(
                                    "নির্ধারিত ভর্তি ফি: ৳ ${admFee.toBn()} • মাসিক ফি: ৳ ${(state.monthlyFeePerClass[selectedClass] ?: 700).toBn()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                    2 -> {
                        Text("ধাপ ২ — শিক্ষার্থীর তথ্য, ছবি ও জন্ম সনদ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AvatarImage(
                                photoPath = pickedPhotoPath,
                                fallbackResId = R.drawable.img_student_avatar,
                                contentDescription = "শিক্ষার্থীর ছবি",
                                size = 56.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (pickedPhotoPath == null) "ছবি" else "ছবি যুক্ত")
                            }
                            OutlinedButton(
                                onClick = { birthCertPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (birthCertPhotoPath == null) "জন্ম সনদ" else "সনদ যুক্ত")
                            }
                        }
                        OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("শিক্ষার্থীর পূর্ণ নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = rollText, onValueChange = { rollText = it.filter(Char::isDigit) }, label = { Text("রোল নং *") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("জন্ম তারিখ") }, singleLine = true, modifier = Modifier.weight(1.4f))
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ছেলে", "মেয়ে").forEach { g -> FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) }) }
                            listOf("A+", "B+", "O+", "AB+", "O-").forEach { bg -> FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = birthRegNo, onValueChange = { birthRegNo = it }, label = { Text("জন্ম নিবন্ধন নম্বর") }, modifier = Modifier.weight(1.6f))
                            OutlinedTextField(value = birthRegPin, onValueChange = { birthRegPin = it }, label = { Text("PIN") }, modifier = Modifier.weight(0.8f))
                        }
                        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                    }
                    3 -> {
                        Text("ধাপ ৩ — অভিভাবকের তথ্য", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("পিতার নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("মাতার নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = guardianName, onValueChange = { guardianName = it }, label = { Text("অভিভাবকের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = guardianMobile, onValueChange = { guardianMobile = it }, label = { Text("অভিভাবকের ১১ ডিজিট মোবাইল *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                                "অভিভাবকের মোবাইল" to guardianMobile,
                                "ভর্তি ফি" to "৳ ${admFee.toBn()}"
                            )
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { step = 1 }, modifier = Modifier.weight(1f)) { Text("শ্রেণি সম্পাদনা") }
                            TextButton(onClick = { step = 2 }, modifier = Modifier.weight(1f)) { Text("শিক্ষার্থী সম্পাদনা") }
                            TextButton(onClick = { step = 3 }, modifier = Modifier.weight(1f)) { Text("অভিভাবক সম্পাদনা") }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step > 1) {
                        OutlinedButton(onClick = { step-- }, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("পূর্ববর্তী") }
                    }
                    Button(
                        onClick = {
                            when {
                                step == 2 && studentName.isBlank() -> onShowMessage("শিক্ষার্থীর নাম লিখুন")
                                step == 2 && rollText.isBlank() -> onShowMessage("রোল নম্বর লিখুন")
                                step == 3 && guardianMobile.filter(Char::isDigit).length < 11 -> onShowMessage("সঠিক ১১ ডিজিটের মোবাইল নম্বর দিন")
                                step < 4 -> step++
                                else -> {
                                    createdResult = onSubmitAdmission(
                                        selectedClass, selectedSection, selectedShift,
                                        studentName, rollText.toIntOrNull() ?: 10, dob, gender, bloodGroup, address, birthRegNo, birthRegPin,
                                        fatherName, motherName, guardianName, guardianMobile, occupation, relation,
                                        pickedPhotoPath, birthCertPhotoPath,
                                        admissionMode == 1
                                    )
                                }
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
