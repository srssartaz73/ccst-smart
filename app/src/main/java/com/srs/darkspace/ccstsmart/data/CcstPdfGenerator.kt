package com.srs.darkspace.ccstsmart.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.srs.darkspace.ccstsmart.R
import java.io.File
import java.io.FileOutputStream

object CcstPdfGenerator {

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return listOf("")
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = w
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    private fun drawHeader(ctx: Context, canvas: Canvas, docTitle: String): Int {
        val w = 595f
        canvas.drawRect(0f, 0f, w, 122f, Paint().apply { color = Color.parseColor("#071A52") })
        canvas.drawRect(0f, 122f, w, 128f, Paint().apply { color = Color.parseColor("#E5B800") })

        // Draw crisp anti-aliased circular crest logo with subtle gold ring
        val logoCx = 72f
        val logoCy = 61f
        val logoR = 39f
        canvas.drawCircle(logoCx, logoCy, logoR + 2.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5B800") })
        canvas.drawCircle(logoCx, logoCy, logoR + 0.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        try {
            val opts = BitmapFactory.Options().apply { inScaled = false }
            val raw = BitmapFactory.decodeResource(ctx.resources, R.drawable.ccst_logo, opts)
            if (raw != null) {
                val clipPath = Path().apply { addCircle(logoCx, logoCy, logoR, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(clipPath)
                val dest = RectF(logoCx - logoR, logoCy - logoR, logoCx + logoR, logoCy + logoR)
                val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(raw, null, dest, bmpPaint)
                canvas.restore()
            }
        } catch (_: Exception) {}

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            letterSpacing = 0.03f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFF3B0")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText(SchoolConstants.SCHOOL_NAME, 128f, 44f, titlePaint)
        canvas.drawText(SchoolConstants.SCHOOL_TAGLINE, 128f, 64f, subPaint)
        canvas.drawText("Office: ${SchoolConstants.SCHOOL_PHONE}", 128f, 82f, phonePaint)

        // Gold doc badge pill
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#071A52")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.05f
        }
        val bw = badgePaint.measureText(docTitle) + 22f
        val brect = RectF(128f, 92f, 128f + bw, 110f)
        canvas.drawRoundRect(brect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F6D93B") })
        canvas.drawText(docTitle, 139f, 104.5f, badgePaint)

        return 162
    }

    private fun drawFooter(canvas: Canvas) {
        canvas.drawLine(34f, 794f, 561f, 794f, Paint().apply { color = Color.parseColor("#CBD5E1"); strokeWidth = 1f })
        val fPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Generated via CCST Smart App  ·  ${CcstRepository.todayStr()}", 34f, 813f, fPaint)
        val brand = "srs.darkspace"
        canvas.drawText(brand, 561f - fPaint.measureText(brand), 813f, fPaint)
    }

    private fun sharePdf(ctx: Context, doc: PdfDocument, fileName: String) {
        try {
            val dir = File(ctx.cacheDir, "pdfs").apply { mkdirs() }
            val file = File(dir, fileName)
            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "Share / Save PDF"))
        } catch (e: Exception) {
            doc.close()
            Toast.makeText(ctx, "PDF export failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportReceiptPdf(
        ctx: Context,
        title: String,
        subtitle: String,
        rows: List<Pair<String, String>>,
        totalLabel: String,
        totalValue: String
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        var y = drawHeader(ctx, c, "OFFICIAL DOCUMENT")
        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#071A52")
            textSize = 16.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText(title, 36f, y.toFloat(), hPaint); y += 20
        c.drawText(subtitle, 36f, y.toFloat(), sPaint); y += 26

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val divPaint = Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.8f }

        // Pre-wrap values so ZERO text ever overflows the right border!
        val wrappedRows = rows.map { (k, v) -> k to wrapText(v, valPaint, 290f) }
        val cardHeight = wrappedRows.sumOf { (_, lines) -> (lines.size * 18 + 20) }.toFloat() + 14f

        val cardRect = RectF(34f, y.toFloat(), 561f, y + cardHeight)
        c.drawRoundRect(cardRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })
        c.drawRoundRect(cardRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 1f })

        var ry = y + 26f
        wrappedRows.forEachIndexed { idx, (k, vLines) ->
            c.drawText(k, 54f, ry, labelPaint)
            vLines.forEachIndexed { li, line ->
                c.drawText(line, 240f, ry + li * 17f, valPaint)
            }
            val blockEnd = ry + (vLines.size - 1) * 17f + 16f
            if (idx < wrappedRows.lastIndex) {
                c.drawLine(54f, blockEnd, 541f, blockEnd, divPaint)
            }
            ry = blockEnd + 22f
        }

        val totalY = y + cardHeight + 28f
        val totalRect = RectF(34f, totalY, 561f, totalY + 54f)
        c.drawRoundRect(totalRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#071A52") })
        c.drawText(
            totalLabel, 54f, totalY + 33f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF3B0"); textSize = 13f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); letterSpacing = 0.04f }
        )
        val tvPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 17f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText(totalValue, 541f - tvPaint.measureText(totalValue), totalY + 34f, tvPaint)

        // Signature line
        c.drawLine(355f, 720f, 550f, 720f, Paint().apply { color = Color.parseColor("#94A3B8"); strokeWidth = 1f })
        val signPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); textSize = 10.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText("Authorized Signature (Head Sir / Office)", 352f, 738f, signPaint)

        drawFooter(c)
        doc.finishPage(page)
        sharePdf(ctx, doc, "CCST_Document_${System.currentTimeMillis()}.pdf")
    }

    fun exportReportCardPdf(
        ctx: Context,
        student: StudentEntry,
        marks: Map<String, Int>,
        maxPerSubject: Int = 100
    ) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val c = page.canvas

        var y = drawHeader(ctx, c, "PROGRESS REPORT CARD")
        val hPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#071A52"); textSize = 14.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        val infoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#334155"); textSize = 11.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL) }

        c.drawText("Student: ${student.name}   |   Class: ${student.className}   |   Roll: ${student.rollNo}", 36f, y.toFloat(), hPaint); y += 20
        c.drawText("Guardian: ${student.guardianName}   |   Phone: ${student.phone}", 36f, y.toFloat(), infoPaint); y += 28

        c.drawRoundRect(RectF(34f, y.toFloat(), 561f, y + 32f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#102A71") })
        val th = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 11.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
        c.drawText("Subject", 54f, y + 20f, th)
        c.drawText("Full Marks", 275f, y + 20f, th)
        c.drawText("Obtained", 390f, y + 20f, th)
        c.drawText("Status", 492f, y + 20f, th)
        y += 34

        var totalObt = 0
        val totalMax = marks.size * maxPerSubject
        marks.entries.forEachIndexed { idx, (sub, obt) ->
            totalObt += obt
            val bg = if (idx % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            c.drawRect(34f, y.toFloat(), 561f, y + 32f, Paint().apply { color = bg })
            c.drawText(sub, 54f, y + 20f, infoPaint)
            c.drawText("$maxPerSubject", 292f, y + 20f, infoPaint)
            c.drawText("$obt", 408f, y + 20f, hPaint)
            val pass = obt >= 33
            c.drawText(
                if (pass) "PASS" else "FAIL",
                492f, y + 20f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (pass) Color.parseColor("#0E9F6E") else Color.parseColor("#DC2626"); textSize = 11f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
            )
            y += 32
        }

        val pct = if (totalMax > 0) (totalObt * 100.0 / totalMax) else 0.0
        val grade = when {
            pct >= 85 -> "A+"
            pct >= 70 -> "A"
            pct >= 55 -> "B"
            pct >= 40 -> "C"
            else -> "D"
        }
        y += 28
        val sumRect = RectF(34f, y.toFloat(), 561f, y + 62f)
        c.drawRoundRect(sumRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFF8DB") })
        c.drawRoundRect(sumRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E5B800"); style = Paint.Style.STROKE; strokeWidth = 1.5f })
        c.drawText("Total: $totalObt / $totalMax   ·   Percentage: ${"%.1f".format(pct)}%   ·   Grade: $grade", 56f, y + 37f, hPaint)

        c.drawLine(40f, 720f, 190f, 720f, Paint().apply { color = Color.parseColor("#94A3B8"); strokeWidth = 1f })
        c.drawText("Class Teacher", 72f, 738f, infoPaint)
        c.drawLine(390f, 720f, 550f, 720f, Paint().apply { color = Color.parseColor("#94A3B8"); strokeWidth = 1f })
        c.drawText("Principal / Head Sir", 412f, 738f, infoPaint)

        drawFooter(c)
        doc.finishPage(page)
        sharePdf(ctx, doc, "CCST_Report_${student.name.replace(" ", "_")}.pdf")
    }
}
