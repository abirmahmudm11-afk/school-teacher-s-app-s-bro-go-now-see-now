package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun CertificateScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onIssueCertificate: (typeBn: String, studentId: String, purposeBn: String, issueDateBn: String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    val certTypes = listOf("প্রত্যয়নপত্র", "চারিত্রিক সনদ", "ভর্তি প্রত্যয়ন", "Transfer Certificate", "প্রশংসাপত্র")
    var selectedType by remember { mutableStateOf(certTypes.first()) }
    var selectedStudentId by remember(state.students) { mutableStateOf(state.students.firstOrNull()?.id) }
    val selectedStudent = state.students.find { it.id == selectedStudentId } ?: state.students.firstOrNull()
    var purposeBn by remember { mutableStateOf("উচ্চতর শ্রেণিতে ভর্তির জন্য") }
    var issueDateBn by remember { mutableStateOf(SchoolDateUtil.todayBnSlash()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Text("প্রত্যয়নপত্র ও সনদ জেনারেটর", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (selectedStudent == null) {
            EmptyStateCard(
                icon = Icons.Outlined.WorkspacePremium,
                title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                subtitle = "প্রথমে শিক্ষার্থী ভর্তি করলে প্রত্যয়নপত্র ও সনদ তৈরি করা যাবে।"
            )
        } else {
            val bodyText = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, ${selectedStudent.nameBn}, পিতা: ${selectedStudent.fatherName}, মাতা: ${selectedStudent.motherName}, অত্র প্রতিষ্ঠানের ${selectedStudent.className} (রোল: ${selectedStudent.roll.toBn()}, আইডি: ${selectedStudent.id})-এর একজন নিয়মিত ও অধ্যবসায়ী শিক্ষার্থী। উদ্দেশ্য: $purposeBn। আমার জানামতে তাঁর স্বভাব-চরিত্র উত্তম। আমি তাঁর সর্বাঙ্গীণ উন্নতি কামনা করি।"

            val certDoc = remember(selectedType, selectedStudent, purposeBn, issueDateBn, state.certificates.size) {
                DocumentPreviewData(
                    title = selectedType,
                    subtitle = "সনদ নং: CRT-2026-0${21 + state.certificates.size} • তারিখ: $issueDateBn",
                    filePrefix = "Certificate_${selectedStudent.id}",
                    badge = "OFFICIAL",
                    lines = listOf(
                        "শিক্ষার্থীর নাম" to selectedStudent.nameBn,
                        "আইডি ও রেজিঃ" to "${selectedStudent.id} • ${selectedStudent.registrationNo}",
                        "পিতা ও মাতা" to "${selectedStudent.fatherName} / ${selectedStudent.motherName}",
                        "শ্রেণি ও রোল" to "${selectedStudent.className} (${selectedStudent.section}) • রোল ${selectedStudent.roll.toBn()}",
                        "উদ্দেশ্য" to purposeBn,
                        "ইস্যুর তারিখ" to issueDateBn
                    ),
                    bodyParagraph = bodyText,
                    footerRight = "${state.schoolProfile.principalName} (প্রধান শিক্ষক)"
                )
            }

            Text("সনদের ধরন নির্বাচন করুন:", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                certTypes.forEach { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                }
            }

            Text("শিক্ষার্থী নির্বাচন (অটো-ফিল):", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.students.forEach { s ->
                    FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudentId = s.id }, label = { Text("${s.nameBn} (${s.id})") })
                }
            }

            OutlinedTextField(
                value = purposeBn,
                onValueChange = { purposeBn = it },
                label = { Text("প্রত্যয়নের উদ্দেশ্য") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = issueDateBn,
                onValueChange = { issueDateBn = it },
                label = { Text("ইস্যুর তারিখ") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(2.dp, AcademicAmber),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF7))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AvatarImage(
                        photoPath = state.schoolProfile.logoPath,
                        fallbackResId = R.drawable.img_school_crest,
                        contentDescription = state.schoolProfile.nameBn,
                        size = 48.dp,
                        shape = CircleShape
                    )
                    Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Text("${state.schoolProfile.addressBn} • EIIN: ${state.schoolProfile.eiin}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563))
                    Surface(color = AcademicAmberContainer, shape = RoundedCornerShape(50)) {
                        Text(selectedType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnAcademicAmberContainer, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("সনদ নং: CRT-2026-0${21 + state.certificates.size}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                        Text("তারিখ: $issueDateBn", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                    }
                    HorizontalDivider()
                    Text(text = bodyText, style = MaterialTheme.typography.bodySmall, color = Color(0xFF1F2937))
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("বিদ্যালয়ের সিল", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.schoolProfile.principalName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("প্রধান শিক্ষক", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563))
                        }
                    }
                }
            }

            Button(
                onClick = { onIssueCertificate(selectedType, selectedStudent.id, purposeBn, issueDateBn) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.Verified, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("সনদ Room ডাটাবেজে সংরক্ষণ করুন")
            }

            DocumentActionButtons(
                onPreview = { onPreviewDoc(certDoc) },
                onPdfDownload = { onExportPdf(certDoc) },
                onPrint = { onPrintDoc(certDoc) }
            )
        }

        SectionHeader(title = "পূর্ববর্তী সনদের ইতিহাস (${state.certificates.size.toBn()}টি)")
        if (state.certificates.isEmpty()) {
            Text("এখনো কোনো সনদ ইস্যু করা হয়নি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            state.certificates.forEach { c ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.certNo} • ${c.typeBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${c.studentName} (${c.className})", style = MaterialTheme.typography.bodySmall)
                            if (c.purposeBn.isNotBlank()) {
                                Text("উদ্দেশ্য: ${c.purposeBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(c.dateBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
fun NoticeSmsScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onSendNotice: (title: String, body: String, audience: String, isPinned: Boolean) -> Unit,
    onUpdateNotice: (NoticeItem) -> Unit,
    onToggleNoticePin: (String) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSendSms: (template: String, recipient: String, count: Int, messageBody: String, targetPhones: List<String>) -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("সকল শিক্ষার্থী") }
    var isPinned by remember { mutableStateOf(false) }
    var editingNotice by remember { mutableStateOf<NoticeItem?>(null) }

    // SMS Composer state
    var smsTargetType by remember { mutableStateOf("শ্রেণি") } // একজন, শ্রেণি, সবাই
    var smsSelectedClass by remember { mutableStateOf("পঞ্চম শ্রেণি") }
    var smsSelectedStudent by remember { mutableStateOf(state.students.firstOrNull()) }
    var smsTemplateText by remember { mutableStateOf("{school}: প্রিয় {name}, আপনার বকেয়া বেতন {due} পরিশোধ করার অনুরোধ রইল।") }

    val sortedNotices = remember(state.notices) {
        state.notices.sortedByDescending { it.isPinned }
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
            Text("নোটিশ বোর্ড ও এসএমএস", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        SegmentedPillBar(
            options = if (state.currentRole.isTeacherOnly) listOf("নোটিশ বোর্ড") else listOf("নোটিশ বোর্ড", "SMS ও টেমপ্লেট"),
            selectedIndex = tab,
            onSelect = { tab = it }
        )

        if (tab == 0) {
            if (!state.currentRole.isTeacherOnly) {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("নতুন নোটিশ প্রকাশ করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("নোটিশের শিরোনাম") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("বিস্তারিত বিবরণ") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("সকল শিক্ষার্থী", "পঞ্চম শ্রেণি", "চতুর্থ শ্রেণি", "সকল শিক্ষক", "একজন শিক্ষার্থী").forEach { aud ->
                                FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("শীর্ষে পিন (Pin) করে রাখুন", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                        }
                        Button(
                            onClick = {
                                onSendNotice(title, body, audience, isPinned)
                                title = ""
                                body = ""
                                isPinned = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("নোটিশ প্রকাশ করুন")
                        }
                    }
                }
            }

            if (sortedNotices.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Campaign,
                    title = "কোনো নোটিশ প্রকাশিত হয়নি",
                    subtitle = "নতুন নোটিশ প্রকাশ করলে এখানে দেখা যাবে।"
                )
            } else {
                sortedNotices.forEach { n ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = if (n.isPinned) AcademicAmberContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface),
                        border = BorderStroke(0.8.dp, if (n.isPinned) AcademicAmber else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    if (n.isPinned) Icon(Icons.Rounded.PushPin, contentDescription = "পিন করা", tint = AcademicAmber, modifier = Modifier.size(16.dp))
                                    Text(n.titleBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                if (!state.currentRole.isTeacherOnly) {
                                    Row {
                                        IconButton(onClick = { onToggleNoticePin(n.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.PushPin, contentDescription = "পিন", modifier = Modifier.size(16.dp), tint = if (n.isPinned) AcademicAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { editingNotice = n }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(16.dp), tint = EmeraldPrimary)
                                        }
                                        IconButton(onClick = { onDeleteNotice(n.id) }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", modifier = Modifier.size(16.dp), tint = StatusAbsentRed)
                                        }
                                    }
                                }
                            }
                            Text(n.bodyBn, style = MaterialTheme.typography.bodySmall)
                            Text("${n.audienceBn} • ${n.dateBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        } else {
            val previewStudent = smsSelectedStudent ?: state.students.firstOrNull()
            val targetStudents = when (smsTargetType) {
                "একজন" -> listOfNotNull(previewStudent)
                "শ্রেণি" -> state.students.filter { it.className == smsSelectedClass }
                else -> state.students
            }
            val livePreview = if (previewStudent != null) {
                smsTemplateText
                    .replace("{school}", state.schoolProfile.nameBn)
                    .replace("{name}", previewStudent.nameBn)
                    .replace("{due}", "৳${previewStudent.totalDue.toBn()}")
                    .replace("{class}", previewStudent.className)
            } else smsTemplateText

            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("প্রাপক নির্বাচন ও অটো-নাম প্রিভিউ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("একজন", "শ্রেণি", "সবাই").forEach { mode ->
                            FilterChip(selected = smsTargetType == mode, onClick = { smsTargetType = mode }, label = { Text(mode) })
                        }
                    }
                    if (smsTargetType == "শ্রেণি") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.enabledClasses.filterValues { it }.keys.forEach { c ->
                                FilterChip(selected = smsSelectedClass == c, onClick = { smsSelectedClass = c }, label = { Text(c) })
                            }
                        }
                    } else if (smsTargetType == "একজন") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.students.take(8).forEach { s ->
                                FilterChip(selected = previewStudent?.id == s.id, onClick = { smsSelectedStudent = s }, label = { Text(s.nameBn) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = smsTemplateText,
                        onValueChange = { smsTemplateText = it },
                        label = { Text("বার্তা ({name}, {due}, {class} ব্যবহার করুন)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            "লাইভ প্রিভিউ (${targetStudents.size.toBn()} জন):\n$livePreview",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldPrimaryContainer,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val phones = targetStudents.map { it.guardianMobile }.filter { it.isNotBlank() }
                            onSendSms("কাস্টম অটো-নাম বার্তা", "$smsTargetType (${targetStudents.size.toBn()} জন)", targetStudents.size, livePreview, phones)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("send_custom_sms_button")
                    ) {
                        Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${targetStudents.size.toBn()} জন অভিভাবককে SMS পাঠান")
                    }
                }
            }

            val templates = listOf(
                Triple("ভর্তি নিশ্চিতকরণ", "নতুন ভর্তি হওয়া অভিভাবক", state.students),
                Triple("বকেয়া বেতন তাগাদা", "বকেয়া তালিকাভুক্ত অভিভাবক", state.students.filter { it.totalDue > 0 }),
                Triple("পরীক্ষার রুটিন প্রকাশ", "সকল শ্রেণির অভিভাবক", state.students),
                Triple("ফলাফল প্রকাশ", "পঞ্চম শ্রেণির অভিভাবক", state.students.filter { it.className == "পঞ্চম শ্রেণি" }),
                Triple(
                    "অনুপস্থিতি সতর্কতা",
                    "আজকের অনুপস্থিত শিক্ষার্থী",
                    state.liveAttendanceLogs
                        .filter { it.status == AttendanceStatus.ABSENT }
                        .mapNotNull { log -> state.students.find { it.id == log.studentId } }
                )
            )
            templates.forEach { (tpl, rec, matchedStudents) ->
                val cnt = matchedStudents.size
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("প্রাপক: $rec (${cnt.toBn()} জন)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = {
                            val bodyMsg = "${state.schoolProfile.nameBn}: $tpl — $rec"
                            val phones = matchedStudents.map { it.guardianMobile }.filter { it.isNotBlank() }
                            onSendSms(tpl, rec, cnt, bodyMsg, phones)
                        }, shape = RoundedCornerShape(12.dp)) {
                            Text("পাঠান")
                        }
                    }
                }
            }

            SectionHeader(title = "SMS প্রেরণের ইতিহাস")
            if (state.smsLogs.isEmpty()) {
                Text("এখনো কোনো SMS পাঠানো হয়নি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                state.smsLogs.forEach { log ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${log.templateBn} (${log.count.toBn()} টি)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(log.recipientBn, style = MaterialTheme.typography.bodySmall)
                                if (log.messageBody.isNotBlank()) {
                                    Text(log.messageBody, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("${log.statusBn}\n${log.timeBn}", style = MaterialTheme.typography.labelSmall, color = StatusPresentGreen)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }

    if (editingNotice != null) {
        val target = editingNotice!!
        var editTitle by remember(target) { mutableStateOf(target.titleBn) }
        var editBody by remember(target) { mutableStateOf(target.bodyBn) }
        var editAudience by remember(target) { mutableStateOf(target.audienceBn) }
        AlertDialog(
            onDismissRequest = { editingNotice = null },
            title = { Text("নোটিশ সম্পাদনা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("শিরোনাম") })
                    OutlinedTextField(value = editBody, onValueChange = { editBody = it }, label = { Text("বিস্তারিত") })
                    OutlinedTextField(value = editAudience, onValueChange = { editAudience = it }, label = { Text("প্রাপক") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateNotice(target.copy(titleBn = editTitle, bodyBn = editBody, audienceBn = editAudience))
                    editingNotice = null
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { editingNotice = null }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun ReportsHubScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onExportCsv: (String, String, List<String>, List<List<String>>) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    var categoryTab by remember { mutableIntStateOf(0) } // 5 category tabs
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedSection by remember { mutableStateOf("সকল শাখা") }
    var selectedExam by remember(state.exams) { mutableStateOf(state.exams.firstOrNull()?.examName ?: "") }
    var dateFrom by remember { mutableStateOf(SchoolDateUtil.todayBnSlash()) }
    var dateTo by remember { mutableStateOf(SchoolDateUtil.todayBnSlash()) }

    val categories = listOf("ভর্তি ও শিক্ষার্থী", "বেতন ও বকেয়া", "হাজিরা", "শিক্ষক", "ফলাফল")

    data class ReportSpec(
        val title: String,
        val desc: String,
        val prefix: String,
        val headers: List<String>,
        val rows: List<List<String>>,
        val doc: DocumentPreviewData
    )

    val filteredStudents = remember(state.students, selectedClass, selectedSection) {
        state.students.filter {
            (selectedClass == "সকল শ্রেণি" || it.className == selectedClass) &&
                (selectedSection == "সকল শাখা" || it.section == selectedSection)
        }
    }

    val specs = remember(state, categoryTab, filteredStudents, selectedExam, dateFrom, dateTo) {
        val periodLabel = "$dateFrom — $dateTo"
        when (categoryTab) {
            0 -> listOf(
                ReportSpec(
                    title = "ভর্তি ও শিক্ষার্থী রিপোর্ট ($selectedClass • $selectedSection)",
                    desc = "মোট ${filteredStudents.size.toBn()} জন শিক্ষার্থী • সময়কাল: $periodLabel",
                    prefix = "Students_Report",
                    headers = listOf("ID", "RegNo", "Name", "Class", "Section", "Roll", "Guardian Mobile"),
                    rows = filteredStudents.map { listOf(it.id, it.registrationNo, it.nameBn, it.className, it.section, it.roll.toString(), it.guardianMobile) },
                    doc = DocumentPreviewData(
                        title = "শিক্ষার্থী ও ভর্তি তালিকা রিপোর্ট",
                        subtitle = "$selectedClass ($selectedSection) • মোট ${filteredStudents.size.toBn()} জন • $periodLabel",
                        filePrefix = "Students_Report",
                        badge = "REPORT",
                        lines = filteredStudents.map { "${it.id} (${it.className})" to "${it.nameBn} • রোল ${it.roll.toBn()}" }
                    )
                )
            )
            1 -> {
                val filteredReceipts = state.receipts.filter { r ->
                    selectedClass == "সকল শ্রেণি" || r.className.contains(selectedClass)
                }
                val dueStudents = filteredStudents.filter { it.totalDue > 0 }
                listOf(
                    ReportSpec(
                        title = "বেতন আদায় রিপোর্ট ($periodLabel)",
                        desc = "মোট ${filteredReceipts.size.toBn()}টি রসিদ • মোট আদায় ৳${filteredReceipts.sumOf { it.paidAmount }.toBn()}",
                        prefix = "Fee_Collection_Report",
                        headers = listOf("ReceiptNo", "StudentID", "StudentName", "FeeType", "Paid", "Waiver", "Method", "Date"),
                        rows = filteredReceipts.map { listOf(it.receiptNo, it.studentId, it.studentName, it.feeType, it.paidAmount.toString(), it.waiverAmount.toString(), it.method.labelBn, it.dateBn) },
                        doc = DocumentPreviewData(
                            title = "বেতন আদায় রিপোর্ট",
                            subtitle = "মোট আদায়: ৳${filteredReceipts.sumOf { it.paidAmount }.toBn()} • $periodLabel",
                            filePrefix = "Fee_Collection_Report",
                            badge = "FINANCE",
                            lines = filteredReceipts.map { "${it.receiptNo} (${it.studentName})" to "৳${it.paidAmount.toBn()} • ${it.method.labelBn}" }
                        )
                    ),
                    ReportSpec(
                        title = "বকেয়া বেতন রিপোর্ট ($selectedClass)",
                        desc = "বকেয়া শিক্ষার্থী: ${dueStudents.size.toBn()} জন • মোট বকেয়া ৳${dueStudents.sumOf { it.totalDue }.toBn()}",
                        prefix = "Due_Report",
                        headers = listOf("StudentID", "Name", "Class", "DueAmount", "GuardianMobile"),
                        rows = dueStudents.map { listOf(it.id, it.nameBn, it.className, it.totalDue.toString(), it.guardianMobile) },
                        doc = DocumentPreviewData(
                            title = "বকেয়া বেতন তালিকা",
                            subtitle = "মোট বকেয়া: ৳${dueStudents.sumOf { it.totalDue }.toBn()} • $periodLabel",
                            filePrefix = "Due_Report",
                            badge = "DUE LIST",
                            lines = dueStudents.map { "${it.nameBn} (${it.className})" to "৳${it.totalDue.toBn()} • ${it.guardianMobile}" }
                        )
                    )
                )
            }
            2 -> {
                val dateMap = state.allAttendanceRecords
                    .filter { it.dateKey == state.selectedAttendanceDateKey }
                    .associateBy { it.studentId }
                listOf(
                    ReportSpec(
                        title = "শিক্ষার্থী উপস্থিতি রিপোর্ট ($selectedClass • $selectedSection)",
                        desc = "তারিখ: ${state.selectedAttendanceDateLabel} • ${filteredStudents.size.toBn()} জন",
                        prefix = "Student_Attendance_Report",
                        headers = listOf("StudentID", "Name", "Class", "Section", "Status"),
                        rows = filteredStudents.map { stu ->
                            val stLabel = dateMap[stu.id]?.let { rec ->
                                runCatching { AttendanceStatus.valueOf(rec.status).labelBn }.getOrNull()
                            } ?: "অচিহ্নিত"
                            listOf(stu.id, stu.nameBn, stu.className, stu.section, stLabel)
                        },
                        doc = DocumentPreviewData(
                            title = "দৈনিক শিক্ষার্থী উপস্থিতি রিপোর্ট",
                            subtitle = "${state.selectedAttendanceDateLabel} • $selectedClass",
                            filePrefix = "Student_Attendance_Report",
                            badge = "ATTENDANCE",
                            lines = filteredStudents.map { stu ->
                                val stLabel = dateMap[stu.id]?.let { rec ->
                                    runCatching { AttendanceStatus.valueOf(rec.status).labelBn }.getOrNull()
                                } ?: "অচিহ্নিত"
                                "${stu.roll.toBn()}. ${stu.nameBn}" to stLabel
                            }
                        )
                    )
                )
            }
            3 -> listOf(
                ReportSpec(
                    title = "শিক্ষক উপস্থিতি ও বেতন রিপোর্ট",
                    desc = "মোট ${state.teachers.size.toBn()} জন শিক্ষকের প্রবেশ-প্রস্থান ও বেতন তথ্য",
                    prefix = "Teacher_Report",
                    headers = listOf("TeacherID", "Name", "Subject", "InTime", "OutTime", "Status", "Salary"),
                    rows = state.teachers.map { listOf(it.id, it.nameBn, it.subjectBn, it.timeInToday, it.timeOutToday, it.todayStatus.labelBn, it.salaryAmount.toString()) },
                    doc = DocumentPreviewData(
                        title = "শিক্ষক উপস্থিতি ও বেতন রিপোর্ট",
                        subtitle = "সময়কাল: $periodLabel",
                        filePrefix = "Teacher_Report",
                        badge = "STAFF",
                        lines = state.teachers.map { "${it.nameBn} (${it.subjectBn})" to "${it.todayStatus.labelBn} • ৳${it.salaryAmount.toBn()}" }
                    )
                )
            )
            else -> {
                val filteredMarks = state.marksRows.filter { m ->
                    m.examName == selectedExam && filteredStudents.any { it.id == m.studentId }
                }
                listOf(
                    ReportSpec(
                        title = "পরীক্ষার ফলাফল ($selectedExam)",
                        desc = "মোট ${filteredMarks.size.toBn()}টি বিষয় নম্বর, GPA ও গ্রেড",
                        prefix = "Exam_Results_Report",
                        headers = listOf("StudentID", "Name", "Exam", "Subject", "ObtainedMarks", "Grade", "GPA"),
                        rows = filteredMarks.map { listOf(it.studentId, it.nameBn, it.examName, it.subjectName, it.obtainedMarks.toString(), it.grade, it.gpa) },
                        doc = DocumentPreviewData(
                            title = "পরীক্ষার ফলাফল ও মেধাতালিকা ($selectedExam)",
                            subtitle = "$selectedClass • সময়কাল: $periodLabel",
                            filePrefix = "Exam_Results_Report",
                            badge = "RESULT",
                            lines = filteredMarks.sortedByDescending { it.obtainedMarks }.map { "${it.roll.toBn()}. ${it.nameBn} (${it.subjectName})" to "${it.obtainedMarks.toBn()}/${it.fullMarks.toBn()} • ${it.grade} (GPA ${it.gpa})" }
                        )
                    )
                )
            }
        }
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
            Text("রিপোর্ট ও এক্সপোর্ট কেন্দ্র (৫ ক্যাটাগরি)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        // 5 Category Tabs
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEachIndexed { idx, cat ->
                FilterChip(selected = categoryTab == idx, onClick = { categoryTab = idx }, label = { Text(cat) })
            }
        }

        // Date From-To & Class / Section / Exam Filters
        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateFrom, onValueChange = { dateFrom = it }, label = { Text("তারিখ থেকে") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dateTo, onValueChange = { dateTo = it }, label = { Text("তারিখ পর্যন্ত") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("সকল শ্রেণি") + state.enabledClasses.filterValues { it }.keys).distinct().forEach { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                    }
                    listOf("সকল শাখা", "ক", "খ", "গ").forEach { sec ->
                        FilterChip(selected = selectedSection == sec, onClick = { selectedSection = sec }, label = { Text(if (sec == "সকল শাখা") sec else "$sec শাখা") })
                    }
                }
                if (categoryTab == 4) {
                    if (state.exams.isEmpty()) {
                        Text("কোনো পরীক্ষা তৈরি হয়নি", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.exams.map { it.examName }.distinct().forEach { ex ->
                                FilterChip(selected = selectedExam == ex, onClick = { selectedExam = ex }, label = { Text(ex) })
                            }
                        }
                    }
                }
            }
        }

        specs.forEach { spec ->
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(spec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(spec.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (spec.doc.lines.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("সারণি প্রিভিউ", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                spec.doc.lines.take(5).forEach { (left, right) ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(left, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Text(right, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                                Text(
                                    "মোট সারি: ${spec.doc.lines.size.toBn()}টি",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onExportPdf(spec.doc) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("PDF")
                        }
                        FilledTonalButton(onClick = { onExportCsv(spec.title, spec.prefix, spec.headers, spec.rows) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("CSV")
                        }
                        OutlinedButton(onClick = { onPrintDoc(spec.doc) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                            Text("প্রিন্ট")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
fun SettingsAndSyncScreen(
    state: SchoolUiState,
    isSyncOnly: Boolean,
    onBack: () -> Unit,
    onUpdateSchool: (name: String, eiin: String, phone: String, address: String, principalName: String, institutionType: String, academicYear: String) -> Unit,
    onUpdateSchoolLogo: (Uri) -> Unit,
    onAddAuthorizedStaff: (String, String, String, UserRole) -> Unit,
    onToggleStaffActive: (String, Boolean) -> Unit,
    onTogglePermission: (String) -> Unit,
    onToggleOffline: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit = {},
    onUpdateIntegrations: (smsGatewayUrl: String, publicResultBaseUrl: String) -> Unit = { _, _ -> },
    onExportBackup: (Uri) -> Unit = {},
    onImportBackup: (Uri) -> Unit = {},
    onSyncAll: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var schoolName by remember(state.schoolProfile.nameBn) { mutableStateOf(state.schoolProfile.nameBn) }
    var institutionType by remember(state.schoolProfile.institutionType) { mutableStateOf(state.schoolProfile.institutionType) }
    var academicYear by remember(state.schoolProfile.academicYear) { mutableStateOf(state.schoolProfile.academicYear) }
    var eiin by remember(state.schoolProfile.eiin) { mutableStateOf(state.schoolProfile.eiin) }
    var phone by remember(state.schoolProfile.phone) { mutableStateOf(state.schoolProfile.phone) }
    var address by remember(state.schoolProfile.addressBn) { mutableStateOf(state.schoolProfile.addressBn) }
    var principal by remember(state.schoolProfile.principalName) { mutableStateOf(state.schoolProfile.principalName) }

    var smsGatewayUrl by remember(state.smsGatewayUrl) { mutableStateOf(state.smsGatewayUrl) }
    var publicResultBaseUrl by remember(state.publicResultBaseUrl) { mutableStateOf(state.publicResultBaseUrl) }

    var staffName by remember { mutableStateOf("") }
    var staffEmail by remember { mutableStateOf("") }
    var staffMobile by remember { mutableStateOf("") }
    var staffRole by remember { mutableStateOf(UserRole.TEACHER) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdateSchoolLogo(uri)
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBackup(uri)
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
            Text(
                if (isSyncOnly) "অফলাইন ও সিঙ্ক ব্যবস্থাপনা" else "প্রতিষ্ঠান সেটিংস ও অনুমতি",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("অ্যাপ থিম ও ডায়নামিক কালার (Material 3)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(state.themeMode.labelBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = state.themeMode == AppThemeMode.DARK, onCheckedChange = { onToggleDarkTheme() })
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.labelBn) }
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = if (state.isOffline) StatusLateBg else StatusPresentBg)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (state.isOffline) "বর্তমান অবস্থা: অফলাইন মোড" else "বর্তমান অবস্থা: অনলাইন সিঙ্কযুক্ত", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                    Switch(checked = state.isOffline, onCheckedChange = { onToggleOffline() })
                }
                Text("লোকাল Room ডাটাবেজ কিউতে অপেক্ষমাণ ও সম্পন্ন রেকর্ডসমূহ:", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                Button(onClick = onSyncAll, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("এখনই সকল তথ্য সিঙ্ক করুন")
                }
            }
        }

        if (state.syncQueue.isEmpty()) {
            Text(
                "সিঙ্ক কিউ খালি — সব তথ্য হালনাগাদ রয়েছে",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.syncQueue.forEach { item ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.id} • ${item.typeBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(item.detailBn, style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            color = if (item.statusBn == "সিঙ্ক সম্পন্ন") StatusPresentBg else StatusLateBg,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                item.statusBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.statusBn == "সিঙ্ক সম্পন্ন") StatusPresentGreen else StatusLateAmber,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!isSyncOnly) {
            SectionHeader(title = "বিদ্যালয়ের লোগো ও মূল তথ্য")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AvatarImage(
                            photoPath = state.schoolProfile.logoPath,
                            fallbackResId = R.drawable.img_school_crest,
                            contentDescription = "বিদ্যালয়ের লোগো",
                            size = 56.dp,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("লোগো আপলোড করুন")
                        }
                    }
                    Text("প্রতিষ্ঠানের ধরন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("স্কুল", "মাদ্রাসা", "কলেজ", "কিন্ডারগার্টেন", "কোচিং", "প্রাথমিক বিদ্যালয়", "মাধ্যমিক বিদ্যালয়", "উচ্চ বিদ্যালয়").forEach { type ->
                            FilterChip(selected = institutionType == type, onClick = { institutionType = type }, label = { Text(type) })
                        }
                    }
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("প্রতিষ্ঠানের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = academicYear, onValueChange = { academicYear = it }, label = { Text("শিক্ষাবর্ষ (Academic Year)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("প্রধান শিক্ষক / অধ্যক্ষের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eiin, onValueChange = { eiin = it }, label = { Text("EIIN নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("প্রতিষ্ঠানের ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onUpdateSchool(schoolName, eiin, phone, address, principal, institutionType, academicYear) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("তথ্য সংরক্ষণ করুন")
                    }
                }
            }

            SectionHeader(title = "SMS গেটওয়ে ও পাবলিক ফলাফল পোর্টাল")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "HTTP/HTTPS SMS গেটওয়ে সেট করলে একসাথে সব অভিভাবকের নম্বরে সরাসরি সার্ভার থেকে SMS যাবে; ফাঁকা রাখলে ডিভাইসের SMS অ্যাপ ({number}/{message} ছাড়াই) খুলবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = smsGatewayUrl,
                        onValueChange = { smsGatewayUrl = it },
                        label = { Text("SMS গেটওয়ে URL (ঐচ্ছিক)") },
                        placeholder = { Text("https://api.example.com/sms?to={number}&msg={message}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("sms_gateway_url_input")
                    )
                    OutlinedTextField(
                        value = publicResultBaseUrl,
                        onValueChange = { publicResultBaseUrl = it },
                        label = { Text("ফলাফল পোর্টাল Base URL (ঐচ্ছিক)") },
                        placeholder = { Text("https://school-domain.edu.bd/result") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("result_portal_url_input")
                    )
                    Button(
                        onClick = { onUpdateIntegrations(smsGatewayUrl, publicResultBaseUrl) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("save_integrations_button")
                    ) {
                        Icon(Icons.Rounded.SettingsEthernet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("গেটওয়ে ও পোর্টাল লিংক সংরক্ষণ করুন")
                    }
                }
            }

            SectionHeader(title = "সম্পূর্ণ স্কুল ডাটা ব্যাকআপ ও রিস্টোর (JSON)")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "এক ট্যাপে বিদ্যালয়ের শিক্ষার্থী, শিক্ষক, বেতন রসিদ, হাজিরা, নম্বর, প্রশ্নপত্র ও সেটিংসের পূর্ণ JSON ব্যাকআপ সংরক্ষণ বা রিস্টোর করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val fileName = "school_backup_${System.currentTimeMillis() / 1000}.json"
                                backupExportLauncher.launch(fileName)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("export_json_backup_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ব্যাকআপ সেভ", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { backupImportLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("import_json_backup_button")
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("রিস্টোর করুন", maxLines = 1)
                        }
                    }
                }
            }

            SectionHeader(title = "প্রতিষ্ঠান ব্যবস্থাপনা ও সরাসরি সহায়তা")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldPrimaryContainer),
                border = BorderStroke(0.8.dp, EmeraldPrimary)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${schoolName.ifBlank { state.schoolProfile.nameBn }} — পূর্ণাঙ্গ অফিশিয়াল সংস্করণ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnEmeraldPrimaryContainer
                    )
                    Text(
                        "১) রেজাল্ট ও মার্কশিট প্রকাশ  ২) ডিজিটাল ভর্তি ও শিক্ষার্থী প্রোফাইল\n৩) বেতন আদায় ও রসিদ  ৪) প্রশ্নপত্র ও OMR জেনারেটর  ৫) JSON ব্যাকআপ",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnEmeraldPrimaryContainer
                    )
                    Text(
                        "সাপোর্ট: প্রাইভেট স্কুল • মাদ্রাসা • কিন্ডারগার্টেন • কলেজ • সরাসরি ক্লাউড সিঙ্ক ও অফলাইন ব্যবহারযোগ্য",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = EmeraldPrimary
                    )
                    Button(
                        onClick = {
                            val targetPhone = phone.ifBlank { state.schoolProfile.phone }
                            if (targetPhone.isBlank()) {
                                SchoolIntentActions.sharePlainText(
                                    context = context,
                                    subject = "${schoolName.ifBlank { state.schoolProfile.nameBn }} সহায়তা",
                                    text = "${schoolName.ifBlank { state.schoolProfile.nameBn }} ($institutionType) — প্রতিষ্ঠান সেটআপ ও পরিচালনা সহায়তা।"
                                )
                            } else {
                                SchoolIntentActions.openWhatsApp(
                                    context,
                                    targetPhone,
                                    "আসসালামু আলাইকুম, ${schoolName.ifBlank { state.schoolProfile.nameBn }} ($institutionType)-এর বিদ্যালয় ব্যবস্থাপনা পোর্টাল সম্পর্কে যোগাযোগ করছি।"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("প্রতিষ্ঠান অফিস WhatsApp যোগাযোগ")
                    }
                }
            }

            SectionHeader(title = "অনুমোদিত শিক্ষক ও স্টাফ Gmail যুক্ত করুন")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = staffName, onValueChange = { staffName = it }, label = { Text("কর্মকর্তা / শিক্ষকের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = staffEmail, onValueChange = { staffEmail = it }, label = { Text("Gmail ঠিকানা (যেমন: teacher@gmail.com)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = staffMobile, onValueChange = { staffMobile = it }, label = { Text("মোবাইল নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(UserRole.SUPER_ADMIN, UserRole.PRINCIPAL, UserRole.OFFICE, UserRole.ACCOUNTANT, UserRole.TEACHER, UserRole.STUDENT, UserRole.CUSTOM_STAFF).forEach { r ->
                            FilterChip(selected = staffRole == r, onClick = { staffRole = r }, label = { Text(r.titleBn) })
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            onAddAuthorizedStaff(staffName, staffEmail, staffMobile, staffRole)
                            if (staffEmail.contains("@")) {
                                staffName = ""
                                staffEmail = ""
                                staffMobile = ""
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Gmail অনুমোদন তালিকাভুক্ত করুন") }
                }
            }

            SectionHeader(title = "অনুমোদিত ব্যবহারকারী (${state.cachedUsers.size.toBn()} জন)")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.cachedUsers.forEach { u ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullNameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${u.email.ifBlank { u.mobile }} • ${u.designationBn} (${u.roleCode})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = u.isActive,
                                onCheckedChange = { checked -> onToggleStaffActive(u.email, checked) }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }

            SectionHeader(title = "কাস্টম স্টাফ ও রোল অনুমতি ম্যাট্রিক্স")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    state.customPermissions.forEach { (perm, granted) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(perm, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(checked = granted, onCheckedChange = { onTogglePermission(perm) })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(48.dp))
    }
}
