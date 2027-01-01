package com.srs.darkspace.ccstsmart.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HomeworkBulkParser {

    private val classWordMap = mapOf(
        "NURSERY" to "Nursery",
        "NURS" to "Nursery",
        "LKG" to "LKG",
        "L.K.G" to "LKG",
        "UKG" to "UKG",
        "U.K.G" to "UKG",
        "ONE" to "Class 1", "1" to "Class 1", "1ST" to "Class 1", "I" to "Class 1",
        "TWO" to "Class 2", "2" to "Class 2", "2ND" to "Class 2", "II" to "Class 2",
        "THREE" to "Class 3", "3" to "Class 3", "3RD" to "Class 3", "III" to "Class 3",
        "FOUR" to "Class 4", "4" to "Class 4", "4TH" to "Class 4", "IV" to "Class 4",
        "FIVE" to "Class 5", "5" to "Class 5", "5TH" to "Class 5", "V" to "Class 5",
        "SIX" to "Class 6", "6" to "Class 6", "6TH" to "Class 6", "VI" to "Class 6",
        "SEVEN" to "Class 7", "7" to "Class 7", "7TH" to "Class 7", "VII" to "Class 7",
        "EIGHT" to "Class 8", "8" to "Class 8", "8TH" to "Class 8", "VIII" to "Class 8"
    )

    private val monthMap = mapOf(
        "jan" to "01", "january" to "01",
        "feb" to "02", "february" to "02",
        "mar" to "03", "march" to "03",
        "apr" to "04", "april" to "04",
        "may" to "05",
        "jun" to "06", "june" to "06",
        "jul" to "07", "july" to "07",
        "aug" to "08", "august" to "08",
        "sep" to "09", "sept" to "09", "september" to "09",
        "oct" to "10", "october" to "10",
        "nov" to "11", "november" to "11",
        "dec" to "12", "december" to "12"
    )

    private val dayRegex = Regex("(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)", RegexOption.IGNORE_CASE)
    private val dateRegex = Regex("(\\d{1,2})\\s+([A-Za-z]{3,9})\\s+(\\d{4})")
    private val classRegex = Regex("CLASS\\s*[:\\-]\\s*([A-Za-z0-9.]+)", RegexOption.IGNORE_CASE)

    private fun cleanLine(raw: String): String {
        return raw
            .replace("*", "")
            .replace("_", "")
            .trim()
    }

    private fun stripLeadingDecor(raw: String): String {
        var s = raw.trim()
        // Strip leading emojis, symbols, bullets, box-drawing characters
        while (s.isNotEmpty() && !s[0].isLetterOrDigit()) {
            s = s.substring(1).trimStart()
        }
        return s.trim()
    }

    private fun isDividerOrHeader(raw: String): Boolean {
        val c = cleanLine(raw)
        if (c.isBlank()) return true
        if (c.contains("━") || c.contains("╭") || c.contains("╰") || c.contains("═") || c.contains("───")) return true
        val low = c.lowercase(Locale.getDefault())
        if (low.contains("children convent") || low.contains("𝐜𝐡𝐢𝐥𝐝𝐫𝐞𝐧")) return true
        if (low.contains("term exam preparation")) return true
        return false
    }

    fun parseWhatsAppFormat(rawText: String, fallbackClass: String = "Class 4"): DailyHomeworkCard? {
        val lines = rawText.lines()
        if (lines.all { it.isBlank() }) return null

        var detectedClass = fallbackClass
        var dateIso = CcstRepository.todayIso()
        var displayDate = CcstRepository.todayStr()
        var dayName = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())
        var thought = ""
        var tip = ""
        val subjects = mutableListOf<HomeworkSubjectItem>()
        var readingTip = false

        for (rawLine in lines) {
            val cleaned = cleanLine(rawLine)
            if (isDividerOrHeader(rawLine)) {
                readingTip = false
                continue
            }

            val stripped = stripLeadingDecor(cleaned)
            val low = stripped.lowercase(Locale.getDefault())

            // Detect Class line
            val cm = classRegex.find(stripped)
            if (cm != null) {
                readingTip = false
                val token = cm.groupValues[1].uppercase(Locale.getDefault()).trimEnd('.')
                detectedClass = classWordMap[token] ?: "Class $token"
                continue
            }

            // Detect Date line
            if (low.startsWith("date") || dateRegex.containsMatchIn(stripped)) {
                val dm = dateRegex.find(stripped)
                if (dm != null) {
                    val dNum = dm.groupValues[1].padStart(2, '0')
                    val mRaw = dm.groupValues[2]
                    val yNum = dm.groupValues[3]
                    val mNum = monthMap[mRaw.lowercase(Locale.getDefault())]
                    if (mNum != null) {
                        dateIso = "$yNum-$mNum-$dNum"
                        displayDate = "${dm.groupValues[1]} $mRaw $yNum"
                    }
                    dayRegex.find(stripped)?.let { dayName = it.value }
                    readingTip = false
                    continue
                }
            }

            // Detect Thought line
            if (low.startsWith("thought")) {
                readingTip = false
                thought = stripped.substringAfter(":", "").trim().trim('"').trim('“', '”')
                continue
            }

            // Detect Parenting Tip / Exam Reminder
            if (low.startsWith("parenting tip") || low.startsWith("exam reminder") || low.startsWith("note:") || low.startsWith("tip:")) {
                readingTip = true
                tip = stripped.substringAfter(":", "").trim()
                continue
            }

            // Continuation line of Tip
            if (readingTip) {
                tip = if (tip.isBlank()) stripped else "$tip $stripped"
                continue
            }

            // Subject: detail line
            if (stripped.contains(":")) {
                val sub = stripped.substringBefore(":").trim()
                val det = stripped.substringAfter(":").trim()
                if (sub.isNotBlank() && det.isNotBlank() && sub.length <= 18) {
                    subjects.add(HomeworkSubjectItem(sub, det))
                }
            }
        }

        if (subjects.isEmpty()) return null

        return DailyHomeworkCard(
            id = "hw_${detectedClass}_${dateIso}",
            className = detectedClass,
            dateIso = dateIso,
            displayDate = displayDate,
            dayName = dayName,
            thought = thought,
            tip = tip,
            items = subjects
        )
    }

    fun toShareableText(card: DailyHomeworkCard): String {
        val sb = StringBuilder()
        sb.appendLine("╭━━━━━━━━━━━━━━━━━━━━━━━━╮")
        sb.appendLine("  🌟 *CHILDREN CONVENT SCHOOL* 🌟")
        sb.appendLine("╰━━━━━━━━━━━━━━━━━━━━━━━━╯")
        sb.appendLine()
        sb.appendLine("📅 *Date:* ${card.displayDate} (${card.dayName})")
        if (card.thought.isNotBlank()) {
            sb.appendLine("💡 *Thought:* \"${card.thought}\"")
        }
        sb.appendLine()
        sb.appendLine("📌 *CLASS: ${card.className.uppercase(Locale.getDefault())} HOMEWORK*")
        sb.appendLine("━━━━━━━━━━━━━━━━━━━━━")
        card.items.forEach {
            sb.appendLine("🔸 *${it.subject}:* ${it.detail}")
        }
        if (card.tip.isNotBlank()) {
            sb.appendLine("━━━━━━━━━━━━━━━━━━━━━")
            sb.appendLine("🌟 *Note / Tip:* ${card.tip}")
        }
        return sb.toString().trim()
    }
}
