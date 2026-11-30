package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
fun QuestionPaperScreen(
    state: SchoolUiState,
    onBack: (() -> Unit)?,
    onAddQuestion: (QuestionType, String, String, Int, String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onMoveUp: (Int) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)
    var isTeacherCopy by remember { mutableStateOf(true) }
    var selectedSubject by remember { mutableStateOf("গণিত") }
    var selectedClass by remember { mutableStateOf("পঞ্চম শ্রেণি") }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalMarks = state.questions.sumOf { it.marks }

    val questionDoc = remember(state.questions, isTeacherCopy, selectedClass, selectedSubject, totalMarks) {
        DocumentPreviewData(
            title = "বার্ষিক পরীক্ষা ${state.schoolProfile.academicYear} — $selectedSubject",
            subtitle = "$selectedClass • পূর্ণমান: ${totalMarks.toBn()} • সময়: ২ ঘণ্টা ৩০ মিনিট",
            filePrefix = "QuestionPaper_${if (isTeacherCopy) "Teacher" else "Student"}",
            badge = if (isTeacherCopy) "শিক্ষক কপি" else "শিক্ষার্থী কপি",
            lines = state.questions.mapIndexed { idx, q ->
                "প্রশ্ন ${(idx + 1).toBn()} (${q.marks.toBn()} নম্বর)" to if (isTeacherCopy) "${q.promptBn}\n[${q.answerBn}]" else q.promptBn
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "পেছনে") }
                }
                Text("প্রশ্নপত্র জেনারেটর", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(onClick = { showAddDialog = true }, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("প্রশ্ন যোগ")
            }
        }

        // Toggle Teacher Copy vs Student Copy
        SegmentedPillBar(
            options = listOf("শিক্ষক কপি (উত্তরসহ)", "শিক্ষার্থী কপি (শুধু প্রশ্ন)"),
            selectedIndex = if (isTeacherCopy) 0 else 1,
            onSelect = { isTeacherCopy = it == 0 }
        )

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান").forEach { sub ->
                FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
            }
        }

        // Question Paper Header Preview
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, EmeraldPrimary),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(painter = painterResource(id = R.drawable.img_school_crest), contentDescription = null, modifier = Modifier.size(38.dp).clip(CircleShape))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                        Text("বার্ষিক পরীক্ষা ${state.schoolProfile.academicYear} • $selectedClass • বিষয়: $selectedSubject", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                    }
                    Surface(color = if (isTeacherCopy) SlateIndigoContainer else EmeraldPrimaryContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            if (isTeacherCopy) "শিক্ষক কপি" else "শিক্ষার্থী কপি",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("সময়: ২ ঘণ্টা ৩০ মিনিট", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                    Text("মোট প্রশ্ন: ${state.questions.size.toBn()}টি • পূর্ণমান: ${totalMarks.toBn()}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                }
                HorizontalDivider()

                state.questions.forEachIndexed { idx, q ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${q.type.labelBn} ${if (q.boardRef.isNotBlank()) "• ${q.boardRef}" else ""}", style = MaterialTheme.typography.labelSmall, color = SlateIndigo)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("নম্বর: ${q.marks.toBn()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                                IconButton(onClick = { onMoveUp(idx) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteQuestion(q.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", modifier = Modifier.size(16.dp), tint = StatusAbsentRed)
                                }
                            }
                        }
                        Text(q.promptBn, style = MaterialTheme.typography.bodySmall, color = Color(0xFF111827))
                        if (isTeacherCopy) {
                            Surface(color = StatusPresentBg, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = q.answerBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusPresentGreen,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE5E7EB))
                }
            }
        }

        DocumentActionButtons(
            onPreview = { onPreviewDoc(questionDoc) },
            onPdfDownload = { onExportPdf(questionDoc) },
            onPrint = { onPrintDoc(questionDoc) }
        )
        Spacer(Modifier.height(92.dp))
    }

    if (showAddDialog) {
        var type by remember { mutableStateOf(QuestionType.MCQ) }
        var prompt by remember { mutableStateOf("") }
        var answer by remember { mutableStateOf("") }
        var marks by remember { mutableStateOf("5") }
        var boardRef by remember { mutableStateOf("বোর্ড ২০২৬") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("নতুন প্রশ্ন যোগ করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuestionType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelBn) })
                        }
                    }
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("প্রশ্ন লিখুন") })
                    OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("সঠিক উত্তর (শিক্ষক কপির জন্য)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = marks, onValueChange = { marks = it.filter(Char::isDigit) }, label = { Text("নম্বর") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = boardRef, onValueChange = { boardRef = it }, label = { Text("বোর্ড সূত্র") }, modifier = Modifier.weight(1.4f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddQuestion(type, prompt, answer, marks.toIntOrNull() ?: 5, boardRef)
                    showAddDialog = false
                }) { Text("যোগ করুন") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("বাতিল") } }
        )
    }
}

@Composable
fun CertificateScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onIssueCertificate: (String, String) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit
) {
    BackHandler(onBack = onBack)
    val certTypes = listOf("প্রত্যয়নপত্র", "চারিত্রিক সনদ", "ভর্তি প্রত্যয়ন", "Transfer Certificate", "প্রশংসাপত্র")
    var selectedType by remember { mutableStateOf(certTypes.first()) }
    var selectedStudent by remember { mutableStateOf(state.students.first()) }
    val todaySlash = remember { SchoolDateUtil.todayBnSlash() }
    val bodyText = "এই মর্মে প্রত্যয়ন করা যাচ্ছে যে, ${selectedStudent.nameBn}, পিতা: ${selectedStudent.fatherName}, মাতা: ${selectedStudent.motherName}, অত্র প্রতিষ্ঠানের ${selectedStudent.className} (রোল: ${selectedStudent.roll.toBn()}, আইডি: ${selectedStudent.id})-এর একজন নিয়মিত ও অধ্যবসায়ী শিক্ষার্থী। আমার জানামতে তাঁর স্বভাব-চরিত্র উত্তম। আমি তাঁর সর্বাঙ্গীণ উন্নতি কামনা করি।"

    val certDoc = remember(selectedType, selectedStudent, state.certificates.size) {
        DocumentPreviewData(
            title = selectedType,
            subtitle = "সনদ নং: CRT-2026-0${21 + state.certificates.size} • তারিখ: $todaySlash",
            filePrefix = "Certificate_${selectedStudent.id}",
            badge = "OFFICIAL",
            lines = listOf(
                "শিক্ষার্থীর নাম" to selectedStudent.nameBn,
                "আইডি ও রেজিঃ" to "${selectedStudent.id} • ${selectedStudent.registrationNo}",
                "পিতা ও মাতা" to "${selectedStudent.fatherName} / ${selectedStudent.motherName}",
                "শ্রেণি ও রোল" to "${selectedStudent.className} (${selectedStudent.section}) • রোল ${selectedStudent.roll.toBn()}"
            ),
            bodyParagraph = bodyText,
            footerRight = "${state.schoolProfile.principalName} (প্রধান শিক্ষক)"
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
            Text("প্রত্যয়নপত্র ও সনদ জেনারেটর", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                FilterChip(selected = selectedStudent.id == s.id, onClick = { selectedStudent = s }, label = { Text("${s.nameBn} (${s.id})") })
            }
        }

        // Official Bordered Certificate Preview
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
                Image(painter = painterResource(id = R.drawable.img_school_crest), contentDescription = null, modifier = Modifier.size(48.dp).clip(CircleShape))
                Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                Text("${state.schoolProfile.addressBn} • EIIN: ${state.schoolProfile.eiin}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563))
                Surface(color = AcademicAmberContainer, shape = RoundedCornerShape(50)) {
                    Text(selectedType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnAcademicAmberContainer, modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("সনদ নং: CRT-2026-0${21 + state.certificates.size}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                    Text("তারিখ: $todaySlash", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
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
            onClick = { onIssueCertificate(selectedType, selectedStudent.id) },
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

        SectionHeader(title = "পূর্ববর্তী সনদের ইতিহাস")
        state.certificates.forEach { c ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${c.certNo} • ${c.typeBn}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${c.studentName} (${c.className})", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(c.dateBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun NoticeSmsScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    onSendNotice: (String, String, String) -> Unit,
    onSendSms: (String, String, Int) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("সকল শিক্ষার্থী") }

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
            options = if (state.currentRole.isTeacherOnly) listOf("নোটিশ বোর্ড") else listOf("নোটিশ বোর্ড", "SMS টেমপ্লেট"),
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
                            listOf("সকল শিক্ষার্থী", "পঞ্চম শ্রেণি", "সকল শিক্ষক", "একজন শিক্ষার্থী").forEach { aud ->
                                FilterChip(selected = audience == aud, onClick = { audience = aud }, label = { Text(aud) })
                            }
                        }
                        Button(
                            onClick = {
                                onSendNotice(title, body, audience)
                                title = ""
                                body = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("নোটিশ প্রকাশ করুন")
                        }
                    }
                }
            }

            state.notices.forEach { n ->
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(n.titleBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(n.bodyBn, style = MaterialTheme.typography.bodySmall)
                        Text("${n.audienceBn} • ${n.dateBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        } else {
            val templates = listOf(
                Triple("ভর্তি নিশ্চিতকরণ", "নতুন ভর্তি হওয়া অভিভাবক", state.students.size),
                Triple("বকেয়া বেতন তাগাদা", "বকেয়া তালিকাভুক্ত অভিভাবক", state.students.count { it.totalDue > 0 }),
                Triple("পরীক্ষার রুটিন প্রকাশ", "সকল শ্রেণির অভিভাবক", state.students.size),
                Triple("ফলাফল প্রকাশ", "পঞ্চম শ্রেণির অভিভাবক", state.students.count { it.className == "পঞ্চম শ্রেণি" }),
                Triple("অনুপস্থিতি সতর্কতা", "আজকের অনুপস্থিত শিক্ষার্থী", state.studentAttendanceMap.values.count { it == AttendanceStatus.ABSENT })
            )
            templates.forEach { (tpl, rec, cnt) ->
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("প্রাপক: $rec (${cnt.toBn()} জন)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = {
                            onSendSms(tpl, rec, cnt)
                            state.students.firstOrNull()?.let { s ->
                                SchoolIntentActions.sendSmsApp(context, s.guardianMobile, "${state.schoolProfile.nameBn}: $tpl — $rec")
                            }
                        }, shape = RoundedCornerShape(12.dp)) {
                            Text("পাঠান")
                        }
                    }
                }
            }

            SectionHeader(title = "SMS প্রেরণের ইতিহাস")
            state.smsLogs.forEach { log ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("${log.templateBn} (${log.count.toBn()} টি)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(log.recipientBn, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("${log.statusBn}\n${log.timeBn}", style = MaterialTheme.typography.labelSmall, color = StatusPresentGreen)
                    }
                }
            }
        }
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

    data class ReportSpec(
        val title: String,
        val desc: String,
        val prefix: String,
        val headers: List<String>,
        val rows: List<List<String>>,
        val doc: DocumentPreviewData
    )

    val specs = remember(state) {
        val today = SchoolDateUtil.todayBnSlash()
        listOf(
            ReportSpec(
                title = "ভর্তি ও শিক্ষার্থী রিপোর্ট (${state.schoolProfile.academicYear})",
                desc = "মোট ${state.students.size.toBn()} জন সক্রিয় শিক্ষার্থী ও অভিভাবক তালিকা",
                prefix = "Students_Report",
                headers = listOf("ID", "Name", "Class", "Section", "Roll", "Guardian Mobile"),
                rows = state.students.map { listOf(it.id, it.nameBn, it.className, it.section, it.roll.toString(), it.guardianMobile) },
                doc = DocumentPreviewData(
                    title = "শিক্ষার্থী ও ভর্তি তালিকা রিপোর্ট",
                    subtitle = "মোট শিক্ষার্থী: ${state.students.size.toBn()} জন • তারিখ: $today",
                    filePrefix = "Students_Report",
                    badge = "REPORT",
                    lines = state.students.map { "${it.id} (${it.className})" to "${it.nameBn} • রোল ${it.roll.toBn()}" }
                )
            ),
            ReportSpec(
                title = "বেতন আদায় রিপোর্ট",
                desc = "মোট ${state.receipts.size.toBn()}টি রসিদ • মোট আদায় ৳${state.receipts.sumOf { it.paidAmount }.toBn()}",
                prefix = "Fee_Collection_Report",
                headers = listOf("ReceiptNo", "StudentID", "StudentName", "FeeType", "Paid", "Method", "Date"),
                rows = state.receipts.map { listOf(it.receiptNo, it.studentId, it.studentName, it.feeType, it.paidAmount.toString(), it.method.labelBn, it.dateBn) },
                doc = DocumentPreviewData(
                    title = "বেতন আদায় রিপোর্ট",
                    subtitle = "মোট আদায়: ৳${state.receipts.sumOf { it.paidAmount }.toBn()} • তারিখ: $today",
                    filePrefix = "Fee_Collection_Report",
                    badge = "FINANCE",
                    lines = state.receipts.map { "${it.receiptNo} (${it.studentName})" to "৳${it.paidAmount.toBn()} • ${it.method.labelBn}" }
                )
            ),
            ReportSpec(
                title = "বকেয়া বেতন রিপোর্ট",
                desc = "বকেয়া শিক্ষার্থী: ${state.students.count { it.totalDue > 0 }.toBn()} জন • মোট বকেয়া ৳${state.students.sumOf { it.totalDue }.toBn()}",
                prefix = "Due_Report",
                headers = listOf("StudentID", "Name", "Class", "DueAmount", "GuardianMobile"),
                rows = state.students.filter { it.totalDue > 0 }.map { listOf(it.id, it.nameBn, it.className, it.totalDue.toString(), it.guardianMobile) },
                doc = DocumentPreviewData(
                    title = "বকেয়া বেতন তালিকা",
                    subtitle = "মোট বকেয়া: ৳${state.students.sumOf { it.totalDue }.toBn()} • তারিখ: $today",
                    filePrefix = "Due_Report",
                    badge = "DUE LIST",
                    lines = state.students.filter { it.totalDue > 0 }.map { "${it.nameBn} (${it.className})" to "৳${it.totalDue.toBn()} • ${it.guardianMobile}" }
                )
            ),
            ReportSpec(
                title = "শিক্ষার্থী উপস্থিতি রিপোর্ট",
                desc = "আজকের উপস্থিত, দেরিতে ও অনুপস্থিত পরিসংখ্যান",
                prefix = "Student_Attendance_Report",
                headers = listOf("StudentID", "Name", "Class", "Status"),
                rows = state.students.map { listOf(it.id, it.nameBn, it.className, (state.studentAttendanceMap[it.id] ?: AttendanceStatus.PRESENT).labelBn) },
                doc = DocumentPreviewData(
                    title = "দৈনিক শিক্ষার্থী উপস্থিতি রিপোর্ট",
                    subtitle = "তারিখ: $today",
                    filePrefix = "Student_Attendance_Report",
                    badge = "ATTENDANCE",
                    lines = state.students.map { "${it.roll.toBn()}. ${it.nameBn}" to (state.studentAttendanceMap[it.id] ?: AttendanceStatus.PRESENT).labelBn }
                )
            ),
            ReportSpec(
                title = "শিক্ষক উপস্থিতি ও বেতন রিপোর্ট",
                desc = "মোট ${state.teachers.size.toBn()} জন শিক্ষকের প্রবেশ-প্রস্থান ও বেতন তথ্য",
                prefix = "Teacher_Report",
                headers = listOf("TeacherID", "Name", "Subject", "InTime", "OutTime", "Status", "Salary"),
                rows = state.teachers.map { listOf(it.id, it.nameBn, it.subjectBn, it.timeInToday, it.timeOutToday, it.todayStatus.labelBn, it.salaryAmount.toString()) },
                doc = DocumentPreviewData(
                    title = "শিক্ষক উপস্থিতি ও বেতন রিপোর্ট",
                    subtitle = "তারিখ: $today",
                    filePrefix = "Teacher_Report",
                    badge = "STAFF",
                    lines = state.teachers.map { "${it.nameBn} (${it.subjectBn})" to "${it.todayStatus.labelBn} • ৳${it.salaryAmount.toBn()}" }
                )
            ),
            ReportSpec(
                title = "পরীক্ষার ফলাফল ও মেধাতালিকা",
                desc = "বিষয়ভিত্তিক প্রাপ্ত নম্বর, GPA ও গ্রেড তালিকা",
                prefix = "Exam_Results_Report",
                headers = listOf("StudentID", "Name", "Subject", "ObtainedMarks", "Grade", "GPA"),
                rows = state.marksRows.map { listOf(it.studentId, it.nameBn, it.subjectName, it.obtainedMarks.toString(), it.grade, it.gpa) },
                doc = DocumentPreviewData(
                    title = "পরীক্ষার ফলাফল ও মেধাতালিকা",
                    subtitle = "তারিখ: $today",
                    filePrefix = "Exam_Results_Report",
                    badge = "RESULT",
                    lines = state.marksRows.sortedByDescending { it.obtainedMarks }.map { "${it.roll.toBn()}. ${it.nameBn}" to "${it.obtainedMarks.toBn()}/${it.fullMarks.toBn()} • ${it.grade} (GPA ${it.gpa})" }
                )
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
            Text("রিপোর্ট ও এক্সপোর্ট কেন্দ্র", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        specs.forEach { spec ->
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(spec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(spec.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    }
}

@Composable
fun SettingsAndSyncScreen(
    state: SchoolUiState,
    isSyncOnly: Boolean,
    onBack: () -> Unit,
    onUpdateSchool: (String, String, String, String, String) -> Unit,
    onChangePassword: (String, String, (Boolean, String) -> Unit) -> Unit,
    onTogglePermission: (String) -> Unit,
    onToggleOffline: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onSyncAll: () -> Unit
) {
    BackHandler(onBack = onBack)
    var schoolName by remember(state.schoolProfile.nameBn) { mutableStateOf(state.schoolProfile.nameBn) }
    var eiin by remember(state.schoolProfile.eiin) { mutableStateOf(state.schoolProfile.eiin) }
    var phone by remember(state.schoolProfile.phone) { mutableStateOf(state.schoolProfile.phone) }
    var address by remember(state.schoolProfile.addressBn) { mutableStateOf(state.schoolProfile.addressBn) }
    var principal by remember(state.schoolProfile.principalName) { mutableStateOf(state.schoolProfile.principalName) }

    var passTargetId by remember(state.activeUserEmail) { mutableStateOf(state.activeUserEmail.ifBlank { "admin@school.edu.bd" }) }
    var newPassText by remember { mutableStateOf("") }
    var passStatusMsg by remember { mutableStateOf<String?>(null) }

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

        // Theme Toggle Card
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("অ্যাপ থিম (ডার্ক / লাইট)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(if (state.isDarkTheme) "অবসিডিয়ান ডার্ক মোড সক্রিয়" else "আর্কিভাল লাইট মোড সক্রিয়", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.isDarkTheme, onCheckedChange = { onToggleDarkTheme() })
            }
        }

        // Sync Status Card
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

        if (!isSyncOnly) {
            SectionHeader(title = "প্রতিষ্ঠানের মূল তথ্য")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = schoolName, onValueChange = { schoolName = it }, label = { Text("প্রতিষ্ঠানের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = principal, onValueChange = { principal = it }, label = { Text("প্রধান শিক্ষকের নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eiin, onValueChange = { eiin = it }, label = { Text("EIIN নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { onUpdateSchool(schoolName, eiin, phone, address, principal) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("তথ্য সংরক্ষণ করুন")
                    }
                }
            }

            SectionHeader(title = "পাসওয়ার্ড পরিবর্তন")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = passTargetId, onValueChange = { passTargetId = it }, label = { Text("ইমেইল বা মোবাইল নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPassText, onValueChange = { newPassText = it }, label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (passStatusMsg != null) {
                        Text(passStatusMsg!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    FilledTonalButton(
                        onClick = {
                            if (newPassText.length >= 4) {
                                onChangePassword(passTargetId, newPassText) { ok, msg ->
                                    passStatusMsg = msg
                                    if (ok) newPassText = ""
                                }
                            } else {
                                passStatusMsg = "কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("পাসওয়ার্ড আপডেট করুন") }
                }
            }

            SectionHeader(title = "নিবন্ধিত ব্যবহারকারী (${state.cachedUsers.size.toBn()} জন)")
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.cachedUsers.forEach { u ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.fullNameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${u.email.ifBlank { u.mobile }} • ${u.designationBn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(u.roleCode, style = MaterialTheme.typography.labelSmall, color = OnEmeraldPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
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

