package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun FeeManagementScreen(
    state: SchoolUiState,
    onRecordPayment: (
        studentId: String,
        monthsBn: String,
        feeType: String,
        totalFee: Int,
        paidAmount: Int,
        method: PaymentMethod,
        remarks: String
    ) -> FeeReceipt?,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    onUpdateClassFee: (String, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var lookupId by remember { mutableStateOf(state.students.getOrNull(1)?.id ?: "SHK-2026-002") }
    var selectedMonths by remember { mutableStateOf(setOf("নভেম্বর")) }
    var selectedFeeType by remember { mutableStateOf("মাসিক বেতন") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var paidAmountText by remember { mutableStateOf("300") }
    var remarks by remember { mutableStateOf("") }
    var previewReceipt by remember { mutableStateOf<FeeReceipt?>(null) }

    val selectedStudent = remember(state.students, lookupId) {
        state.students.find { it.id.equals(lookupId.trim(), ignoreCase = true) } ?: state.students.firstOrNull()
    }

    val baseFeePerMonth = state.monthlyFeePerClass[selectedStudent?.className] ?: selectedStudent?.monthlyFee ?: 500
    val calculatedTotal = when (selectedFeeType) {
        "মাসিক বেতন" -> baseFeePerMonth * selectedMonths.size.coerceAtLeast(1)
        "পরীক্ষার ফি" -> 400
        "ভর্তি ফি" -> 2500
        else -> 300
    }
    val enteredPaid = paidAmountText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val remaining = (calculatedTotal - enteredPaid).coerceAtLeast(0)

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
                            Text("১. শিক্ষার্থী আইডি খুঁজুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = lookupId,
                                onValueChange = { lookupId = it },
                                label = { Text("শিক্ষার্থী আইডি (SHK-2026-002)") },
                                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("fee_student_id_input")
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.students.take(6).forEach { s ->
                                    FilterChip(selected = selectedStudent?.id == s.id, onClick = { lookupId = s.id }, label = { Text("${s.nameBn} (${s.roll.toBn()})") })
                                }
                            }
                            if (selectedStudent != null) {
                                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(selectedStudent.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${selectedStudent.className} (${selectedStudent.section}) • রোল: ${selectedStudent.roll.toBn()}", style = MaterialTheme.typography.bodySmall)
                                            Text("পূর্বের বকেয়া: ৳${selectedStudent.totalDue.toBn()}", style = MaterialTheme.typography.labelMedium, color = if (selectedStudent.totalDue > 0) StatusAbsentRed else StatusPresentGreen)
                                        }
                                        FeeStatusPill(status = selectedStudent.feeStatus)
                                    }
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
                            Text("২. ফি ও একাধিক মাস নির্বাচন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("মাসিক বেতন", "পরীক্ষার ফি", "ভর্তি ফি", "অন্যান্য ফি").forEach { ft ->
                                    FilterChip(selected = selectedFeeType == ft, onClick = { selectedFeeType = ft }, label = { Text(ft) })
                                }
                            }
                            if (selectedFeeType == "মাসিক বেতন") {
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("অক্টোবর", "নভেম্বর", "ডিসেম্বর").forEach { m ->
                                        val isSel = m in selectedMonths
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { selectedMonths = if (isSel && selectedMonths.size > 1) selectedMonths - m else selectedMonths + m },
                                            label = { Text(m) }
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = paidAmountText,
                                onValueChange = { paidAmountText = it.filter(Char::isDigit) },
                                label = { Text("জমা নেওয়া টাকার পরিমাণ (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("fee_amount_input")
                            )
                            Surface(color = if (remaining > 0) StatusLateBg else StatusPresentBg, shape = RoundedCornerShape(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("মোট প্রদেয়: ৳${calculatedTotal.toBn()}", style = MaterialTheme.typography.bodySmall)
                                        Text("আদায়: ৳${enteredPaid.toBn()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            if (remaining > 0) "অবস্থা: আংশিক" else "অবস্থা: পরিশোধিত",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remaining > 0) StatusLateAmber else StatusPresentGreen
                                        )
                                        Text("বকেয়া থাকবে: ৳${remaining.toBn()}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentMethod.entries.forEach { method ->
                                    FilterChip(selected = selectedMethod == method, onClick = { selectedMethod = method }, label = { Text(method.labelBn) })
                                }
                            }
                            OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("মন্তব্য (ঐচ্ছিক)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    if (selectedStudent != null && enteredPaid > 0) {
                                        previewReceipt = onRecordPayment(
                                            selectedStudent.id,
                                            selectedMonths.joinToString(", ") + " ২০২৬",
                                            selectedFeeType,
                                            calculatedTotal,
                                            enteredPaid,
                                            selectedMethod,
                                            remarks
                                        )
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
                    val dueStudents = state.students.filter { it.totalDue > 0 }
                    PrecisionStatCell(
                        title = "মোট বকেয়া শিক্ষার্থী (${dueStudents.size.toBn()} জন)",
                        value = "৳ ${dueStudents.sumOf { it.totalDue }.toBn()}",
                        badge = "বকেয়া",
                        icon = Icons.Rounded.WarningAmber,
                        accentColor = StatusAbsentRed
                    )
                    dueStudents.forEach { s ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${s.nameBn} (${s.id})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${s.className} (${s.section}) • ${s.guardianMobile}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("৳ ${s.totalDue.toBn()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusAbsentRed)
                                        TextButton(onClick = { lookupId = s.id; paidAmountText = s.totalDue.toString(); selectedTab = 0 }) { Text("আদায় করুন") }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val cashTotal = state.receipts.filter { it.method == PaymentMethod.CASH }.sumOf { it.paidAmount }
                    val bkashTotal = state.receipts.filter { it.method == PaymentMethod.BKASH }.sumOf { it.paidAmount }
                    val nagadTotal = state.receipts.filter { it.method == PaymentMethod.NAGAD }.sumOf { it.paidAmount }
                    val grandTotal = cashTotal + bkashTotal + nagadTotal

                    Surface(shape = RoundedCornerShape(20.dp), color = EmeraldPrimaryContainer) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("দৈনিক ও মোট আদায় সারসংক্ষেপ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnEmeraldPrimaryContainer)
                            Text("৳ ${grandTotal.toBn()} (${state.receipts.size.toBn()}টি রসিদ)", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            Text("নগদ: ৳${cashTotal.toBn()} • বিকাশ: ৳${bkashTotal.toBn()} • নগদ অ্যাপ: ৳${nagadTotal.toBn()}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    SectionHeader(title = "রসিদের তালিকা (Room-এ সংরক্ষিত)")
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
                                    Text("${rec.feeType} (${rec.monthsBn}) • ${rec.method.labelBn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("আদায়কারী: ${rec.receiverName} • ${rec.dateBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("৳ ${rec.paidAmount.toBn()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                    if (rec.remainingDue > 0) Text("বকেয়া: ৳${rec.remainingDue.toBn()}", style = MaterialTheme.typography.labelSmall, color = StatusLateAmber)
                                }
                            }
                        }
                    }
                }

                else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var editingFeeClass by remember { mutableStateOf<Pair<String, Int>?>(null) }
                    SectionHeader(title = "শ্রেণিভিত্তিক ফি কাঠামো (${state.schoolProfile.academicYear})")
                    state.monthlyFeePerClass.forEach { (clsName, monthlyFee) ->
                        Surface(
                            onClick = { editingFeeClass = clsName to monthlyFee },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(clsName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("ভর্তি ফি: ৳২৫০০ • পরীক্ষা ফি: ৳৪০০ (ট্যাপ করে পরিবর্তন)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(color = EmeraldPrimaryContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text("মাসিক: ৳ ${monthlyFee.toBn()}", style = MaterialTheme.typography.labelMedium, color = OnEmeraldPrimaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                    if (editingFeeClass != null) {
                        var feeInput by remember(editingFeeClass) { mutableStateOf(editingFeeClass!!.second.toString()) }
                        AlertDialog(
                            onDismissRequest = { editingFeeClass = null },
                            title = { Text("${editingFeeClass!!.first} মাসিক বেতন") },
                            text = {
                                OutlinedTextField(
                                    value = feeInput,
                                    onValueChange = { feeInput = it.filter(Char::isDigit) },
                                    label = { Text("মাসিক বেতন (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                            },
                            confirmButton = {
                                Button(onClick = {
                                    onUpdateClassFee(editingFeeClass!!.first, feeInput.toIntOrNull() ?: editingFeeClass!!.second)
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
            lines = listOf(
                "শিক্ষার্থী" to "${rec.studentName} (${rec.studentId})",
                "শ্রেণি ও রোল" to "${rec.className} • রোল ${rec.roll.toBn()}",
                "ফি-এর বিবরণ" to "${rec.feeType} (${rec.monthsBn})",
                "পেমেন্ট মাধ্যম" to rec.method.labelBn,
                "মোট ফি" to "৳ ${rec.totalFee.toBn()}",
                "জমা নেওয়া হয়েছে" to "৳ ${rec.paidAmount.toBn()}",
                "অবশিষ্ট বকেয়া" to "৳ ${rec.remainingDue.toBn()}",
                "আদায়কারী" to rec.receiverName
            ),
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
                        Image(painter = painterResource(id = R.drawable.img_school_crest), contentDescription = null, modifier = Modifier.size(38.dp).clip(CircleShape))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(school.nameBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                            Text("রসিদ নং: ${receipt.receiptNo} • ${receipt.dateBn}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                        }
                    }
                    HorizontalDivider()
                    ReceiptRow("শিক্ষার্থী", "${receipt.studentName} (${receipt.studentId})")
                    ReceiptRow("শ্রেণি ও রোল", "${receipt.className} • রোল: ${receipt.roll.toBn()}")
                    ReceiptRow("বিবরণ", "${receipt.feeType} (${receipt.monthsBn})")
                    ReceiptRow("পেমেন্ট মাধ্যম", receipt.method.labelBn)
                    HorizontalDivider()
                    ReceiptRow("মোট ফি", "৳ ${receipt.totalFee.toBn()}")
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
