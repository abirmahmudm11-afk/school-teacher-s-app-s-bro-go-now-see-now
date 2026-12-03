package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ALL_SUBJECTS = listOf("বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান", "ধর্ম", "সমাজ", "ইসলাম", "ICT")

@Composable
fun MarksEntryScreen(
    state: SchoolUiState,
    onBack: (() -> Unit)?,
    onUpdateMark: (String, Int, String, String) -> Unit,
    onSaveDraft: () -> Unit,
    onSubmitMarks: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val examNames = remember(state.exams) { state.exams.map { it.examName } }
    var selectedExam by remember(examNames) { mutableStateOf(examNames.firstOrNull() ?: "") }
    var selectedSubject by remember { mutableStateOf("গণিত") }
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var searchQuery by remember { mutableStateOf("") }
    val classFilterOptions = remember(state.enabledClasses, state.students) {
        (listOf("সকল শ্রেণি") + state.enabledClasses.filterValues { it }.keys + state.students.map { it.className }).distinct()
    }

    val classStudents = remember(state.students, selectedClass, searchQuery) {
        val q = searchQuery.trim()
        state.students
            .filter { it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত" }
            .filter { selectedClass == "সকল শ্রেণি" || it.className == selectedClass }
            .filter { s ->
                q.isEmpty() ||
                    s.nameBn.contains(q, ignoreCase = true) ||
                    s.id.contains(q, ignoreCase = true) ||
                    s.roll.toString() == q ||
                    s.roll.toBn() == q
            }
    }

    val displayRows = remember(classStudents, state.marksRows, selectedExam, selectedSubject) {
        classStudents.map { student ->
            state.marksRows.find {
                it.studentId == student.id && it.examName == selectedExam && it.subjectName == selectedSubject
            } ?: MarkEntryRow(
                studentId = student.id,
                nameBn = student.nameBn,
                roll = student.roll,
                examName = selectedExam,
                subjectName = selectedSubject,
                fullMarks = 100,
                obtainedMarks = 0,
                isDraft = true
            )
        }
    }

    val enteredMarks = displayRows.filter { it.obtainedMarks > 0 }
    val passCount = enteredMarks.count { it.obtainedMarks >= 33 }
    val avgObtained = if (enteredMarks.isEmpty()) 0 else enteredMarks.map { it.obtainedMarks }.average().toInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
            Column {
                Text(stringResource(R.string.marks_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("৮ বিষয় • স্বয়ংক্রিয় মোট, GPA, গ্রেড (A+–F) ও পাস/ফেল হিসাব", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("রোল, নাম বা আইডি দিয়ে খুঁজুন...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, contentDescription = null) }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("marks_search_input")
        )

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            classFilterOptions.forEach { cls ->
                FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
            }
        }
        if (examNames.isEmpty()) {
            Text(
                "ফলাফল প্রকাশ স্ক্রিন থেকে প্রথমে পরীক্ষা তৈরি করুন",
                style = MaterialTheme.typography.bodySmall,
                color = StatusLateAmber
            )
        } else {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                examNames.forEach { ex ->
                    FilterChip(selected = selectedExam == ex, onClick = { selectedExam = ex }, label = { Text(ex) })
                }
            }
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ALL_SUBJECTS.forEach { sub ->
                FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
            }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = EmeraldPrimaryContainer) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("এন্ট্রি: ${enteredMarks.size.toBn()}/${displayRows.size.toBn()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OnEmeraldPrimaryContainer)
                Text("গড় নম্বর: ${avgObtained.toBn()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = OnEmeraldPrimaryContainer)
                Text("উত্তীর্ণ: ${passCount.toBn()} জন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = StatusPresentGreen)
            }
        }

        if (displayRows.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.EditNote,
                title = "কোনো শিক্ষার্থী পাওয়া যায়নি",
                subtitle = "শিক্ষার্থী ভর্তি করলে এখানে বিষয়ভিত্তিক নম্বর এন্ট্রি করা যাবে।"
            )
        } else {
            val meritMap = remember(state.marksRows, selectedExam) {
                state.marksRows
                    .filter { it.examName == selectedExam }
                    .groupBy { it.studentId }
                    .mapValues { (_, list) -> list.sumOf { it.obtainedMarks } }
                    .entries
                    .sortedByDescending { it.value }
                    .mapIndexed { idx, entry -> entry.key to (idx + 1) }
                    .toMap()
            }
            displayRows.forEach { row ->
                var textVal by remember(row.studentId, selectedExam, selectedSubject) {
                    mutableStateOf(if (row.obtainedMarks == 0) "" else row.obtainedMarks.toString())
                }
                val studentExamMarks = state.marksRows.filter { it.studentId == row.studentId && it.examName == selectedExam }
                val studentTotal = studentExamMarks.sumOf { it.obtainedMarks }
                val rank = meritMap[row.studentId]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${row.roll.toBn()}. ${row.nameBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${row.subjectName}: গ্রেড ${row.grade} (GPA ${row.gpa}) • ${if (row.obtainedMarks >= 33) "পাস" else if (row.obtainedMarks == 0) "অপেক্ষমাণ" else "ফেল"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (row.obtainedMarks in 1..32) StatusAbsentRed else EmeraldPrimary
                            )
                            Text(
                                "আইডি: ${row.studentId} • মোট: ${studentTotal.toBn()}${if (rank != null) " • মেধাক্রম: ${rank.toBn()}" else ""} • ${if (row.isDraft) "ড্রাফট" else "জমাকৃত"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = textVal,
                            onValueChange = { input ->
                                val clean = input.filter(Char::isDigit).take(3)
                                textVal = clean
                                onUpdateMark(row.studentId, (clean.toIntOrNull() ?: 0).coerceAtMost(row.fullMarks), selectedExam, selectedSubject)
                            },
                            placeholder = { Text("০") },
                            label = { Text("নম্বর") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(96.dp)
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onSaveDraft, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("ড্রাফট সংরক্ষণ")
                }
                Button(onClick = onSubmitMarks, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp).testTag("submit_marks_button")) {
                    Text("চূড়ান্ত জমা দিন")
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultPublicationScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onCreateExam: (name: String, type: String, year: String, className: String, dateBn: String) -> Unit,
    onTogglePublish: (examId: String?) -> Unit,
    onToggleLinkActive: (examId: String) -> Unit,
    onEditAfterPublish: () -> Unit,
    onSendResultSms: (String, String, Int, String, List<String>) -> Unit,
    onDownloadQrPng: (String, String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedPortalTab by remember { mutableIntStateOf(0) }
    var selectedExamId by remember(state.exams) { mutableStateOf(state.exams.firstOrNull()?.id ?: "") }
    var selectedClass by remember { mutableStateOf("সকল শ্রেণি") }
    var selectedStudentForMarksheet by remember { mutableStateOf<Pair<StudentRecord, Int>?>(null) }
    var showCreateExamDialog by remember { mutableStateOf(false) }
    var generatedLinkOverride by remember { mutableStateOf<String?>(null) }
    var showLinkPreviewDialog by remember { mutableStateOf(false) }

    val canManageResults = !state.currentRole.isStudentOnly
    val activeExam = state.exams.find { it.id == selectedExamId } ?: state.exams.firstOrNull()
    val selectedExamName = activeExam?.examName ?: "কোনো পরীক্ষা তৈরি হয়নি"
    val isExamPublished = activeExam?.isPublished ?: state.isResultPublished
    val isLinkActive = activeExam?.linkActive ?: true
    val basePortalUrl = state.publicResultBaseUrl.trim().trimEnd('/')
    val defaultPortalLink = if (basePortalUrl.startsWith("http://") || basePortalUrl.startsWith("https://")) {
        "$basePortalUrl?eiin=${state.schoolProfile.eiin}&year=${state.schoolProfile.academicYear}&exam=${activeExam?.id ?: "EXAM"}"
    } else {
        "schoolmanage://result?eiin=${state.schoolProfile.eiin}&year=${state.schoolProfile.academicYear}&exam=${activeExam?.id ?: "EXAM"}"
    }
    val resultShareUrl = generatedLinkOverride
        ?: activeExam?.resultLink?.ifBlank { null }
        ?: defaultPortalLink

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                Text(
                    if (canManageResults) stringResource(R.string.results_title) else "প্রকাশিত ফলাফল ও মার্কশিট",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            if (canManageResults) {
                FilledTonalButton(
                    onClick = { showCreateExamDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("create_exam_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("নতুন পরীক্ষা")
                }
            }
        }

        if (canManageResults) {
            SegmentedPillBar(
                options = listOf("অ্যাডমিন প্রকাশনা", "পাবলিক রেজাল্ট ওয়েবসাইট"),
                selectedIndex = selectedPortalTab,
                onSelect = { selectedPortalTab = it }
            )
        }

        if (!canManageResults) {
            PublicResultPortalContent(
                state = state,
                allowUnpublishedPreview = false,
                onPreviewDoc = onPreviewDoc,
                onExportPdf = onExportPdf,
                onPrintDoc = onPrintDoc
            )
        } else if (selectedPortalTab == 0) {
            // Exam Selector
            if (state.exams.isEmpty()) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                    Text(
                        "কোনো পরীক্ষা এখনো তৈরি করা হয়নি — উপরে \"নতুন পরীক্ষা\" বাটনে ট্যাপ করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    )
                }
            } else {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.exams.forEach { ex ->
                        FilterChip(
                            selected = activeExam?.id == ex.id,
                            onClick = { selectedExamId = ex.id; generatedLinkOverride = null },
                            label = { Text("${ex.examName} (${if (ex.isPublished) "প্রকাশিত" else "খসড়া"})") }
                        )
                    }
                }
            }
            val resultClasses = remember(state.enabledClasses, state.students) {
                (listOf("সকল শ্রেণি") + state.enabledClasses.filterValues { it }.keys + state.students.map { it.className }).distinct()
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                resultClasses.forEach { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                }
            }

            // 1-Click Publish + Link + QR + WhatsApp/SMS Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = if (isExamPublished) StatusPresentBg else AcademicAmberContainer,
                border = BorderStroke(1.dp, if (isExamPublished) StatusPresentGreen else AcademicAmber)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isExamPublished) "ফলাফল প্রকাশিত — পাবলিক পোর্টালে লাইভ" else "ফলাফল যাচাই সম্পন্ন • প্রকাশের জন্য প্রস্তুত",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                "শিক্ষাবর্ষ ${activeExam?.academicYear ?: state.schoolProfile.academicYear} • $selectedClass • $selectedExamName (${activeExam?.examDateBn ?: ""})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF374151)
                            )
                        }
                        if (activeExam != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("লিংক", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                                Switch(
                                    checked = isLinkActive,
                                    onCheckedChange = { onToggleLinkActive(activeExam.id) }
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onTogglePublish(activeExam?.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp).testTag("publish_result_button")
                        ) {
                            Icon(if (isExamPublished) Icons.Rounded.Unpublished else Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isExamPublished) "আনপাবলিশ" else stringResource(R.string.results_publish_cta), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onEditAfterPublish,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("নম্বর সম্পাদনা", maxLines = 1)
                        }
                    }

                    // Link Generate / Copy / Preview + QR Code Box
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QrCodeCanvas(seed = resultShareUrl, modifier = Modifier.size(72.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("পাবলিক রেজাল্ট লিংক ও QR", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                                Text(resultShareUrl, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, maxLines = 2)
                                Text(
                                    if (isLinkActive) "অবস্থা: লিংক সক্রিয় (Active)" else "অবস্থা: লিংক নিষ্ক্রিয় (Inactive)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLinkActive) StatusPresentGreen else StatusAbsentRed
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = {
                                val versionToken = System.currentTimeMillis() % 999
                                generatedLinkOverride = if (basePortalUrl.startsWith("http://") || basePortalUrl.startsWith("https://")) {
                                    "$basePortalUrl?eiin=${state.schoolProfile.eiin}&year=${state.schoolProfile.academicYear}&exam=${activeExam?.id ?: "EXAM"}&v=$versionToken"
                                } else {
                                    "schoolmanage://result?eiin=${state.schoolProfile.eiin}&year=${state.schoolProfile.academicYear}&exam=${activeExam?.id ?: "EXAM"}&v=$versionToken"
                                }
                                onShowMessage("নতুন রেজাল্ট লিংক তৈরি হয়েছে")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("তৈরি", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(resultShareUrl))
                                onShowMessage("রেজাল্ট লিংক কপি হয়েছে: $resultShareUrl")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("কপি", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showLinkPreviewDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("প্রিভিউ", maxLines = 1)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                SchoolIntentActions.openWhatsApp(
                                    context,
                                    null,
                                    "${state.schoolProfile.nameBn}: $selectedExamName-এর ফলাফল প্রকাশিত হয়েছে। রেজাল্ট দেখুন: $resultShareUrl"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                val targetStudents = state.students.filter { selectedClass == "সকল শ্রেণি" || it.className == selectedClass }
                                val msg = "${state.schoolProfile.nameBn}: $selectedExamName-এর ফলাফল প্রকাশিত হয়েছে। আপনার সন্তানের ফলাফল দেখুন: $resultShareUrl"
                                val phones = targetStudents.map { it.guardianMobile }.filter { it.isNotBlank() }
                                onSendResultSms("ফলাফল প্রকাশ ও লিংক", "$selectedClass অভিভাবক", targetStudents.size, msg, phones)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("সবার SMS", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onDownloadQrPng(selectedExamName, resultShareUrl) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("QR ডাউনলোড / শেয়ার", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val topMeritLines = state.students
                                .filter { selectedClass == "সকল শ্রেণি" || it.className == selectedClass }
                                .mapNotNull { st ->
                                    val rows = state.marksRows.filter { it.studentId == st.id && it.examName == selectedExamName }
                                    if (rows.isEmpty()) null else Triple(st, rows, rows.sumOf { it.obtainedMarks })
                                }
                                .sortedByDescending { it.third }
                                .take(3)
                                .mapIndexed { i, (st, rows, total) ->
                                    val sum = buildOverallSummary(st, selectedExamName, rows)
                                    "${(i + 1).toBn()}. ${st.nameBn} (${st.className}) — মোট ${total.toBn()}, GPA ${sum.gpa}"
                                }
                            val meritSnippet = if (topMeritLines.isNotEmpty()) {
                                "\n\nসেরা মেধাতালিকা:\n${topMeritLines.joinToString("\n")}"
                            } else ""
                            SchoolIntentActions.sharePlainText(
                                context = context,
                                subject = "${state.schoolProfile.nameBn} - $selectedExamName ফলাফল",
                                text = "${state.schoolProfile.nameBn}\n$selectedExamName ($selectedClass)-এর ফলাফল প্রকাশিত হয়েছে।\nফলাফল লিংক: $resultShareUrl$meritSnippet",
                                chooserTitle = "রেজাল্ট লিংক ও সারসংক্ষেপ শেয়ার করুন"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লিংক ও QR কোড সবার সাথে শেয়ার করুন")
                    }
                }
            }

            // Merit List by Student (aggregated across all 8 subjects)
            SectionHeader(title = "মেধাতালিকা ও মার্কশিট ($selectedExamName)")
            val rankedStudents = remember(state.students, state.marksRows, selectedExamName, selectedClass) {
                state.students
                    .filter { selectedClass == "সকল শ্রেণি" || it.className == selectedClass }
                    .mapNotNull { st ->
                        val rows = state.marksRows.filter { it.studentId == st.id && it.examName == selectedExamName }
                        if (rows.isEmpty()) null else Triple(st, rows, rows.sumOf { it.obtainedMarks })
                    }
                    .sortedByDescending { it.third }
            }

            if (rankedStudents.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "কোনো ফলাফল পাওয়া যায়নি",
                    subtitle = "নম্বর এন্ট্রি করলে মেধাতালিকা ও মার্কশিট এখানে দেখা যাবে।"
                )
            } else {
                rankedStudents.forEachIndexed { idx, (st, rows, totalObt) ->
                    val full = rows.sumOf { it.fullMarks }.coerceAtLeast(100)
                    val summary = buildOverallSummary(st, selectedExamName, rows)
                    val passed = rows.all { it.obtainedMarks >= 33 }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                AvatarImage(photoPath = st.photoPath, fallbackResId = R.drawable.img_student_avatar, contentDescription = st.nameBn, size = 42.dp, shape = RoundedCornerShape(12.dp))
                                Column {
                                    Text("মেধাক্রম ${(idx + 1).toBn()} • ${st.nameBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        "রোল ${st.roll.toBn()} • মোট: ${totalObt.toBn()}/${full.toBn()} • GPA ${summary.gpa} (${summary.grade}) • ${if (passed) "পাস" else "ফেল"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (passed) EmeraldPrimary else StatusAbsentRed
                                    )
                                }
                            }
                            FilledTonalButton(onClick = { selectedStudentForMarksheet = st to (idx + 1) }, shape = RoundedCornerShape(12.dp)) {
                                Text("মার্কশিট")
                            }
                        }
                    }
                }
            }
        } else {
            PublicResultPortalContent(
                state = state,
                allowUnpublishedPreview = true,
                onPreviewDoc = onPreviewDoc,
                onExportPdf = onExportPdf,
                onPrintDoc = onPrintDoc
            )
        }
        Spacer(Modifier.height(48.dp))
    }

    if (selectedStudentForMarksheet != null) {
        val (student, meritRank) = selectedStudentForMarksheet!!
        val subjectRows = state.marksRows.filter { it.studentId == student.id && it.examName == selectedExamName }
        val marksheetDoc = buildMarksheetDoc(student, selectedExamName, subjectRows, meritRank)
        ModalBottomSheet(onDismissRequest = { selectedStudentForMarksheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("একাডেমিক মার্কশিট প্রিভিউ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                MarksheetCardView(school = state.schoolProfile, student = student, examName = selectedExamName, subjectRows = subjectRows, meritRank = meritRank)
                DocumentActionButtons(
                    onPreview = { selectedStudentForMarksheet = null; onPreviewDoc(marksheetDoc) },
                    onPdfDownload = { onExportPdf(marksheetDoc) },
                    onPrint = { onPrintDoc(marksheetDoc) }
                )
            }
        }
    }

    if (showLinkPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showLinkPreviewDialog = false },
            title = { Text("পাবলিক রেজাল্ট লিংক প্রিভিউ") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QrCodeCanvas(seed = resultShareUrl, modifier = Modifier.size(140.dp))
                    Text(selectedExamName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(resultShareUrl, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                    Text("অভিভাবক ও শিক্ষার্থী লগইন ছাড়াই শুধুমাত্র আইডি বা রেজিস্ট্রেশন নম্বর দিয়ে ফলাফল ও মার্কশিট ডাউনলোড করতে পারবেন।", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showLinkPreviewDialog = false; selectedPortalTab = 1 }) { Text("পোর্টাল দেখুন") }
            },
            dismissButton = {
                TextButton(onClick = { showLinkPreviewDialog = false }) { Text("বন্ধ করুন") }
            }
        )
    }

    if (showCreateExamDialog) {
        var examName by remember { mutableStateOf("") }
        var examType by remember { mutableStateOf("মাসিক") }
        var examYear by remember { mutableStateOf(state.schoolProfile.academicYear) }
        var examClass by remember { mutableStateOf("পঞ্চম শ্রেণি") }
        var examDate by remember { mutableStateOf(SchoolDateUtil.todayBnSlash()) }
        var showDatePicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateExamDialog = false },
            title = { Text("নতুন পরীক্ষা তৈরি করুন") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("পরীক্ষার নাম") }, placeholder = { Text("যেমন: প্রথম সাময়িক ২০২৬") }, singleLine = true)
                    Text("পরীক্ষার ধরন:", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("মাসিক", "অর্ধবার্ষিক", "বার্ষিক", "বোর্ড", "SSC", "HSC").forEach { t ->
                            FilterChip(selected = examType == t, onClick = { examType = t }, label = { Text(t) })
                        }
                    }
                    Text("শিক্ষাবর্ষ:", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("২০২৫", "২০২৬", "২০২৭").forEach { yr ->
                            FilterChip(selected = examYear == yr, onClick = { examYear = yr }, label = { Text(yr) })
                        }
                    }
                    OutlinedTextField(value = examYear, onValueChange = { examYear = it }, label = { Text("শিক্ষাবর্ষ") }, singleLine = true)
                    Text("শ্রেণি:", style = MaterialTheme.typography.labelMedium)
                    val allExamClasses = remember(state.enabledClasses) {
                        (listOf("সকল শ্রেণি") + state.enabledClasses.keys).distinct()
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        allExamClasses.forEach { c ->
                            FilterChip(selected = examClass == c, onClick = { examClass = c }, label = { Text(c) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("তারিখ") }, singleLine = true, modifier = Modifier.weight(1f))
                        FilledTonalButton(onClick = { showDatePicker = true }) { Text("তারিখ বাছুন") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val finalName = examName.ifBlank { "$examType পরীক্ষা $examYear" }
                    onCreateExam(finalName, examType, examYear, examClass, examDate)
                    showCreateExamDialog = false
                }) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showCreateExamDialog = false }) { Text("বাতিল") } }
        )

        if (showDatePicker) {
            val dpState = rememberDatePickerState()
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(onClick = {
                        dpState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                            examDate = SchoolDateUtil.toBnDigits(sdf.format(Date(millis)))
                        }
                        showDatePicker = false
                    }) { Text("নির্বাচন") }
                },
                dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") } }
            ) { DatePicker(state = dpState) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicResultPortalContent(
    state: SchoolUiState,
    allowUnpublishedPreview: Boolean,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    val examList = remember(state.exams) { state.exams }
    var selectedExam by remember(examList) {
        mutableStateOf(examList.firstOrNull { it.isPublished } ?: examList.firstOrNull())
    }
    var examDropdownExpanded by remember { mutableStateOf(false) }
    var regOrIdInput by remember { mutableStateOf("") }
    var searchError by remember { mutableStateOf<String?>(null) }
    var matchedResult by remember { mutableStateOf<Triple<StudentRecord, List<MarkEntryRow>, Int>?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarImage(
                        photoPath = state.schoolProfile.logoPath,
                        fallbackResId = R.drawable.img_school_crest,
                        contentDescription = state.schoolProfile.nameBn,
                        size = 44.dp,
                        shape = CircleShape
                    )
                    Column {
                        Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("ফলাফল দেখুন • লগইন ছাড়াই অনলাইন মার্কশিট", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                HorizontalDivider()

                // 1) Exam Dropdown
                ExposedDropdownMenuBox(
                    expanded = examDropdownExpanded,
                    onExpandedChange = { if (examList.isNotEmpty()) examDropdownExpanded = !examDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedExam?.examName ?: "কোনো পরীক্ষা তৈরি হয়নি",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("১) পরীক্ষা বাছুন") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = examDropdownExpanded) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = examDropdownExpanded,
                        onDismissRequest = { examDropdownExpanded = false }
                    ) {
                        examList.forEach { ex ->
                            DropdownMenuItem(
                                text = { Text("${ex.examName} (${if (ex.isPublished) "প্রকাশিত" else "খসড়া"})") },
                                onClick = { selectedExam = ex; examDropdownExpanded = false }
                            )
                        }
                    }
                }

                // 2) Registration Number OR Student ID input
                OutlinedTextField(
                    value = regOrIdInput,
                    onValueChange = { regOrIdInput = it; searchError = null },
                    label = { Text("২) রেজিস্ট্রেশন নম্বর বা শিক্ষার্থীর আইডি") },
                    placeholder = { Text("শিক্ষার্থী আইডি বা রেজিস্ট্রেশন নম্বর লিখুন") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("public_result_id_input")
                )

                if (searchError != null) {
                    Surface(color = StatusAbsentBg, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            searchError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusAbsentRed,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                // 3) Folafol Dekhun Button
                Button(
                    onClick = {
                        val currentExam = selectedExam
                        if (currentExam == null) {
                            searchError = "কোনো পরীক্ষা এখনো তৈরি করা হয়নি।"
                            matchedResult = null
                            return@Button
                        }
                        if (!currentExam.linkActive) {
                            searchError = "এই ফলাফল লিংকটি সাময়িকভাবে বন্ধ রাখা হয়েছে।"
                            matchedResult = null
                            return@Button
                        }
                        if (!currentExam.isPublished && !state.isResultPublished && !allowUnpublishedPreview) {
                            searchError = "এই পরীক্ষার ফলাফল এখনো আনুষ্ঠানিকভাবে প্রকাশিত হয়নি।"
                            matchedResult = null
                            return@Button
                        }
                        val query = regOrIdInput.trim()
                        val student = if (query.isBlank()) null else state.students.find {
                            it.id.equals(query, ignoreCase = true) || it.registrationNo.equals(query, ignoreCase = true)
                        }
                        if (student == null) {
                            searchError = "সঠিক রেজিস্ট্রেশন নম্বর ও আইডি দিন"
                            matchedResult = null
                        } else {
                            val studentExamRows = state.marksRows.filter {
                                it.studentId == student.id && it.examName == currentExam.examName
                            }.ifEmpty {
                                state.marksRows.filter { it.studentId == student.id }
                            }
                            if (studentExamRows.isEmpty()) {
                                searchError = "সঠিক রেজিস্ট্রেশন নম্বর ও আইডি দিন"
                                matchedResult = null
                            } else {
                                val totalsByStudent = state.marksRows
                                    .filter { it.examName == studentExamRows.first().examName }
                                    .groupBy { it.studentId }
                                    .mapValues { (_, list) -> list.sumOf { it.obtainedMarks } }
                                    .entries
                                    .sortedByDescending { it.value }
                                val rankIdx = totalsByStudent.indexOfFirst { it.key == student.id }
                                matchedResult = Triple(student, studentExamRows, if (rankIdx >= 0) rankIdx + 1 else 1)
                                searchError = null
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("public_result_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("ফলাফল দেখুন")
                }

                Text(
                    "ঠিকানা: ${state.schoolProfile.addressBn} • ফোন: ${state.schoolProfile.phone}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (matchedResult != null && selectedExam != null) {
            val (student, rows, merit) = matchedResult!!
            val examTitle = selectedExam!!.examName
            val doc = buildMarksheetDoc(student, examTitle, rows, merit)
            MarksheetCardView(
                school = state.schoolProfile,
                student = student,
                examName = examTitle,
                subjectRows = rows,
                meritRank = merit
            )
            DocumentActionButtons(
                onPreview = { onPreviewDoc(doc) },
                onPdfDownload = { onExportPdf(doc) },
                onPrint = { onPrintDoc(doc) }
            )
        }
    }
}

private fun buildOverallSummary(student: StudentRecord, examName: String, subjectRows: List<MarkEntryRow>): MarkEntryRow {
    val totalObtained = subjectRows.sumOf { it.obtainedMarks }
    val totalFull = subjectRows.sumOf { it.fullMarks }.coerceAtLeast(100)
    val avgPercent = (totalObtained * 100) / totalFull
    return MarkEntryRow(student.id, student.nameBn, student.roll, examName, "সামগ্রিক", 100, avgPercent)
}

private fun remarkForSummary(passed: Boolean, gpaVal: Double): String = when {
    !passed -> "আরও মনোযোগ দিয়ে পড়াশোনা করা প্রয়োজন।"
    gpaVal >= 5.0 -> "অসাধারণ সাফল্য! অভিনন্দন।"
    gpaVal >= 4.0 -> "চমৎকার ফলাফল, উন্নতির ধারা অব্যাহত রাখো।"
    else -> "ভালো ফলাফল, আগামীতে আরও ভালো করার চেষ্টা করো।"
}

@Composable
fun MarksheetCardView(
    school: SchoolProfile,
    student: StudentRecord,
    examName: String,
    subjectRows: List<MarkEntryRow>,
    meritRank: Int
) {
    val passed = subjectRows.all { it.obtainedMarks >= 33 }
    val totalObtained = subjectRows.sumOf { it.obtainedMarks }
    val totalFull = subjectRows.sumOf { it.fullMarks }.coerceAtLeast(100)
    val overallSummaryRow = buildOverallSummary(student, examName, subjectRows)
    val remark = remarkForSummary(passed, overallSummaryRow.gpaValue)

    Card(shape = RoundedCornerShape(18.dp), border = BorderStroke(1.5.dp, EmeraldPrimary), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarImage(photoPath = student.photoPath, fallbackResId = R.drawable.img_student_avatar, contentDescription = student.nameBn, size = 48.dp, shape = RoundedCornerShape(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(school.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                    Text("অফিশিয়াল নম্বরপত্র • $examName (${student.academicYear})", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
                Surface(color = if (passed) StatusPresentBg else StatusAbsentBg, shape = RoundedCornerShape(50)) {
                    Text(
                        if (passed) "উত্তীর্ণ" else "অকৃতকার্য",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (passed) StatusPresentGreen else StatusAbsentRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            HorizontalDivider()
            Text("নাম: ${student.nameBn} • আইডি: ${student.id}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF111827), fontWeight = FontWeight.SemiBold)
            Text("রেজিঃ ${student.registrationNo} • শ্রেণি: ${student.className} (${student.section}) • রোল: ${student.roll.toBn()} • মেধাক্রম: ${meritRank.toBn()}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
            HorizontalDivider()
            subjectRows.forEach { subRow ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(subRow.subjectName, style = MaterialTheme.typography.bodySmall, color = Color(0xFF374151))
                    Text("${subRow.obtainedMarks.toBn()}/${subRow.fullMarks.toBn()} (${subRow.grade} • GPA ${subRow.gpa})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                }
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("মোট নম্বর: ${totalObtained.toBn()} / ${totalFull.toBn()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                Text("GPA: ${overallSummaryRow.gpa} (${overallSummaryRow.grade})", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
            Surface(color = Color(0xFFF3F4F6), shape = RoundedCornerShape(8.dp)) {
                Text("মন্তব্য: $remark", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1F2937), modifier = Modifier.fillMaxWidth().padding(8.dp))
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("বিদ্যালয়ের সিল", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6B7280))
                Text("${school.principalName} (প্রধান শিক্ষক)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF111827), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun buildMarksheetDoc(
    student: StudentRecord,
    examName: String,
    subjectRows: List<MarkEntryRow>,
    meritRank: Int = 1
): DocumentPreviewData {
    val totalObtained = subjectRows.sumOf { it.obtainedMarks }
    val totalFull = subjectRows.sumOf { it.fullMarks }.coerceAtLeast(100)
    val summary = buildOverallSummary(student, examName, subjectRows)
    val passed = subjectRows.all { it.obtainedMarks >= 33 }
    return DocumentPreviewData(
        title = "একাডেমিক মার্কশিট ($examName)",
        subtitle = "শিক্ষার্থী: ${student.nameBn} • আইডি: ${student.id} • মেধাক্রম: ${meritRank.toBn()}",
        filePrefix = "Marksheet_${student.id}",
        badge = if (passed) "${summary.grade} (PASS)" else "FAIL",
        lines = listOf(
            "শিক্ষার্থীর নাম" to student.nameBn,
            "আইডি ও রেজিঃ" to "${student.id} • ${student.registrationNo}",
            "শ্রেণি ও রোল" to "${student.className} (${student.section}) • রোল ${student.roll.toBn()}"
        ) + subjectRows.map {
            it.subjectName to "${it.obtainedMarks.toBn()}/${it.fullMarks.toBn()} (${it.grade} • GPA ${it.gpa})"
        } + listOf(
            "মোট নম্বর" to "${totalObtained.toBn()} / ${totalFull.toBn()}",
            "গ্রেড পয়েন্ট (GPA)" to "${summary.gpa} (${summary.grade})"
        ),
        bodyParagraph = "মন্তব্য: ${remarkForSummary(passed, summary.gpaValue)}"
    )
}
