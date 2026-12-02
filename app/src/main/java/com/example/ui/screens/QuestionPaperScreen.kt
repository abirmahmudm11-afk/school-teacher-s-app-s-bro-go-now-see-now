package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun QuestionPaperScreen(
    state: SchoolUiState,
    onBack: (() -> Unit)?,
    onAddQuestion: (
        type: QuestionType,
        prompt: String,
        answer: String,
        marks: Int,
        boardRef: String,
        subjectBn: String,
        className: String,
        boardName: String,
        yearBn: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String
    ) -> Unit,
    onUpdateQuestion: (QuestionItem) -> Unit,
    onDuplicateQuestion: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onMoveUp: (Int) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onExportOmrPdf: (String, Int) -> Unit,
    onPrintOmrSheet: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (onBack != null) BackHandler(onBack = onBack)

    var paperTab by remember { mutableIntStateOf(0) } // 0 = প্রশ্নপত্র তৈরি, 1 = OMR শীট
    var isTeacherCopy by remember { mutableStateOf(true) }
    var paperSet by remember { mutableStateOf("সেট ক") }
    var paperTitle by remember(state.schoolProfile.academicYear) { mutableStateOf("বার্ষিক পরীক্ষা ${state.schoolProfile.academicYear}") }
    var paperTime by remember { mutableStateOf("২ ঘণ্টা ৩০ মিনিট") }
    var paperInstructions by remember { mutableStateOf("সকল প্রশ্নের উত্তর দিতে হবে। ডান পাশের সংখ্যা প্রশ্নের পূর্ণমান জ্ঞাপক।") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("সব বিষয়") }
    var selectedClass by remember { mutableStateOf("সব শ্রেণি") }
    var selectedBoard by remember { mutableStateOf("সব বোর্ড") }
    var selectedYear by remember { mutableStateOf("সব সাল") }
    var selectedType by remember { mutableStateOf<QuestionType?>(null) }
    var selectedIds by remember(state.questions) { mutableStateOf(state.questions.map { it.id }.toSet()) }

    var showAddOrEditDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionItem?>(null) }
    var omrCount by remember { mutableIntStateOf(100) }
    var omrTitle by remember { mutableStateOf("বার্ষিক পরীক্ষা ${state.schoolProfile.academicYear} (MCQ)") }

    val filteredQuestions = remember(
        state.questions, searchQuery, selectedSubject, selectedClass, selectedBoard, selectedYear, selectedType
    ) {
        val qLower = searchQuery.trim()
        state.questions.filter { item ->
            (qLower.isEmpty() || item.promptBn.contains(qLower, ignoreCase = true) || item.boardRef.contains(qLower, ignoreCase = true)) &&
                (selectedSubject == "সব বিষয়" || item.subjectBn == selectedSubject) &&
                (selectedClass == "সব শ্রেণি" || item.className == selectedClass) &&
                (selectedBoard == "সব বোর্ড" || item.boardName == selectedBoard) &&
                (selectedYear == "সব সাল" || item.yearBn == selectedYear) &&
                (selectedType == null || item.type == selectedType)
        }
    }

    val paperQuestions = remember(filteredQuestions, selectedIds, paperSet) {
        val chosen = filteredQuestions.filter { it.id in selectedIds }.ifEmpty { filteredQuestions }
        if (paperSet == "সেট খ") chosen.reversed() else chosen
    }
    val totalMarks = paperQuestions.sumOf { it.marks }

    val questionDoc = remember(paperQuestions, isTeacherCopy, selectedClass, selectedSubject, paperSet, totalMarks, paperTitle, paperTime, paperInstructions) {
        DocumentPreviewData(
            title = "$paperTitle — $selectedSubject ($paperSet)",
            subtitle = "$selectedClass • পূর্ণমান: ${totalMarks.toBn()} • সময়: $paperTime • প্রশ্ন: ${paperQuestions.size.toBn()}টি • পৃষ্ঠা ১",
            filePrefix = "QuestionPaper_${paperSet}_${if (isTeacherCopy) "Teacher" else "Student"}",
            badge = if (isTeacherCopy) "শিক্ষক কপি • $paperSet" else "শিক্ষার্থী কপি • $paperSet",
            lines = paperQuestions.mapIndexed { idx, q ->
                val optText = if (q.type == QuestionType.MCQ && q.optionA.isNotBlank()) {
                    "\n(ক) ${q.optionA}  (খ) ${q.optionB}  (গ) ${q.optionC}  (ঘ) ${q.optionD}"
                } else ""
                "প্রশ্ন ${(idx + 1).toBn()} (${q.marks.toBn()} নম্বর)" to
                    if (isTeacherCopy) "${q.promptBn}$optText\n[${q.answerBn}]" else "${q.promptBn}$optText"
            },
            bodyParagraph = "নির্দেশনা: $paperInstructions"
        )
    }

    val answerKeyDoc = remember(paperQuestions, selectedSubject, paperSet) {
        DocumentPreviewData(
            title = "উত্তরমালা (Answer Key) — $selectedSubject ($paperSet)",
            subtitle = "মোট প্রশ্ন: ${paperQuestions.size.toBn()}টি • পূর্ণমান: ${totalMarks.toBn()}",
            filePrefix = "AnswerKey_${paperSet}",
            badge = "ANSWER KEY",
            lines = paperQuestions.mapIndexed { idx, q ->
                "প্রশ্ন ${(idx + 1).toBn()}" to q.answerBn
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
                Text("প্রশ্নপত্র ও OMR জেনারেটর", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = { editingQuestion = null; showAddOrEditDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("add_question_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("প্রশ্ন যোগ")
            }
        }

        SegmentedPillBar(
            options = listOf("প্রশ্নব্যাংক ও প্রশ্নপত্র", "OMR উত্তরপত্র (১–১০০)"),
            selectedIndex = paperTab,
            onSelect = { paperTab = it }
        )

        if (paperTab == 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("প্রশ্ন বা বোর্ড সূত্র দিয়ে খুঁজুন...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Rounded.Close, contentDescription = null) }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 5 Filters: Subject, Class, Board, Year, Type
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("সব বিষয়", "বাংলা", "ইংরেজি", "গণিত", "বিজ্ঞান", "ধর্ম", "সমাজ", "ইসলাম", "ICT").forEach { sub ->
                    FilterChip(selected = selectedSubject == sub, onClick = { selectedSubject = sub }, label = { Text(sub) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("সব শ্রেণি") + state.enabledClasses.keys).distinct().forEach { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                }
                listOf("সব বোর্ড", "ঢাকা বোর্ড", "রাজশাহী বোর্ড", "চট্টগ্রাম বোর্ড", "কুমিল্লা বোর্ড").forEach { brd ->
                    FilterChip(selected = selectedBoard == brd, onClick = { selectedBoard = brd }, label = { Text(brd) })
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("সব সাল", "২০২৬", "২০২৫", "২০২৪").forEach { yr ->
                    FilterChip(selected = selectedYear == yr, onClick = { selectedYear = yr }, label = { Text(yr) })
                }
                FilterChip(selected = selectedType == null, onClick = { selectedType = null }, label = { Text("সব ধরন") })
                QuestionType.entries.forEach { t ->
                    FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t.labelBn) })
                }
            }

            // Copy mode + Set A / Set B
            SegmentedPillBar(
                options = listOf("শিক্ষক কপি (উত্তরসহ)", "শিক্ষার্থী কপি (শুধু প্রশ্ন)"),
                selectedIndex = if (isTeacherCopy) 0 else 1,
                onSelect = { isTeacherCopy = it == 0 }
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("সেট ক", "সেট খ").forEach { s ->
                    FilterChip(selected = paperSet == s, onClick = { paperSet = s }, label = { Text(s) })
                }
                Spacer(Modifier.weight(1f))
                Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(50)) {
                    Text(
                        "নির্বাচিত: ${paperQuestions.size.toBn()}টি • পূর্ণমান: ${totalMarks.toBn()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnEmeraldPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Question Bank Cards with Checkboxes, Edit, Duplicate, Move Up, Delete
            if (filteredQuestions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Quiz,
                    title = "কোনো প্রশ্ন পাওয়া যায়নি",
                    subtitle = "উপরে \"প্রশ্ন যোগ\" বাটনে ট্যাপ করে নতুন প্রশ্ন যুক্ত করুন।",
                    actionLabel = "প্রশ্ন যোগ",
                    onAction = { editingQuestion = null; showAddOrEditDialog = true }
                )
            } else {
                filteredQuestions.forEachIndexed { idx, q ->
                    val isChecked = q.id in selectedIds
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, if (isChecked) EmeraldPrimary else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) selectedIds + q.id else selectedIds - q.id
                                        }
                                    )
                                    Column {
                                        Text("${q.subjectBn} • ${q.type.labelBn}", style = MaterialTheme.typography.labelSmall, color = SlateIndigo, fontWeight = FontWeight.Bold)
                                        Text("${q.className} • ${q.boardName} ${q.yearBn} • ${q.marks.toBn()} নম্বর", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onMoveUp(idx) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "উপরে", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { editingQuestion = q; showAddOrEditDialog = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDuplicateQuestion(q.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "ডুপ্লিকেট", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onDeleteQuestion(q.id) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", modifier = Modifier.size(16.dp), tint = StatusAbsentRed)
                                    }
                                }
                            }
                            Text("${(idx + 1).toBn()}. ${q.promptBn}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (q.type == QuestionType.MCQ && q.optionA.isNotBlank()) {
                                Text("(ক) ${q.optionA}   (খ) ${q.optionB}\n(গ) ${q.optionC}   (ঘ) ${q.optionD}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isTeacherCopy) {
                                Surface(color = StatusPresentBg, shape = RoundedCornerShape(8.dp)) {
                                    Text(q.answerBn, style = MaterialTheme.typography.labelSmall, color = StatusPresentGreen, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Paper metadata setup + Chosen Questions List
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("প্রশ্নপত্র তথ্য ও নির্দেশনা", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = paperTitle,
                            onValueChange = { paperTitle = it },
                            label = { Text("পরীক্ষার নাম") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                        OutlinedTextField(
                            value = paperTime,
                            onValueChange = { paperTime = it },
                            label = { Text("সময়") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = paperInstructions,
                        onValueChange = { paperInstructions = it },
                        label = { Text("প্রশ্নপত্রের নির্দেশনা") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (paperQuestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "বাছাই করা প্রশ্ন তালিকা (${paperQuestions.size.toBn()}টি)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                        paperQuestions.forEachIndexed { idx, q ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${(idx + 1).toBn()}. ${q.promptBn} (${q.marks.toBn()} নং)",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { selectedIds = selectedIds - q.id }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "সরান", modifier = Modifier.size(16.dp), tint = StatusAbsentRed)
                                    Spacer(Modifier.width(2.dp))
                                    Text("সরান", color = StatusAbsentRed, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }

            // Formatted Paper Preview Header
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, EmeraldPrimary),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarImage(
                            photoPath = state.schoolProfile.logoPath,
                            fallbackResId = R.drawable.img_school_crest,
                            contentDescription = state.schoolProfile.nameBn,
                            size = 38.dp,
                            shape = CircleShape
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.schoolProfile.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("$paperTitle • $selectedSubject • $selectedClass • $paperSet", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                        }
                        Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(8.dp)) {
                            Text("পূর্ণমান: ${totalMarks.toBn()}", style = MaterialTheme.typography.labelSmall, color = OnEmeraldPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Text("সময়: $paperTime • নির্দেশনা: $paperInstructions", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                    HorizontalDivider()
                    Text("প্রিভিউ প্রস্তুত: ${paperQuestions.size.toBn()}টি প্রশ্ন • পৃষ্ঠা ১", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B5563))
                }
            }

            DocumentActionButtons(
                onPreview = { onPreviewDoc(questionDoc) },
                onPdfDownload = { onExportPdf(questionDoc) },
                onPrint = { onPrintDoc(questionDoc) }
            )
            OutlinedButton(
                onClick = { onExportPdf(answerKeyDoc) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("উত্তরমালা (Answer Key) PDF ডাউনলোড")
            }
        } else {
            // OMR Generator Tab
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("OMR উত্তরপত্র জেনারেটর (রোল, বিষয় ও সেট ক/খ)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = omrTitle,
                        onValueChange = { omrTitle = it },
                        label = { Text("পরীক্ষার শিরোনাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 50, 100).forEach { cnt ->
                            FilterChip(
                                selected = omrCount == cnt,
                                onClick = { omrCount = cnt },
                                label = { Text("${cnt.toBn()} প্রশ্ন") }
                            )
                        }
                    }
                }
            }

            // Visual OMR Preview Card
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, EmeraldPrimary),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${state.schoolProfile.nameBn} — OMR উত্তরপত্র", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Text("$omrTitle • মোট বৃত্ত সারি: ১–${omrCount.toBn()}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF374151))
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("রোল নম্বর: [ ][ ][ ][ ][ ][ ]", style = MaterialTheme.typography.labelSmall, color = Color(0xFF111827))
                        Text("সেট: (A)  (B)", style = MaterialTheme.typography.labelSmall, color = Color(0xFF111827), fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider()
                    (1..10).forEach { qNum ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${qNum.toBn().padStart(2, '০')}.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            listOf("ক", "খ", "গ", "ঘ").forEach { opt ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0xFF1F2937), CircleShape)
                                        .background(Color.White)
                                ) {
                                    Text(opt, fontSize = 10.sp, color = Color(0xFF1F2937))
                                }
                            }
                            Text("...", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                        }
                    }
                    Text("A4 প্রিন্ট বা PDF-এ পূর্ণ ১ থেকে ${omrCount.toBn()}টি প্রশ্ন ৪ কলামে সাজানো থাকবে।", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onExportOmrPdf(omrTitle, omrCount) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("OMR PDF ডাউনলোড")
                }
                FilledTonalButton(
                    onClick = { onPrintOmrSheet(omrTitle, omrCount) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Icon(Icons.Outlined.Print, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("OMR প্রিন্ট")
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }

    if (showAddOrEditDialog) {
        val editing = editingQuestion
        var type by remember(editing) { mutableStateOf(editing?.type ?: QuestionType.MCQ) }
        var prompt by remember(editing) { mutableStateOf(editing?.promptBn ?: "") }
        var answer by remember(editing) { mutableStateOf(editing?.answerBn ?: "") }
        var marks by remember(editing) { mutableStateOf((editing?.marks ?: 1).toString()) }
        var subject by remember(editing) { mutableStateOf(editing?.subjectBn ?: "") }
        var clsName by remember(editing) { mutableStateOf(editing?.className ?: "") }
        var board by remember(editing) { mutableStateOf(editing?.boardName ?: "") }
        var year by remember(editing) { mutableStateOf(editing?.yearBn ?: state.schoolProfile.academicYear) }
        var optA by remember(editing) { mutableStateOf(editing?.optionA ?: "") }
        var optB by remember(editing) { mutableStateOf(editing?.optionB ?: "") }
        var optC by remember(editing) { mutableStateOf(editing?.optionC ?: "") }
        var optD by remember(editing) { mutableStateOf(editing?.optionD ?: "") }

        AlertDialog(
            onDismissRequest = { showAddOrEditDialog = false },
            title = { Text(if (editing == null) "নতুন প্রশ্ন যোগ করুন" else "প্রশ্ন সম্পাদনা করুন") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuestionType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelBn) })
                        }
                    }
                    OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("প্রশ্ন লিখুন") })
                    if (type == QuestionType.MCQ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("ক") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("খ") }, modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("গ") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("ঘ") }, modifier = Modifier.weight(1f))
                        }
                    }
                    OutlinedTextField(value = answer, onValueChange = { answer = it }, label = { Text("সঠিক উত্তর (উত্তরমালা/শিক্ষক কপি)") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("বিষয়") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = clsName, onValueChange = { clsName = it }, label = { Text("শ্রেণি") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = board, onValueChange = { board = it }, label = { Text("বোর্ড") }, modifier = Modifier.weight(1.2f))
                        OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("সাল") }, modifier = Modifier.weight(0.8f))
                        OutlinedTextField(value = marks, onValueChange = { marks = it.filter(Char::isDigit) }, label = { Text("নম্বর") }, modifier = Modifier.weight(0.8f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (prompt.isBlank()) return@Button
                    val cleanBoardRef = listOf(board.trim(), year.trim()).filter { it.isNotBlank() }.joinToString(" ")
                    if (editing == null) {
                        onAddQuestion(type, prompt, answer, marks.toIntOrNull() ?: 1, cleanBoardRef, subject, clsName, board, year, optA, optB, optC, optD)
                    } else {
                        onUpdateQuestion(
                            editing.copy(
                                type = type, promptBn = prompt, answerBn = answer, marks = marks.toIntOrNull() ?: 1,
                                subjectBn = subject, className = clsName, boardName = board, yearBn = year,
                                boardRef = cleanBoardRef, optionA = optA, optionB = optB, optionC = optC, optionD = optD
                            )
                        )
                    }
                    showAddOrEditDialog = false
                }) { Text(if (editing == null) "যোগ করুন" else "আপডেট") }
            },
            dismissButton = { TextButton(onClick = { showAddOrEditDialog = false }) { Text("বাতিল") } }
        )
    }
}
