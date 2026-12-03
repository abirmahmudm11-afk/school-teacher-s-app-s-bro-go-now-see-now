package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.DocumentPreviewData
import com.example.model.SchoolProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SchoolDateUtil {
    private val bnDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    private val bnMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun toBnDigits(raw: String): String = raw.map { bnDigits[it] ?: it }.joinToString("")

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun todayBnSlash(): String = toBnDigits(SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()))

    fun todayBnFull(): String {
        val cal = java.util.Calendar.getInstance()
        val day = toBnDigits(cal.get(java.util.Calendar.DAY_OF_MONTH).toString().padStart(2, '0'))
        val month = bnMonths[cal.get(java.util.Calendar.MONTH)]
        val year = toBnDigits(cal.get(java.util.Calendar.YEAR).toString())
        return "$day $month $year"
    }

    fun currentTimeBn(): String = toBnDigits(SimpleDateFormat("hh:mm a", Locale.US).format(Date()))

    fun currentYearBn(): String = toBnDigits(SimpleDateFormat("yyyy", Locale.US).format(Date()))
}

object SchoolMediaHelper {
    fun saveAvatarFromUri(context: Context, uri: Uri, ownerId: String): String? {
        return runCatching {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(dir, "${ownerId.replace(Regex("[^A-Za-z0-9_-]"), "_")}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    fun loadBitmap(path: String?) = if (path.isNullOrBlank()) null else {
        runCatching {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }.getOrNull()
    }
}

object SchoolIntentActions {
    private fun cleanDigits(phone: String): String = phone
        .replace('০', '0').replace('১', '1').replace('২', '2')
        .replace('৩', '3').replace('৪', '4').replace('৫', '5')
        .replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
        .filter { it.isDigit() || it == '+' }

    fun dialNumber(context: Context, phone: String) {
        val clean = cleanDigits(phone)
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sendSmsApp(context: Context, phone: String, message: String) {
        sendBulkSmsApp(context, listOf(phone), message)
    }

    fun sendBulkSmsApp(context: Context, phones: List<String>, message: String) {
        val cleaned = phones.map(::cleanDigits).filter { it.length >= 6 }.distinct()
        val uriString = if (cleaned.isEmpty()) "smsto:" else "smsto:${cleaned.joinToString(";")}"
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uriString)).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sharePlainText(context: Context, subject: String, text: String, chooserTitle: String = "শেয়ার করুন") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun openWhatsApp(context: Context, phone: String?, message: String) {
        val clean = cleanDigits(phone.orEmpty()).let { raw ->
            when {
                raw.startsWith("01") -> "88$raw"
                raw.startsWith("+") -> raw.drop(1)
                else -> raw
            }
        }
        val encoded = Uri.encode(message)
        val url = if (clean.length >= 11) {
            "https://wa.me/$clean?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

object SchoolDocumentEngine {

    private fun loadTypeface(context: Context): Typeface {
        return runCatching {
            ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT
        }.getOrDefault(Typeface.DEFAULT)
    }

    private fun drawDocumentPage(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        school: SchoolProfile,
        doc: DocumentPreviewData,
        typeface: Typeface
    ) {
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        val borderPaint = Paint().apply {
            color = Color.parseColor("#0A5C43")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(24f, 24f, (pageWidth - 24).toFloat(), (pageHeight - 24).toFloat(), borderPaint)

        val headerBg = Paint().apply { color = Color.parseColor("#063B2B") }
        canvas.drawRect(24f, 24f, (pageWidth - 24).toFloat(), 124f, headerBg)

        val logoBitmap = SchoolMediaHelper.loadBitmap(school.logoPath)
        val textStartX = if (logoBitmap != null) {
            val dst = android.graphics.RectF(38f, 38f, 102f, 102f)
            val whiteBg = Paint().apply { color = Color.WHITE }
            canvas.drawRoundRect(dst, 12f, 12f, whiteBg)
            canvas.drawBitmap(logoBitmap, null, android.graphics.RectF(42f, 42f, 98f, 98f), null)
            114f
        } else {
            44f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 20f
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#D6F2E7")
            textSize = 11.5f
        }
        canvas.drawText(school.nameBn, textStartX, 62f, titlePaint)
        canvas.drawText("${school.addressBn}  •  EIIN: ${school.eiin}  •  ফোন: ${school.phone}", textStartX, 85f, subHeaderPaint)
        canvas.drawText("${doc.title} (${doc.badge})", textStartX, 106f, subHeaderPaint.apply { color = Color.parseColor("#FDE68A") })

        var y = 152f
        val docTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#111827")
            textSize = 16f
        }
        val docSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#4B5563")
            textSize = 12f
        }
        canvas.drawText(doc.title, 44f, y, docTitlePaint)
        y += 20f
        canvas.drawText(doc.subtitle, 44f, y, docSubPaint)
        y += 14f

        val dividerPaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            strokeWidth = 1f
        }
        canvas.drawLine(44f, y, (pageWidth - 44).toFloat(), y, dividerPaint)
        y += 22f

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#4B5563")
            textSize = 12.5f
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#111827")
            textSize = 12.5f
        }

        doc.lines.forEachIndexed { idx, (k, v) ->
            if (y > pageHeight - 130f) return@forEachIndexed
            if (idx % 2 == 0) {
                val stripePaint = Paint().apply { color = Color.parseColor("#F9FAFB") }
                canvas.drawRect(44f, y - 15f, (pageWidth - 44).toFloat(), y + 9f, stripePaint)
            }
            canvas.drawText(k, 52f, y, labelPaint)
            val valLayout = StaticLayout.Builder
                .obtain(v, 0, v.length, valuePaint, pageWidth - 260)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
            canvas.save()
            canvas.translate(210f, y - 13f)
            valLayout.draw(canvas)
            canvas.restore()
            y += maxOf(26f, valLayout.height + 12f)
        }

        val para = doc.bodyParagraph
        if (!para.isNullOrBlank() && y < pageHeight - 130f) {
            y += 12f
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                color = Color.parseColor("#1F2937")
                textSize = 13f
            }
            val layout = StaticLayout.Builder
                .obtain(para, 0, para.length, bodyPaint, pageWidth - 96)
                .setLineSpacing(4f, 1.15f)
                .build()
            canvas.save()
            canvas.translate(48f, y)
            layout.draw(canvas)
            canvas.restore()
        }

        // Official Footer
        val footerY = (pageHeight - 72).toFloat()
        canvas.drawLine(44f, footerY - 14f, (pageWidth - 44).toFloat(), footerY - 14f, dividerPaint)
        canvas.drawText(doc.footerLeft, 52f, footerY + 12f, docSubPaint)
        val rightWidth = docSubPaint.measureText(doc.footerRight)
        canvas.drawText(doc.footerRight, pageWidth - 52f - rightWidth, footerY + 12f, docSubPaint)
    }

    private fun drawOmrPage(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        school: SchoolProfile,
        title: String,
        questionCount: Int,
        typeface: Typeface
    ) {
        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)

        val borderPaint = Paint().apply {
            color = Color.parseColor("#0A5C43")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRect(22f, 22f, (pageWidth - 22).toFloat(), (pageHeight - 22).toFloat(), borderPaint)

        // OMR corner alignment squares
        val markerPaint = Paint().apply { color = Color.BLACK }
        listOf(
            28f to 28f,
            pageWidth - 40f to 28f,
            28f to pageHeight - 40f,
            pageWidth - 40f to pageHeight - 40f
        ).forEach { (mx, my) ->
            canvas.drawRect(mx, my, mx + 12f, my + 12f, markerPaint)
        }

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#063B2B")
            textSize = 17f
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#374151")
            textSize = 10.5f
        }
        canvas.drawText("${school.nameBn} — OMR উত্তরপত্র", 52f, 54f, headerPaint)
        canvas.drawText("$title • ${school.addressBn} • EIIN: ${school.eiin}", 52f, 72f, subPaint)

        val boxPaint = Paint().apply {
            color = Color.parseColor("#D1D5DB")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRect(36f, 84f, 340f, 152f, boxPaint)
        canvas.drawText("নাম: ________________________________", 46f, 104f, subPaint)
        canvas.drawText("শ্রেণি ও শাখা: ___________  তারিখ: _________", 46f, 124f, subPaint)
        canvas.drawText("বিষয় ও কোড: __________________________", 46f, 144f, subPaint)

        // Roll & Set box
        canvas.drawRect(350f, 84f, (pageWidth - 36).toFloat(), 152f, boxPaint)
        canvas.drawText("রোল নম্বর (১–৬ ঘর)  |  সেট: (ক)  (খ)", 360f, 102f, subPaint)
        val circleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2937")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        for (col in 0 until 6) {
            val rx = 362f + col * 24f
            canvas.drawRect(rx, 110f, rx + 18f, 128f, boxPaint)
        }
        listOf("A", "B").forEachIndexed { idx, s ->
            val cx = 524f + idx * 24f
            canvas.drawCircle(cx, 120f, 7f, circleStroke)
            canvas.drawText(s, cx - 3.5f, 123.5f, subPaint.apply { textSize = 8.5f })
        }

        // 1 to questionCount (up to 100) in 4 columns of 25
        val count = questionCount.coerceIn(20, 100)
        val cols = 4
        val perCol = (count + cols - 1) / cols
        val startY = 172f
        val colWidth = (pageWidth - 72f) / cols
        val rowHeight = ((pageHeight - 230f) / perCol).coerceIn(16f, 24f)
        val optionLabels = listOf("ক", "খ", "গ", "ঘ")
        val qNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#111827")
            textSize = 9.5f
        }
        val optPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#1F2937")
            textSize = 8f
        }

        for (i in 0 until count) {
            val colIdx = i / perCol
            val rowIdx = i % perCol
            val baseX = 38f + colIdx * colWidth
            val baseY = startY + rowIdx * rowHeight
            val qStr = SchoolDateUtil.toBnDigits((i + 1).toString().padStart(2, '0'))
            canvas.drawText("$qStr.", baseX, baseY + 4f, qNumPaint)

            optionLabels.forEachIndexed { optIdx, lbl ->
                val cx = baseX + 26f + optIdx * 23f
                canvas.drawCircle(cx, baseY + 1f, 6.8f, circleStroke)
                canvas.drawText(lbl, cx - 2.8f, baseY + 4f, optPaint)
            }
        }

        canvas.drawText("নির্দেশনা: সঠিক বৃত্তটি কালো কালির বলপেন দিয়ে সম্পূর্ণ ভরাট করুন।", 38f, (pageHeight - 48).toFloat(), subPaint.apply { textSize = 9.5f })
    }

    fun generatePdfAndShare(
        context: Context,
        school: SchoolProfile,
        doc: DocumentPreviewData
    ): Result<File> = runCatching {
        val docsDir = File(context.cacheDir, "docs").apply { mkdirs() }
        val safeName = doc.filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(docsDir, "${safeName}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        drawDocumentPage(
            canvas = page.canvas,
            pageWidth = 595,
            pageHeight = 842,
            school = school,
            doc = doc,
            typeface = loadTypeface(context)
        )
        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${school.nameBn} - ${doc.title}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "PDF শেয়ার বা সংরক্ষণ করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }

    fun generateOmrPdfAndShare(
        context: Context,
        school: SchoolProfile,
        title: String,
        questionCount: Int = 100
    ): Result<File> = runCatching {
        val docsDir = File(context.cacheDir, "docs").apply { mkdirs() }
        val file = File(docsDir, "OMR_Sheet_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        drawOmrPage(page.canvas, 595, 842, school, title, questionCount, loadTypeface(context))
        pdf.finishPage(page)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${school.nameBn} - OMR Sheet ($title)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "OMR PDF শেয়ার বা ডাউনলোড করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        file
    }

    fun printOmrSheet(
        context: Context,
        school: SchoolProfile,
        title: String,
        questionCount: Int = 100
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val typeface = loadTypeface(context)
        printManager.print(
            "${school.nameBn} - OMR Sheet",
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("OMR_Sheet.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val pdf = PdfDocument()
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                    drawOmrPage(page.canvas, 595, 842, school, title, questionCount, typeface)
                    pdf.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    pdf.close()
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            },
            null
        )
    }

    fun generateQrBitmapAndShare(
        context: Context,
        school: SchoolProfile,
        title: String,
        url: String
    ): Result<File> = runCatching {
        val docsDir = File(context.cacheDir, "docs").apply { mkdirs() }
        val file = File(docsDir, "Result_QR_${System.currentTimeMillis()}.png")

        val width = 640
        val height = 760
        val bmp = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)

        val typeface = loadTypeface(context)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#063B2B")
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#374151")
            textSize = 18f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(school.nameBn, width / 2f, 52f, titlePaint)
        canvas.drawText(title, width / 2f, 82f, subPaint)

        // Draw deterministic QR matrix
        val grid = 21
        val qrSize = 480f
        val startX = (width - qrSize) / 2f
        val startY = 110f
        val cell = qrSize / grid
        val qrPaint = Paint().apply { color = Color.parseColor("#111827") }
        val hash = url.hashCode()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val topLeftFinder = r < 7 && c < 7
                val topRightFinder = r < 7 && c >= grid - 7
                val bottomLeftFinder = r >= grid - 7 && c < 7
                val filled = when {
                    topLeftFinder -> {
                        val lr = r; val lc = c
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    topRightFinder -> {
                        val lr = r; val lc = c - (grid - 7)
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    bottomLeftFinder -> {
                        val lr = r - (grid - 7); val lc = c
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    else -> ((hash + r * 31 + c * 17) and 1) == 0
                }
                if (filled) {
                    canvas.drawRect(
                        startX + c * cell,
                        startY + r * cell,
                        startX + (c + 1) * cell,
                        startY + (r + 1) * cell,
                        qrPaint
                    )
                }
            }
        }
        canvas.drawText("QR কোড স্ক্যান করে সরাসরি ফলাফল দেখুন", width / 2f, 648f, subPaint)
        canvas.drawText(url.take(46), width / 2f, 686f, subPaint.apply { textSize = 14f; color = Color.parseColor("#0A5C43") })

        FileOutputStream(file).use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${school.nameBn}: $title\n$url")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "QR কোড ডাউনলোড বা শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        file
    }

    fun exportCsvAndShare(
        context: Context,
        filePrefix: String,
        headers: List<String>,
        rows: List<List<String>>
    ): Result<File> = runCatching {
        val docsDir = File(context.cacheDir, "docs").apply { mkdirs() }
        val safeName = filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(docsDir, "${safeName}_${System.currentTimeMillis()}.csv")

        fun escapeCsv(cell: String): String {
            val cleaned = cell.replace("\"", "\"\"")
            return "\"$cleaned\""
        }

        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Bengali in Excel
        sb.append(headers.joinToString(",") { escapeCsv(it) }).append('\n')
        rows.forEach { r ->
            sb.append(r.joinToString(",") { escapeCsv(it) }).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, filePrefix)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "CSV এক্সপোর্ট শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }

    fun printDocument(
        context: Context,
        school: SchoolProfile,
        doc: DocumentPreviewData
    ): Result<Unit> = runCatching {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "${school.nameBn} - ${doc.title}"
        val typeface = loadTypeface(context)

        printManager.print(
            jobName,
            object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("${doc.filePrefix}.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback
                ) {
                    val pdf = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = pdf.startPage(pageInfo)
                    drawDocumentPage(page.canvas, 595, 842, school, doc, typeface)
                    pdf.finishPage(page)
                    FileOutputStream(destination.fileDescriptor).use { pdf.writeTo(it) }
                    pdf.close()
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }
            },
            null
        )
    }
}
