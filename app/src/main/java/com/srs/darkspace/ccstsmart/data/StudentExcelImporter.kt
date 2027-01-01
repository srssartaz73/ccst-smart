package com.srs.darkspace.ccstsmart.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ExcelImportPreview(
    val students: List<StudentEntry>,
    val tabNames: List<String>,
    val matchedPhotos: Int,
    val totalZipPhotos: Int
)

object StudentExcelImporter {

    private fun normalizeClassName(raw: String): String {
        val u = raw.trim().uppercase()
        return when {
            u.contains("NURS") -> "Nursery"
            u == "LKG" || u.contains("LOWER") -> "LKG"
            u == "UKG" || u.contains("UPPER") -> "UKG"
            u == "ONE" || u == "1" || u == "1ST" || u == "CLASS 1" || u == "I" -> "Class 1"
            u == "TWO" || u == "2" || u == "2ND" || u == "CLASS 2" || u == "II" -> "Class 2"
            u == "THREE" || u == "3" || u == "3RD" || u == "CLASS 3" || u == "III" -> "Class 3"
            u == "FOUR" || u == "4" || u == "4TH" || u == "CLASS 4" || u == "IV" -> "Class 4"
            u == "FIVE" || u == "5" || u == "5TH" || u == "CLASS 5" || u == "V" -> "Class 5"
            u == "SIX" || u == "6" || u == "6TH" || u == "CLASS 6" || u == "VI" -> "Class 6"
            u == "SEVEN" || u == "7" || u == "7TH" || u == "CLASS 7" || u == "VII" -> "Class 7"
            u == "EIGHT" || u == "8" || u == "8TH" || u == "CLASS 8" || u == "VIII" -> "Class 8"
            else -> raw.trim().ifBlank { "Class 1" }
        }
    }

    private fun colLettersToIndex(cellRef: String): Int {
        var idx = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') idx = idx * 26 + (ch - 'A' + 1)
            else if (ch in 'a'..'z') idx = idx * 26 + (ch - 'a' + 1)
            else break
        }
        return (idx - 1).coerceAtLeast(0)
    }

    fun extractPhotoZip(ctx: Context, zipUri: Uri): Map<String, String> {
        val outDir = File(ctx.filesDir, "student_photos").apply { mkdirs() }
        val map = mutableMapOf<String, String>()
        ctx.contentResolver.openInputStream(zipUri)?.use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val baseName = File(entry.name).name
                        val lower = baseName.lowercase()
                        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) {
                            val stem = baseName.substringBeforeLast(".").trim().lowercase()
                            val safeName = baseName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                            val dest = File(outDir, safeName)
                            FileOutputStream(dest).use { fos -> zis.copyTo(fos) }
                            map[stem] = dest.absolutePath
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return map
    }

    fun parseXlsxAndMatchPhotos(
        ctx: Context,
        xlsxUri: Uri,
        photoMap: Map<String, String>,
        classFeeLookup: Map<String, Int>
    ): ExcelImportPreview {
        val zipEntries = mutableMapOf<String, ByteArray>()
        ctx.contentResolver.openInputStream(xlsxUri)?.use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val name = entry.name.trimStart('/')
                        if (name == "xl/sharedStrings.xml" || name == "xl/workbook.xml" ||
                            name == "xl/_rels/workbook.xml.rels" || name.startsWith("xl/worksheets/sheet")
                        ) {
                            zipEntries[name] = zis.readBytes()
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        val sharedStrings = zipEntries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val rels = zipEntries["xl/_rels/workbook.xml.rels"]?.let { parseWorkbookRels(it) } ?: emptyMap()
        val sheets = zipEntries["xl/workbook.xml"]?.let { parseSheetNames(it, rels) } ?: emptyList()

        val imported = mutableListOf<StudentEntry>()
        val usedTabs = mutableListOf<String>()
        var matchedPhotos = 0
        val today = CcstRepository.todayIso()

        for ((sheetTitle, sheetPath) in sheets) {
            val bytes = zipEntries[sheetPath] ?: continue
            val rows = parseWorksheetRows(bytes, sharedStrings)
            if (rows.size < 2) continue

            // Find header row (first row containing "name" or "student")
            val headerIdx = rows.indexOfFirst { row ->
                row.any { cell ->
                    val lc = cell.lowercase()
                    lc.contains("student name") || lc == "name" || lc.contains("roll")
                }
            }
            if (headerIdx < 0) continue

            val header = rows[headerIdx].map { it.trim().lowercase() }
            fun findCol(vararg keys: String): Int =
                header.indexOfFirst { h -> keys.any { k -> h.contains(k) } }

            val colName = findCol("student name", "name")
            val colClass = findCol("class")
            val colRoll = findCol("roll")
            val colPhone = findCol("mobile", "phone", "contact")
            val colDob = findCol("date of birth", "dob", "birth")
            val colFather = findCol("father", "guardian")
            val colAddr = findCol("address")
            val colImg = findCol("image", "photo")
            if (colName < 0) continue

            var tabCount = 0
            for (rIdx in (headerIdx + 1) until rows.size) {
                val r = rows[rIdx]
                val name = r.getOrNull(colName)?.trim().orEmpty()
                if (name.isBlank() || name.equals("student name", ignoreCase = true)) continue

                val clsRaw = if (colClass >= 0) r.getOrNull(colClass)?.trim().orEmpty() else ""
                val finalClass = normalizeClassName(clsRaw.ifBlank { sheetTitle })
                val roll = if (colRoll >= 0) r.getOrNull(colRoll)?.trim().orEmpty() else (tabCount + 1).toString()
                val phone = if (colPhone >= 0) r.getOrNull(colPhone)?.filter { it.isDigit() }?.takeLast(10).orEmpty() else ""
                val dob = if (colDob >= 0) r.getOrNull(colDob)?.trim().orEmpty() else ""
                val father = if (colFather >= 0) r.getOrNull(colFather)?.trim().orEmpty() else "Guardian"
                val addr = if (colAddr >= 0) r.getOrNull(colAddr)?.trim().orEmpty() else ""
                val imgCode = if (colImg >= 0) r.getOrNull(colImg)?.trim().orEmpty() else ""

                val stemKey = imgCode.substringBeforeLast(".").trim().lowercase()
                val photoPath = if (stemKey.isNotBlank()) photoMap[stemKey].orEmpty() else ""
                if (photoPath.isNotBlank()) matchedPhotos += 1

                val feeDue = classFeeLookup[finalClass] ?: 6000
                val admNo = "AS-2026-${finalClass.take(2).uppercase()}-${roll.ifBlank { (tabCount + 1).toString() }}"

                imported.add(
                    StudentEntry(
                        id = "imp_${finalClass}_${roll}_${name.hashCode()}",
                        rollNo = roll,
                        name = name,
                        className = finalClass,
                        guardianName = father.ifBlank { "Guardian" },
                        phone = phone,
                        feePaid = 0,
                        feeDue = feeDue,
                        dressStatus = "Pending",
                        bookStatus = "Pending",
                        photoCode = imgCode,
                        dob = dob,
                        address = addr,
                        section = "A",
                        admissionNo = admNo,
                        admissionDate = today,
                        photoPath = photoPath
                    )
                )
                tabCount += 1
            }
            if (tabCount > 0) usedTabs.add("$sheetTitle ($tabCount)")
        }

        return ExcelImportPreview(
            students = imported,
            tabNames = usedTabs,
            matchedPhotos = matchedPhotos,
            totalZipPhotos = photoMap.size
        )
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var ev = parser.eventType
        var inSi = false
        var inT = false
        val sb = StringBuilder()
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> { inSi = true; sb.setLength(0) }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> if (inT) sb.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> { list.add(sb.toString()); inSi = false }
                    }
                }
            }
            ev = parser.next()
        }
        return list
    }

    private fun parseWorkbookRels(bytes: ByteArray): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")?.trimStart('/')
                if (id != null && target != null) {
                    map[id] = if (target.startsWith("xl/")) target else "xl/$target"
                }
            }
            ev = parser.next()
        }
        return map
    }

    private fun parseSheetNames(bytes: ByteArray, rels: Map<String, String>): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name")
                val rId = parser.getAttributeValue("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                    ?: parser.getAttributeValue(null, "r:id")
                val path = rId?.let { rels[it] }
                if (!name.isNullOrBlank() && path != null) list.add(name to path)
            }
            ev = parser.next()
        }
        return list
    }

    private fun parseWorksheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var ev = parser.eventType
        var currentRow: MutableMap<Int, String>? = null
        var currentCol = 0
        var cellType = ""
        var inV = false
        var inInlineT = false
        val sb = StringBuilder()

        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableMapOf()
                    "c" -> {
                        val ref = parser.getAttributeValue(null, "r") ?: ""
                        currentCol = if (ref.isNotEmpty()) colLettersToIndex(ref) else (currentRow?.size ?: 0)
                        cellType = parser.getAttributeValue(null, "t") ?: ""
                        sb.setLength(0)
                    }
                    "v" -> inV = true
                    "t" -> if (cellType == "inlineStr") inInlineT = true
                }
                XmlPullParser.TEXT -> if (inV || inInlineT) sb.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inV = false
                    "t" -> inInlineT = false
                    "c" -> {
                        val raw = sb.toString()
                        val value = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: ""
                        } else raw
                        currentRow?.put(currentCol, value)
                    }
                    "row" -> {
                        val rowMap = currentRow
                        if (rowMap != null && rowMap.isNotEmpty()) {
                            val maxCol = rowMap.keys.maxOrNull() ?: 0
                            rows.add((0..maxCol).map { rowMap[it] ?: "" })
                        }
                        currentRow = null
                    }
                }
            }
            ev = parser.next()
        }
        return rows
    }
}
