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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
fun MoreModulesHubScreen(
    state: SchoolUiState,
    onOpenSubScreen: (SubScreen) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = state.currentRole
    val perms = state.customPermissions
    val items = buildList {
        if (RoleManager.hasPermission(role, RbacPermission.VIEW_OWN_PROFILE, perms)) {
            add(ModuleTile("আমার প্রোফাইল ও আইডি", "ব্যক্তিগত তথ্য ও আইডি কার্ড", Icons.Rounded.Badge, MaterialTheme.colorScheme.primary, SubScreen.STUDENT_PROFILE))
        }
        if (RoleManager.hasPermission(role, RbacPermission.MANAGE_TEACHERS, perms)) {
            add(ModuleTile(stringResource(R.string.teachers_title), "প্রোফাইল, অ্যাকাউন্ট ও বেতন", Icons.Rounded.SupervisorAccount, EmeraldPrimary, SubScreen.TEACHER_MANAGEMENT))
        }
        add(ModuleTile(stringResource(R.string.routine_title), "শ্রেণি, শাখা ও পিরিয়ড রুটিন", Icons.Rounded.CalendarViewWeek, SlateIndigo, SubScreen.CLASS_ROUTINE))
        if (RoleManager.hasPermission(role, RbacPermission.ENTER_MARKS, perms)) {
            add(ModuleTile(stringResource(R.string.marks_title), "৮ বিষয় নম্বর ও ড্রাফট", Icons.Rounded.EditNote, EmeraldVibrant, SubScreen.MARKS_ENTRY))
        }
        if (RoleManager.hasPermission(role, RbacPermission.PUBLISH_RESULTS, perms) ||
            RoleManager.hasPermission(role, RbacPermission.VIEW_OWN_RESULTS, perms)
        ) {
            add(ModuleTile(stringResource(R.string.results_title), "ফলাফল, GPA ও মার্কশিট", Icons.Rounded.EmojiEvents, AcademicAmber, SubScreen.RESULT_PUBLICATION))
        }
        if (RoleManager.hasPermission(role, RbacPermission.BUILD_QUESTION_PAPERS, perms)) {
            add(ModuleTile(stringResource(R.string.questions_title), "MCQ, OMR ও প্রশ্নপত্র PDF", Icons.Rounded.Quiz, SlateIndigo, SubScreen.QUESTION_PAPER))
        }
        if (RoleManager.hasPermission(role, RbacPermission.ISSUE_CERTIFICATES, perms)) {
            add(ModuleTile(stringResource(R.string.certificates_title), "৫ ধরনের সনদ ও প্রিন্ট", Icons.Rounded.WorkspacePremium, StatusLateAmber, SubScreen.CERTIFICATE_GENERATOR))
        }
        add(ModuleTile(stringResource(R.string.notices_title), "বিজ্ঞপ্তি ও অভিভাবক বার্তা", Icons.Rounded.Campaign, EmeraldPrimary, SubScreen.NOTICE_SMS))
        if (RoleManager.hasPermission(role, RbacPermission.VIEW_REPORTS_EXPORT, perms)) {
            add(ModuleTile(stringResource(R.string.reports_title), "৫ ক্যাটাগরি PDF ও CSV", Icons.Rounded.Assessment, EmeraldVibrant, SubScreen.REPORTS_HUB))
        }
        if (RoleManager.hasPermission(role, RbacPermission.MANAGE_SETTINGS_RBAC, perms)) {
            add(ModuleTile(stringResource(R.string.settings_title), "লোগো, রোল ও অনুমতি", Icons.Rounded.Settings, AcademicAmber, SubScreen.SETTINGS_PERMISSIONS))
        }
        add(ModuleTile(stringResource(R.string.sync_queue_title), "Room লোকাল ড্রাফট ও সিঙ্ক", Icons.Rounded.CloudSync, StatusPresentGreen, SubScreen.SYNC_QUEUE))
        add(ModuleTile(stringResource(R.string.about_title), "ভার্সন, গোপনীয়তা নীতি ও সাপোর্ট", Icons.Rounded.Info, SlateIndigo, SubScreen.ABOUT))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("সকল মডিউল ও প্রশাসন", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "RBAC রোল: ${role.titleBn} (${RoleManager.roleConstantFor(role)}) • ${state.activeUserName.ifBlank { role.staffNameBn }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { mod ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenSubScreen(mod.screen) }
                            .testTag("more_tile_${mod.screen.name.lowercase()}"),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(Brush.verticalGradient(listOf(mod.accent.copy(alpha = 0.08f), Color.Transparent)))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(12.dp), color = mod.accent.copy(alpha = 0.16f), modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(mod.icon, contentDescription = mod.title, tint = mod.accent) }
                            }
                            Text(mod.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(mod.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        OutlinedButton(onClick = onLogout, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.btn_logout))
        }
        Spacer(Modifier.height(92.dp))
    }
}

private data class ModuleTile(val title: String, val subtitle: String, val icon: ImageVector, val accent: Color, val screen: SubScreen)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherManagementScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onAddTeacher: (name: String, subject: String, mobile: String, email: String, address: String, assigned: String, salary: Int, joiningDate: String, photoPath: String?) -> Unit,
    onUpdateTeacher: (TeacherRecord) -> Unit,
    onUpdateTeacherPhoto: (String, Uri) -> Unit,
    onPaySalary: (String) -> Unit,
    onDeleteTeacher: (String) -> Unit,
    onToggleTeacherActive: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var profileTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var deletingTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var assignClassTeacher by remember { mutableStateOf<TeacherRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                Text(stringResource(R.string.teachers_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { editingTeacher = null; showAddOrEditDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("add_teacher_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("নতুন শিক্ষক")
            }
        }

        if (state.teachers.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.SupervisorAccount,
                title = "কোনো শিক্ষক যুক্ত করা হয়নি",
                subtitle = "নতুন শিক্ষক যুক্ত করলে প্রোফাইল, হাজিরা ও বেতন পরিচালনা করতে পারবেন।",
                actionLabel = "নতুন শিক্ষক",
                onAction = { editingTeacher = null; showAddOrEditDialog = true }
            )
        } else {
            state.teachers.forEach { t ->
                Surface(
                    modifier = Modifier.clickable { profileTeacher = t },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AvatarImage(
                                photoPath = t.photoPath,
                                fallbackResId = R.drawable.img_teacher_avatar,
                                contentDescription = t.nameBn,
                                size = 54.dp,
                                shape = RoundedCornerShape(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("বিষয়: ${t.subjectBn} • ${t.mobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (t.email.isNotBlank()) {
                                    Text("Gmail: ${t.email}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                }
                                Text("শ্রেণি: ${t.assignedClasses.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Switch(checked = t.accountActive, onCheckedChange = { onToggleTeacherActive(t.id) })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("যোগদান: ${t.joiningDate} • উপস্থিতি ${t.attendancePercent.toBn()}%", style = MaterialTheme.typography.labelSmall)
                            Text(
                                "বেতন: ৳${t.salaryAmount.toBn()} (${t.salaryStatus})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (t.salaryStatus == "পরিশোধিত") StatusPresentGreen else StatusLateAmber
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(
                                onClick = { if (t.mobile.isNotBlank()) SchoolIntentActions.dialNumber(context, t.mobile) },
                                enabled = t.mobile.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier.weight(0.85f)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("কল", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { assignClassTeacher = t },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("শ্রেণি দিন", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            FilledTonalButton(
                                onClick = { onPaySalary(t.id) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1.05f)
                            ) {
                                Text(if (t.salaryStatus == "পরিশোধিত") "পরিশোধিত" else "বেতন দিন", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { editingTeacher = t; showAddOrEditDialog = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deletingTeacher = t }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = StatusAbsentRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    if (profileTeacher != null) {
        val teacher = state.teachers.find { it.id == profileTeacher!!.id } ?: profileTeacher!!
        val teacherRoutine = state.routineSlots.filter { it.teacherName.contains(teacher.nameBn, ignoreCase = true) }
        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) onUpdateTeacherPhoto(teacher.id, uri)
        }
        ModalBottomSheet(onDismissRequest = { profileTeacher = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarImage(
                        photoPath = teacher.photoPath,
                        fallbackResId = R.drawable.img_teacher_avatar,
                        contentDescription = teacher.nameBn,
                        size = 64.dp,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.clickable {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(teacher.nameBn, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${teacher.subjectBn} • ${teacher.id}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                        Text("ছবিতে ট্যাপ করে পরিবর্তন করুন", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("মোবাইল: ${teacher.mobile}", style = MaterialTheme.typography.bodySmall)
                        Text("Gmail: ${teacher.email.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
                        Text("ঠিকানা: ${teacher.address}", style = MaterialTheme.typography.bodySmall)
                        Text("যোগদানের তারিখ: ${teacher.joiningDate}", style = MaterialTheme.typography.bodySmall)
                        Text("দায়িত্বপ্রাপ্ত শ্রেণি: ${teacher.assignedClasses.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        Text("আজকের হাজিরা: ${teacher.todayStatus.labelBn} (প্রবেশ ${teacher.timeInToday} • প্রস্থান ${teacher.timeOutToday})", style = MaterialTheme.typography.bodySmall)
                        Text("বেতন: ৳${teacher.salaryAmount.toBn()} (${teacher.salaryStatus})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
                Text("ক্লাস রুটিন (${teacherRoutine.size.toBn()}টি পিরিয়ড)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (teacherRoutine.isEmpty()) {
                    Text("নির্ধারিত কোনো রুটিন পাওয়া যায়নি", style = MaterialTheme.typography.bodySmall)
                } else {
                    teacherRoutine.forEach { slot ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${slot.dayBn} • পিরিয়ড ${slot.period.toBn()} (${slot.subject})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                Text("${slot.className} (${slot.section}) • ${slot.roomNo}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onPaySalary(teacher.id) }, modifier = Modifier.weight(1f)) { Text("বেতন পরিশোধ") }
                    OutlinedButton(onClick = { profileTeacher = null; editingTeacher = teacher; showAddOrEditDialog = true }, modifier = Modifier.weight(1f)) { Text("সম্পাদনা") }
                }
            }
        }
    }

    if (showAddOrEditDialog) {
        val editTarget = editingTeacher
        var name by remember(editTarget) { mutableStateOf(editTarget?.nameBn ?: "") }
        var subject by remember(editTarget) { mutableStateOf(editTarget?.subjectBn ?: "") }
        var mobile by remember(editTarget) { mutableStateOf(editTarget?.mobile ?: "") }
        var email by remember(editTarget) { mutableStateOf(editTarget?.email ?: "") }
        var address by remember(editTarget) { mutableStateOf(editTarget?.address ?: "") }
        var assigned by remember(editTarget) { mutableStateOf(editTarget?.assignedClasses?.joinToString(", ") ?: "") }
        var salary by remember(editTarget) { mutableStateOf(editTarget?.salaryAmount?.toString() ?: "") }
        var joiningDate by remember(editTarget) { mutableStateOf(editTarget?.joiningDate ?: SchoolDateUtil.todayBnSlash()) }
        var pickedPhoto by remember(editTarget) { mutableStateOf(editTarget?.photoPath) }

        val dialogPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    pickedPhoto = withContext(Dispatchers.IO) {
                        SchoolMediaHelper.saveAvatarFromUri(context, uri, "TCH_NEW_${System.currentTimeMillis()}")
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showAddOrEditDialog = false },
            title = { Text(if (editTarget == null) "নতুন শিক্ষক ও Gmail লগইন" else "শিক্ষকের তথ্য সম্পাদনা") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarImage(photoPath = pickedPhoto, fallbackResId = R.drawable.img_teacher_avatar, contentDescription = "শিক্ষকের ছবি", size = 48.dp, shape = RoundedCornerShape(12.dp))
                        OutlinedButton(onClick = { dialogPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text(if (pickedPhoto == null) "ছবি যোগ করুন" else "ছবি পরিবর্তন")
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("শিক্ষকের নাম *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("শিক্ষকের Gmail (লগইনের জন্য)") }, placeholder = { Text("teacher@gmail.com") }, singleLine = true)
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("পাঠদানের বিষয়") }, singleLine = true)
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true)
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, singleLine = true)
                    OutlinedTextField(value = assigned, onValueChange = { assigned = it }, label = { Text("নির্ধারিত শ্রেণি ও শাখা (কমা দিয়ে)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = salary, onValueChange = { salary = it.filter(Char::isDigit) }, label = { Text("বেতন (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = joiningDate, onValueChange = { joiningDate = it }, label = { Text("যোগদান তারিখ") }, singleLine = true, modifier = Modifier.weight(1.2f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) {
                        onShowMessage("শিক্ষকের নাম লিখুন")
                    } else if (editTarget == null) {
                        onAddTeacher(name, subject, mobile, email, address, assigned, salary.toIntOrNull() ?: 20000, joiningDate, pickedPhoto)
                        showAddOrEditDialog = false
                    } else {
                        onUpdateTeacher(
                            editTarget.copy(
                                nameBn = name.trim(),
                                subjectBn = subject.ifBlank { editTarget.subjectBn },
                                mobile = mobile.ifBlank { editTarget.mobile },
                                email = email.trim().lowercase(),
                                address = address.ifBlank { editTarget.address },
                                assignedClasses = assigned.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { editTarget.assignedClasses },
                                salaryAmount = salary.toIntOrNull() ?: editTarget.salaryAmount,
                                joiningDate = joiningDate.ifBlank { editTarget.joiningDate },
                                photoPath = pickedPhoto
                            )
                        )
                        showAddOrEditDialog = false
                    }
                }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = { TextButton(onClick = { showAddOrEditDialog = false }) { Text(stringResource(R.string.auth_cancel)) } }
        )
    }

    if (deletingTeacher != null) {
        val target = deletingTeacher!!
        AlertDialog(
            onDismissRequest = { deletingTeacher = null },
            title = { Text("শিক্ষক মুছে ফেলুন?") },
            text = { Text("${target.nameBn}-কে তালিকা থেকে মুছে ফেলতে চান?") },
            confirmButton = {
                Button(
                    onClick = { onDeleteTeacher(target.id); deletingTeacher = null },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusAbsentRed)
                ) { Text("মুছে ফেলুন") }
            },
            dismissButton = { TextButton(onClick = { deletingTeacher = null }) { Text("বাতিল") } }
        )
    }

    if (assignClassTeacher != null) {
        val target = assignClassTeacher!!
        var selectedClasses by remember(target) { mutableStateOf(target.assignedClasses.toSet()) }
        var customClass by remember(target) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { assignClassTeacher = null },
            title = { Text("${target.nameBn} — শ্রেণি নির্ধারণ") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("দায়িত্বপ্রাপ্ত শ্রেণিসমূহ বাছুন:", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.enabledClasses.keys.forEach { cls ->
                            val isSelected = cls in selectedClasses
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedClasses = if (isSelected) selectedClasses - cls else selectedClasses + cls
                                },
                                label = { Text(cls) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customClass,
                        onValueChange = { customClass = it },
                        label = { Text("অতিরিক্ত শ্রেণি/শাখা (কমা দিয়ে)") },
                        placeholder = { Text("যেমন: ষষ্ঠ শ্রেণি-ক, সপ্তম শ্রেণি") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val extra = customClass.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    val merged = (selectedClasses + extra).toList().ifEmpty { target.assignedClasses }
                    onUpdateTeacher(target.copy(assignedClasses = merged))
                    assignClassTeacher = null
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { assignClassTeacher = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun ClassRoutineScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onToggleClassEnabled: (String) -> Unit,
    onUpdateClassConfig: (className: String, enabled: Boolean, capacity: Int, shift: String, sections: List<String>) -> Unit,
    onAddRoutineSlot: (String, Int, String, String, String, String, String, String) -> Unit,
    onUpdateRoutineSlot: (RoutineSlot) -> Unit,
    onDeleteRoutineSlot: (String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedDay by remember { mutableStateOf("রবিবার") }
    var selectedRoutineClass by remember { mutableStateOf("সকল শ্রেণি") }
    var showSlotDialog by remember { mutableStateOf(false) }
    var editingSlot by remember { mutableStateOf<RoutineSlot?>(null) }
    var editingClassConfig by remember { mutableStateOf<ClassConfig?>(null) }

    val days = listOf("শনিবার", "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার")
    val daySlots = state.routineSlots
        .filter { it.dayBn == selectedDay && (selectedRoutineClass == "সকল শ্রেণি" || it.className == selectedRoutineClass) }
        .sortedBy { it.period }

    val routineDoc = remember(selectedDay, selectedRoutineClass, daySlots) {
        DocumentPreviewData(
            title = "সাপ্তাহিক ক্লাস রুটিন — $selectedDay ($selectedRoutineClass)",
            subtitle = "তারিখ: ${SchoolDateUtil.todayBnSlash()}",
            filePrefix = "Routine_${selectedDay}_${selectedRoutineClass}",
            badge = "ROUTINE",
            lines = daySlots.map { slot ->
                "পিরিয়ড ${slot.period.toBn()} (${slot.timeRange} • ${slot.roomNo})" to "${slot.subject} • ${slot.className} (${slot.section}) • ${slot.teacherName}"
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                Text(stringResource(R.string.routine_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (!state.currentRole.isTeacherOnly) {
                FilledTonalButton(onClick = { editingSlot = null; showSlotDialog = true }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("পিরিয়ড যোগ")
                }
            }
        }

        SectionHeader(title = "সাপ্তাহিক ক্লাস রুটিন (পিরিয়ড ১–৭)")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { d -> FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d) }) }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("সকল শ্রেণি") + state.enabledClasses.filterValues { it }.keys).distinct().forEach { cls ->
                FilterChip(selected = selectedRoutineClass == cls, onClick = { selectedRoutineClass = cls }, label = { Text(cls) })
            }
        }

        if (daySlots.isEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                Text("এই দিনে কোনো পিরিয়ড যোগ করা হয়নি", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(14.dp))
            }
        } else {
            daySlots.forEach { slot ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (slot.hasConflict) StatusAbsentBg else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, if (slot.hasConflict) StatusAbsentRed else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("পিরিয়ড ${slot.period.toBn()} • ${slot.subject} (${slot.className} - ${slot.section})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("শিক্ষক: ${slot.teacherName} • সময়: ${slot.timeRange} • ${slot.roomNo}", style = MaterialTheme.typography.bodySmall)
                            if (slot.hasConflict) Text("সতর্কতা: একই সময়ে শিক্ষকের অন্য ক্লাসের সময় সংঘর্ষ রয়েছে!", style = MaterialTheme.typography.labelSmall, color = StatusAbsentRed)
                        }
                        if (!state.currentRole.isTeacherOnly) {
                            Row {
                                IconButton(onClick = { editingSlot = slot; showSlotDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(18.dp), tint = EmeraldPrimary)
                                }
                                IconButton(onClick = { onDeleteRoutineSlot(slot.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", modifier = Modifier.size(18.dp), tint = StatusAbsentRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        DocumentActionButtons(
            onPreview = { onPreviewDoc(routineDoc) },
            onPdfDownload = { onExportPdf(routineDoc) },
            onPrint = { onPrintDoc(routineDoc) }
        )

        if (!state.currentRole.isTeacherOnly) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(title = "শ্রেণি ও শাখা কনফিগারেশন")
                TextButton(onClick = {
                    editingClassConfig = ClassConfig(className = "", enabled = true, capacity = 45, shift = "প্রভাতি", sections = listOf("ক", "খ"))
                }) {
                    Text("+ নতুন শ্রেণি")
                }
            }
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.enabledClasses.forEach { (clsName, enabled) ->
                        val cfg = state.classConfigs[clsName] ?: ClassConfig(clsName, enabled)
                        val clsStudentCount = state.students.count {
                            it.className == clsName && it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত"
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f).clickable { editingClassConfig = cfg }) {
                                Text(clsName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "শিক্ষার্থী: ${clsStudentCount.toBn()} জন • ${cfg.sections.size.toBn()}টি শাখা (${cfg.sections.joinToString(", ")}) • আসন: ${cfg.capacity.toBn()} • ${cfg.shift}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingClassConfig = cfg }) {
                                Icon(Icons.Outlined.Tune, contentDescription = "সেটআপ", modifier = Modifier.size(18.dp), tint = EmeraldPrimary)
                            }
                            Switch(checked = enabled, onCheckedChange = { onToggleClassEnabled(clsName) })
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    if (showSlotDialog) {
        val editTarget = editingSlot
        var period by remember(editTarget) { mutableIntStateOf(editTarget?.period ?: 1) }
        var timeRange by remember(editTarget) { mutableStateOf(editTarget?.timeRange ?: "") }
        var className by remember(editTarget) { mutableStateOf(editTarget?.className ?: "") }
        var section by remember(editTarget) { mutableStateOf(editTarget?.section ?: "ক") }
        var subject by remember(editTarget) { mutableStateOf(editTarget?.subject ?: "") }
        var teacher by remember(editTarget) { mutableStateOf(editTarget?.teacherName ?: (state.teachers.firstOrNull()?.nameBn ?: "")) }
        var roomNo by remember(editTarget) { mutableStateOf(editTarget?.roomNo ?: "") }

        AlertDialog(
            onDismissRequest = { showSlotDialog = false },
            title = { Text(if (editTarget == null) "নতুন ক্লাস পিরিয়ড ($selectedDay)" else "পিরিয়ড সম্পাদনা") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("পিরিয়ড বাছুন (১–৭):", style = MaterialTheme.typography.labelSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..7).forEach { p ->
                            FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.toBn()) })
                        }
                    }
                    OutlinedTextField(value = timeRange, onValueChange = { timeRange = it }, label = { Text("সময়সীমা") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("শ্রেণি") }, singleLine = true, modifier = Modifier.weight(1.4f))
                        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("শাখা") }, singleLine = true, modifier = Modifier.weight(0.6f))
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("বিষয়") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("শিক্ষকের নাম") }, singleLine = true)
                    OutlinedTextField(value = roomNo, onValueChange = { roomNo = it }, label = { Text("রুম / কক্ষ নং") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (editTarget == null) {
                        onAddRoutineSlot(selectedDay, period, timeRange, className, section, subject, teacher, roomNo)
                    } else {
                        onUpdateRoutineSlot(
                            editTarget.copy(
                                period = period,
                                timeRange = timeRange,
                                className = className,
                                section = section,
                                subject = subject,
                                teacherName = teacher,
                                roomNo = roomNo
                            )
                        )
                    }
                    showSlotDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showSlotDialog = false }) { Text("বাতিল") } }
        )
    }

    if (editingClassConfig != null) {
        val cfg = editingClassConfig!!
        var clsName by remember(cfg) { mutableStateOf(cfg.className) }
        var enabled by remember(cfg) { mutableStateOf(cfg.enabled) }
        var capacity by remember(cfg) { mutableStateOf(cfg.capacity.toString()) }
        var shift by remember(cfg) { mutableStateOf(cfg.shift) }
        var sectionsText by remember(cfg) { mutableStateOf(cfg.sections.joinToString(", ")) }

        AlertDialog(
            onDismissRequest = { editingClassConfig = null },
            title = { Text("শ্রেণি ও শাখা কনফিগারেশন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = clsName, onValueChange = { clsName = it }, label = { Text("শ্রেণির নাম") }, singleLine = true)
                    OutlinedTextField(value = sectionsText, onValueChange = { sectionsText = it }, label = { Text("শাখাসমূহ (ক, খ, গ)") }, singleLine = true)
                    OutlinedTextField(value = capacity, onValueChange = { capacity = it.filter(Char::isDigit) }, label = { Text("আসন সংখ্যা") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("প্রভাতি", "দিবা", "দিবারাত্রি").forEach { sh ->
                            FilterChip(selected = shift == sh, onClick = { shift = sh }, label = { Text(sh) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("শ্রেণি সক্রিয় রাখুন")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (clsName.isBlank()) return@Button
                    val secs = sectionsText.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listOf("ক") }
                    onUpdateClassConfig(clsName.trim(), enabled, capacity.toIntOrNull() ?: 45, shift, secs)
                    editingClassConfig = null
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { editingClassConfig = null }) { Text("বাতিল") } }
        )
    }
}
