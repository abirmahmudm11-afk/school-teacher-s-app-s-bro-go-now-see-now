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
    fun dialNumber(context: Context, phone: String) {
        val clean = phone
            .replace('০', '0').replace('১', '1').replace('২', '2')
            .replace('৩', '3').replace('৪', '4').replace('৫', '5')
            .replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
            .filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sendSmsApp(context: Context, phone: String, message: String) {
        val clean = phone
            .replace('০', '0').replace('১', '1').replace('২', '2')
            .replace('৩', '3').replace('৪', '4').replace('৫', '5')
            .replace('৬', '6').replace('৭', '7').replace('৮', '8').replace('৯', '9')
            .filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", message)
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

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 20f
        }
        val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = Color.parseColor("#D6F2E7")
            textSize = 12f
        }
        canvas.drawText(school.nameBn, 44f, 64f, titlePaint)
        canvas.drawText("${school.addressBn}  •  EIIN: ${school.eiin}  •  ফোন: ${school.phone}", 44f, 88f, subHeaderPaint)
        canvas.drawText("${doc.title} (${doc.badge})", 44f, 108f, subHeaderPaint.apply { color = Color.parseColor("#FDE68A") })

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

    fun generatePdfAndShare(
        context: Context,
        school: SchoolProfile,
        doc: DocumentPreviewData
    ): Result<File> = runCatching {
        val docsDir = File(context.cacheDir, "docs").apply { mkdirs() }
        val safeName = doc.filePrefix.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(docsDir, "${safeName}_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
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
