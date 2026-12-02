package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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

private val ALL_MONTHS_BN = listOf(
    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
)

@Composable
fun FeeManagementScreen(
    state: SchoolUiState,
    onRecordPayment: (
        studentId: String,
        monthsBn: String,
        feeType: String,
        totalFee: Int,
        paidAmount: Int,
        waiverAmount: Int,
        transactionId: String,
        method: PaymentMethod,
        remarks: String
    ) -> FeeReceipt?,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onUpdateClassFees: (className: String, monthlyFee: Int, admissionFee: Int, examFee: Int) -> Unit,
    onSendBulkDueSms: (Int, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var lookupId by remember { mutableStateOf("") }
    var selectedMonths by remember { mutableStateOf(setOf("নভেম্বর")) }
    var selectedFeeType by remember { mutableStateOf("মাসিক বেতন") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidAmountText by remember { mutableStateOf("") }
    var waiverAmountText by remember { mutableStateOf("0") }
    var transactionId by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var previewReceipt by remember { mutableStateOf<FeeReceipt?>(null) }

    val selectedStudent = remember(state.students, lookupId) {
        val clean = lookupId.trim()
        if (clean.isEmpty()) null
        else state.students.find {
            it.id.equals(clean, ignoreCase = true) ||
                it.registrationNo.equals(clean, ignoreCase = true) ||
                it.nameBn.contains(clean, ignoreCase = true) ||
                it.roll.toString() == clean
        }
    }

    val baseFeePerMonth = state.monthlyFeePerClass[selectedStudent?.className] ?: selectedStudent?.monthlyFee ?: 500
    val classAdmFee = state.admissionFeePerClass[selectedStudent?.className] ?: 2500
    val classExamFee = state.examFeePerClass[selectedStudent?.className] ?: 400
    val calculatedTotal = when (selectedFeeType) {
        "মাসিক বেতন" -> baseFeePerMonth * selectedMonths.size.coerceAtLeast(1)
        "পরীক্ষার ফি" -> classExamFee
        "ভর্তি ফি" -> classAdmFee
        else -> 300
    }
    val enteredWaiver = waiverAmountText.toIntOrNull()?.coerceAtLeast(0)?.coerceAtMost(calculatedTotal) ?: 0
    val payableAfterWaiver = (calculatedTotal - enteredWaiver).coerceAtLeast(0)
    val enteredPaid = paidAmountText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val remaining = (payableAfterWaiver - enteredPaid).coerceAtLeast(0)
    val advanceGenerated = (enteredPaid - payableAfterWaiver).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(stringResource(R.string.fees_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.fees_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SegmentedPillBar(
            options = listOf("বেতন আদায়", "বকেয়া", "রসিদ", "ফি সেটআপ"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it }
        )

        AnimatedContent(targetState = selectedTab, label = "fee_tab") { tab ->
            when (tab) {
                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("১. শিক্ষার্থী আইডি / নাম / রোল খুঁজুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = lookupId,
                                onValueChange = { input ->
                                    lookupId = input
                                    val clean = input.trim()
                                    val matched = if (clean.isEmpty()) null else state.students.find {
                                        it.id.equals(clean, ignoreCase = true) ||
                                            it.registrationNo.equals(clean, ignoreCase = true)
                                    }
                                    if (matched != null) {
                                        val feeAmt = state.monthlyFeePerClass[matched.className] ?: matched.monthlyFee
                                        paidAmountText = (matched.totalDue.takeIf { it > 0 } ?: feeAmt).toString()
                                    }
                                },
                                label = { Text("আইডি, রেজিঃ নং বা নাম") },
                                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("fee_student_id_input")
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.students.take(6).forEach { s ->
                                    FilterChip(
                                        selected = selectedStudent?.id == s.id,
                                        onClick = {
                                            lookupId = s.id
                                            paidAmountText = (s.totalDue.takeIf { it > 0 } ?: s.monthlyFee).toString()
                                        },
                                        label = { Text("${s.nameBn} (${s.roll.toBn()})") }
                                    )
                                }
                            }
                            if (selectedStudent != null) {
                                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(selectedStudent.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${selectedStudent.className} (${selectedStudent.section}) • রোল: ${selectedStudent.roll.toBn()}", style = MaterialTheme.typography.bodySmall)
                                            Text("পূর্বের বকেয়া: ৳${selectedStudent.totalDue.toBn()} • অগ্রিম: ৳${selectedStudent.advanceBalance.toBn()}", style = MaterialTheme.typography.labelMedium, color = if (selectedStudent.totalDue > 0) StatusAbsentRed else StatusPresentGreen)
                                        }
                                        FeeStatusPill(status = selectedStudent.feeStatus)
                                    }
                                }
                            } else if (lookupId.isNotBlank()) {
                                Surface(color = StatusAbsentBg, shape = RoundedCornerShape(12.dp)) {
                                    Text(
                                        text = "এই আইডি (${lookupId.trim()}) অনুযায়ী কোনো শিক্ষার্থী পাওয়া যায়নি",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StatusAbsentRed,
                                        modifier = Modifier.fillMaxWidth().padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("২. ফি, জানুয়ারি–ডিসেম্বর মাস ও ছাড়", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("মাসিক বেতন", "পরীক্ষার ফি", "ভর্তি ফি", "অন্যান্য ফি").forEach { ft ->
                                    FilterChip(selected = selectedFeeType == ft, onClick = { selectedFeeType = ft }, label = { Text(ft) })
                                }
                            }
                            if (selectedFeeType == "মাসিক বেতন") {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ALL_MONTHS_BN.forEach { m ->
                                        val isSel = m in selectedMonths
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedMonths = if (isSel && selectedMonths.size > 1) selectedMonths - m else selectedMonths + m },
                                            label = { Text(m) }
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = paidAmountText,
                                    onValueChange = { paidAmountText = it.filter(Char::isDigit) },
                                    label = { Text("জমা টাকা (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.3f).testTag("fee_amount_input")
                                )
                                OutlinedTextField(
                                    value = waiverAmountText,
                                    onValueChange = { waiverAmountText = it.filter(Char::isDigit) },
                                    label = { Text("ছাড় / মওকুফ (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Surface(color = if (remaining > 0) StatusLateBg else StatusPresentBg, shape = RoundedCornerShape(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("মোট: ৳${calculatedTotal.toBn()} • ছাড়: ৳${enteredWaiver.toBn()}", style = MaterialTheme.typography.bodySmall)
                                        Text("প্রদেয়: ৳${payableAfterWaiver.toBn()} • আদায়: ৳${enteredPaid.toBn()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            when {
                                                advanceGenerated > 0 -> "অবস্থা: অগ্রিম জমা"
                                                remaining > 0 -> "অবস্থা: আংশিক"
                                                else -> "অবস্থা: পরিশোধিত"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remaining > 0) StatusLateAmber else StatusPresentGreen
                                        )
                                        Text(
                                            if (advanceGenerated > 0) "অগ্রিম: ৳${advanceGenerated.toBn()}" else "বকেয়া থাকবে: ৳${remaining.toBn()}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentMethod.entries.forEach { method ->
                                    FilterChip(selected = selectedMethod == method, onClick = { selectedMethod = method }, label = { Text(method.labelBn) })
                                }
                            }
                            if (selectedMethod == PaymentMethod.BKASH || selectedMethod == PaymentMethod.NAGAD) {
                                OutlinedTextField(
                                    value = transactionId,
                                    onValueChange = { transactionId = it },
                                    label = { Text("${selectedMethod.labelBn} Transaction ID (TrxID)") },
                                    placeholder = { Text("TrxID লিখুন") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("মন্তব্য (ঐচ্ছিক)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            Text(
                                "আদায়ের তারিখ: ${SchoolDateUtil.todayBnSlash()} (স্বয়ংক্রিয়)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    if (selectedStudent != null && (enteredPaid > 0 || enteredWaiver > 0)) {
                                        previewReceipt = onRecordPayment(
                                            selectedStudent.id,
                                            selectedMonths.joinToString(", ") + " ২০২৬",
                                            selectedFeeType,
                                            calculatedTotal,
                                            enteredPaid,
                                            enteredWaiver,
                                            transactionId,
                                            selectedMethod,
                                            remarks
                                        )
                                        transactionId = ""
                                    } else {
                                        onShowMessage("সঠিক শিক্ষার্থী ও টাকার পরিমাণ লিখুন")
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("record_payment_button")
                            ) {
                                Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.fees_collect_cta))
                            }
                        }
                    }
                }

                1 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var dueClassFilter by remember { mutableStateOf("সকল শ্রেণি") }
                    val activeStudents = state.students.filter { it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত" }
                    val paidCount = activeStudents.count { it.totalDue == 0 }
                    val dueStudentsAll = activeStudents.filter { it.totalDue > 0 }
                    val dueStudents = dueStudentsAll.filter { dueClassFilter == "সকল শ্রেণি" || it.className == dueClassFilter }

                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("কে দিলো / কে দিলো না", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text("পরিশোধিত: ${paidCount.toBn()} জন • বকেয়া: ${dueStudentsAll.size.toBn()} জন", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                            }
                            Text("মোট ৳${dueStudents.sumOf { it.totalDue }.toBn()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusAbsentRed)
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (listOf("সকল শ্রেণি") + activeStudents.map { it.className }.distinct()).forEach { cls ->
                            FilterChip(selected = dueClassFilter == cls, onClick = { dueClassFilter = cls }, label = { Text(cls) })
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = {
                                if (dueStudents.isEmpty()) {
                                    onShowMessage("কোনো বকেয়া শিক্ষার্থী নেই")
                                    return@FilledTonalButton
                                }
                                val doc = DocumentPreviewData(
                                    title = "বকেয়া বেতন তালিকা ($dueClassFilter)",
                                    subtitle = "তারিখ: ${SchoolDateUtil.todayBnSlash()} • মোট বকেয়া: ৳${dueStudents.sumOf { it.totalDue }.toBn()}",
                                    filePrefix = "Bokeya_Report",
                                    badge = "DUE REPORT",
                                    lines = dueStudents.map {
                                        val estMonths = (it.totalDue / it.monthlyFee.coerceAtLeast(1)).coerceAtLeast(1)
                                        "${it.nameBn} (${it.className})" to "৳${it.totalDue.toBn()} (${estMonths.toBn()} মাস) • ${it.guardianMobile}"
                                    }
                                )
                                onExportPdf(doc)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("বকেয়া PDF")
                        }
                        Button(
                            onClick = {
                                if (dueStudents.isEmpty()) {
                                    onShowMessage("কোনো বকেয়া শিক্ষার্থী নেই")
                                    return@Button
                                }
                                val msg = "${state.schoolProfile.nameBn}: আপনার সন্তানের বকেয়া মাসিক বেতন দ্রুত পরিশোধ করার জন্য অনুরোধ করা হলো।"
                                onSendBulkDueSms(dueStudents.size, msg)
                                dueStudents.firstOrNull()?.let { first ->
                                    SchoolIntentActions.sendSmsApp(context, first.guardianMobile, msg)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("সবার বকেয়া SMS")
                        }
                    }

                    if (dueStudents.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Payments,
                            title = "কোনো বকেয়া নেই",
                            subtitle = "সকল শিক্ষার্থীর বেতন পরিশোধিত অথবা এখনো কোনো শিক্ষার্থী যুক্ত হয়নি।"
                        )
                    } else {
                        dueStudents.forEach { s ->
                            val monthsDue = (s.totalDue / s.monthlyFee.coerceAtLeast(1)).coerceAtLeast(1)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${s.nameBn} (${s.id})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${s.className} (${s.section}) • আনুমানিক ${monthsDue.toBn()} মাসের বকেয়া", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("মোবাইল: ${s.guardianMobile}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (s.guardianMobile.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    SchoolIntentActions.sendSmsApp(
                                                        context,
                                                        s.guardianMobile,
                                                        "${state.schoolProfile.nameBn}: ${s.nameBn}-এর বকেয়া বেতন ৳${s.totalDue.toBn()} পরিশোধ করার জন্য অনুরোধ করা হলো।"
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Outlined.Sms, contentDescription = "বকেয়া তাগাদা SMS", tint = StatusLateAmber)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("৳ ${s.totalDue.toBn()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusAbsentRed)
                                            TextButton(onClick = { lookupId = s.id; paidAmountText = s.totalDue.toString(); selectedTab = 0 }) { Text("আদায় করুন") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val todaySlash = remember { SchoolDateUtil.todayBnSlash() }
                    val todayReceipts = remember(state.receipts, todaySlash) {
                        state.receipts.filter { it.dateBn == todaySlash }
                    }
                    val todayTotal = todayReceipts.sumOf { it.paidAmount }
                    val todayPayerCount = todayReceipts.map { it.studentId }.distinct().size
                    val cashTotal = state.receipts.filter { it.method == PaymentMethod.CASH }.sumOf { it.paidAmount }
                    val bkashTotal = state.receipts.filter { it.method == PaymentMethod.BKASH }.sumOf { it.paidAmount }
                    val nagadTotal = state.receipts.filter { it.method == PaymentMethod.NAGAD }.sumOf { it.paidAmount }
                    val grandTotal = cashTotal + bkashTotal + nagadTotal

                    Surface(shape = RoundedCornerShape(20.dp), color = EmeraldPrimaryContainer) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("আজকের আদায় ($todaySlash)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnEmeraldPrimaryContainer)
                            Text("৳ ${todayTotal.toBn()} (${todayPayerCount.toBn()} জন দিয়েছে • ${todayReceipts.size.toBn()} রসিদ)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            HorizontalDivider(color = OnEmeraldPrimaryContainer.copy(alpha = 0.15f))
                            Text("মোট আদায়: ৳${grandTotal.toBn()} • নগদ: ৳${cashTotal.toBn()} • বিকাশ: ৳${bkashTotal.toBn()} • নগদ অ্যাপ: ৳${nagadTotal.toBn()}", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (todayReceipts.isNotEmpty()) {
                        SectionHeader(title = "আজকের পেমেন্ট তালিকা (${todayReceipts.size.toBn()}টি)")
                        todayReceipts.take(5).forEach { rec ->
                            Surface(
                                modifier = Modifier.clickable { previewReceipt = rec },
                                shape = RoundedCornerShape(14.dp),
                                color = StatusPresentBg
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${rec.studentName} (${rec.className})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = Color(0xFF111827))
                                    Text("৳${rec.paidAmount.toBn()} (${rec.method.labelBn})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = StatusPresentGreen)
                                }
                            }
                        }
                    }

                    var reportMonth by remember { mutableStateOf("নভেম্বর") }
                    val activeForMonth = state.students.filter { it.status != "অনলাইন আবেদন" && it.status != "প্রত্যাখ্যাত" }
                    if (activeForMonth.isNotEmpty()) {
                        SectionHeader(title = "মাসিক আদায় টেবিল ($reportMonth ${state.schoolProfile.academicYear})")
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ALL_MONTHS_BN.forEach { m ->
                                FilterChip(selected = reportMonth == m, onClick = { reportMonth = m }, label = { Text(m) })
                            }
                        }
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("শিক্ষার্থী", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                                    Text("ফি / জমা", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Text("ছাড় / বকেয়া", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                }
                                HorizontalDivider()
                                activeForMonth.forEach { stu ->
                                    val monthReceipts = state.receipts.filter { it.studentId == stu.id && it.monthsBn.contains(reportMonth) }
                                    val monthPaid = monthReceipts.sumOf { it.paidAmount }
                                    val monthWaiver = monthReceipts.sumOf { it.waiverAmount }
                                    val feeRate = state.monthlyFeePerClass[stu.className] ?: stu.monthlyFee
                                    val monthDue = (feeRate - monthPaid - monthWaiver).coerceAtLeast(0)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1.4f)) {
                                            Text(stu.nameBn, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                            Text("${stu.className} • রোল ${stu.roll.toBn()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("ফি: ৳${feeRate.toBn()}", style = MaterialTheme.typography.labelSmall)
                                            Text("জমা: ৳${monthPaid.toBn()}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                        }
                                        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                                            Text("ছাড়: ৳${monthWaiver.toBn()}", style = MaterialTheme.typography.labelSmall, color = SlateIndigo)
                                            Text("বকেয়া: ৳${monthDue.toBn()}", style = MaterialTheme.typography.labelSmall, color = if (monthDue > 0) StatusAbsentRed else StatusPresentGreen, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }

                    SectionHeader(title = "রসিদের তালিকা (Room-এ সংরক্ষিত)")
                    if (state.receipts.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "কোনো রসিদ পাওয়া যায়নি",
                            subtitle = "বেতন আদায় করলে রসিদের তালিকা এখানে সংরক্ষিত হবে।"
                        )
                    } else {
                        state.receipts.forEach { rec ->
                            Surface(
                                modifier = Modifier.clickable { previewReceipt = rec },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${rec.receiptNo} • ${rec.studentName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${rec.feeType} (${rec.monthsBn}) • ${rec.method.labelBn}${if (rec.transactionId.isNotBlank()) " (${rec.transactionId})" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("আদায়কারী: ${rec.receiverName} • ${rec.dateBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("৳ ${rec.paidAmount.toBn()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                        if (rec.waiverAmount > 0) Text("ছাড়: ৳${rec.waiverAmount.toBn()}", style = MaterialTheme.typography.labelSmall, color = SlateIndigo)
                                        if (rec.remainingDue > 0) Text("বকেয়া: ৳${rec.remainingDue.toBn()}", style = MaterialTheme.typography.labelSmall, color = StatusLateAmber)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var editingFeeClass by remember { mutableStateOf<String?>(null) }
                    SectionHeader(title = "শ্রেণিভিত্তিক ৩টি ফি কাঠামো (${state.schoolProfile.academicYear})")
                    state.monthlyFeePerClass.forEach { (clsName, monthlyFee) ->
                        val admFee = state.admissionFeePerClass[clsName] ?: 2500
                        val exFee = state.examFeePerClass[clsName] ?: 400
                        Surface(
                            onClick = { editingFeeClass = clsName },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(clsName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("ভর্তি ফি: ৳${admFee.toBn()} • পরীক্ষা ফি: ৳${exFee.toBn()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text("মাসিক: ৳ ${monthlyFee.toBn()}", style = MaterialTheme.typography.labelMedium, color = OnEmeraldPrimaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                    if (editingFeeClass != null) {
                        val cls = editingFeeClass!!
                        var monthlyInput by remember(cls) { mutableStateOf((state.monthlyFeePerClass[cls] ?: 600).toString()) }
                        var admInput by remember(cls) { mutableStateOf((state.admissionFeePerClass[cls] ?: 2500).toString()) }
                        var examInput by remember(cls) { mutableStateOf((state.examFeePerClass[cls] ?: 400).toString()) }
                        AlertDialog(
                            onDismissRequest = { editingFeeClass = null },
                            title = { Text("$cls — ফি সেটআপ") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = monthlyInput,
                                        onValueChange = { monthlyInput = it.filter(Char::isDigit) },
                                        label = { Text("মাসিক বেতন (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = admInput,
                                        onValueChange = { admInput = it.filter(Char::isDigit) },
                                        label = { Text("ভর্তি ফি (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = examInput,
                                        onValueChange = { examInput = it.filter(Char::isDigit) },
                                        label = { Text("পরীক্ষার ফি (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true
                                    )
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    onUpdateClassFees(
                                        cls,
                                        monthlyInput.toIntOrNull() ?: 600,
                                        admInput.toIntOrNull() ?: 2500,
                                        examInput.toIntOrNull() ?: 400
                                    )
                                    editingFeeClass = null
                                }) { Text("সংরক্ষণ") }
                            },
                            dismissButton = {
                                TextButton(onClick = { editingFeeClass = null }) { Text("বাতিল") }
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(92.dp))
    }

    if (previewReceipt != null) {
        val rec = previewReceipt!!
        val doc = DocumentPreviewData(
            title = "টাকা আদায়ের অফিশিয়াল রসিদ",
            subtitle = "রসিদ নং: ${rec.receiptNo} • তারিখ: ${rec.dateBn}",
            filePrefix = "Receipt_${rec.receiptNo}",
            badge = if (rec.remainingDue == 0) "PAID" else "PARTIAL",
            lines = buildList {
                add("শিক্ষার্থী" to "${rec.studentName} (${rec.studentId})")
                add("শ্রেণি ও রোল" to "${rec.className} • রোল ${rec.roll.toBn()}")
                add("ফি-এর বিবরণ" to "${rec.feeType} (${rec.monthsBn})")
                add("পেমেন্ট মাধ্যম" to rec.method.labelBn)
                if (rec.transactionId.isNotBlank()) add("TrxID" to rec.transactionId)
                add("মোট ফি" to "৳ ${rec.totalFee.toBn()}")
                if (rec.waiverAmount > 0) add("ছাড়" to "৳ ${rec.waiverAmount.toBn()}")
                add("জমা নেওয়া হয়েছে" to "৳ ${rec.paidAmount.toBn()}")
                add("অবশিষ্ট বকেয়া" to "৳ ${rec.remainingDue.toBn()}")
                add("আদায়কারী" to rec.receiverName)
            },
            bodyParagraph = "মন্তব্য: ${rec.remarks}"
        )
        MoneyReceiptBottomSheet(
            receipt = rec,
            school = state.schoolProfile,
            onDismiss = { previewReceipt = null },
            onPreview = { previewReceipt = null; onPreviewDoc(doc) },
            onExportPdf = { onExportPdf(doc) },
            onPrint = { onPrintDoc(doc) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyReceiptBottomSheet(
    receipt: FeeReceipt,
    school: SchoolProfile,
    onDismiss: () -> Unit,
    onPreview: () -> Unit,
    onExportPdf: () -> Unit,
    onPrint: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(stringResource(R.string.receipt_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, EmeraldPrimary),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AvatarImage(photoPath = school.logoPath, fallbackResId = R.drawable.img_school_crest, contentDescription = school.nameBn, size = 38.dp, shape = CircleShape)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(school.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("রসিদ নং: ${receipt.receiptNo} • ${receipt.dateBn}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                    HorizontalDivider()
                    ReceiptRow("শিক্ষার্থী", "${receipt.studentName} (${receipt.studentId})")
                    ReceiptRow("শ্রেণি ও রোল", "${receipt.className} • রোল: ${receipt.roll.toBn()}")
                    ReceiptRow("বিবরণ", "${receipt.feeType} (${receipt.monthsBn})")
                    ReceiptRow("পেমেন্ট মাধ্যম", "${receipt.method.labelBn}${if (receipt.transactionId.isNotBlank()) " (${receipt.transactionId})" else ""}")
                    HorizontalDivider()
                    ReceiptRow("মোট ফি", "৳ ${receipt.totalFee.toBn()}")
                    if (receipt.waiverAmount > 0) ReceiptRow("ছাড়", "৳ ${receipt.waiverAmount.toBn()}")
                    ReceiptRow("জমা নেওয়া হয়েছে", "৳ ${receipt.paidAmount.toBn()}", highlight = true)
                    ReceiptRow("অবশিষ্ট বকেয়া", "৳ ${receipt.remainingDue.toBn()}")
                    ReceiptRow("আদায়কারী", receipt.receiverName)
                }
            }
            DocumentActionButtons(
                onPreview = onPreview,
                onPdfDownload = onExportPdf,
                onPrint = onPrint
            )
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFF4B5563))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) EmeraldPrimary else Color(0xFF111827)
        )
    }
}
