package com.srs.darkspace.ccstsmart.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CcstRepository {
    private const val PREF_NAME = "ccst_smart_prefs_v2"
    private const val KEY_DATA = "school_data_json_v2"

    fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    fun todayStr(): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
    fun todayDay(): String = SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())

    fun load(context: Context): SchoolSnapshot {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DATA, null)
        if (raw.isNullOrBlank()) {
            val seeded = seedSampleData()
            save(context, seeded)
            return seeded
        }
        return try {
            decode(JSONObject(raw))
        } catch (_: Exception) {
            val seeded = seedSampleData()
            save(context, seeded)
            seeded
        }
    }

    fun save(context: Context, snapshot: SchoolSnapshot) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_DATA, encode(snapshot).toString()).apply()
    }

    fun upsertDailyCard(list: List<DailyHomeworkCard>, card: DailyHomeworkCard): List<DailyHomeworkCard> {
        val existing = list.indexOfFirst { it.className == card.className && it.dateIso == card.dateIso }
        return if (existing >= 0) {
            list.toMutableList().apply { set(existing, card) }
        } else {
            (listOf(card) + list).sortedByDescending { it.dateIso }
        }
    }

    fun dialNumber(context: Context, phone: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
        } catch (_: Exception) {
            Toast.makeText(context, "Dialer not available", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, phone: String, message: String = "") {
        try {
            val digits = phone.filter { it.isDigit() }
            val num = if (digits.length == 10) "91$digits" else digits
            val uri = Uri.parse("https://wa.me/$num?text=${Uri.encode(message)}")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(context, "WhatsApp not available", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareText(context: Context, text: String) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Share Homework Diary"))
        } catch (_: Exception) {
            Toast.makeText(context, "Share unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun seedSampleData(): SchoolSnapshot {
        val today = todayStr()
        val todayIso = todayIso()
        val todayDay = todayDay()
        return SchoolSnapshot(
            deptRecords = listOf(
                DeptRecord("d1", DeptType.ADMISSION, "New Admissions (Batch 2026)", "Nursery–Class 5", 18500, 1200, 4500, true, "12 confirmed, 4 follow-up pending", today),
                DeptRecord("d2", DeptType.FEES, "Monthly Tuition Collection", "All Classes", 46200, 0, 11800, true, "Dec month tuition ledger", today),
                DeptRecord("d3", DeptType.DRESS, "Winter Uniform Sets (24 sets)", "Nursery–Class 8", 16800, 11200, 2400, true, "6 sets remaining in stock", today),
                DeptRecord("d4", DeptType.BOOKS, "Term Books & Copies Bundle", "LKG–Class 6", 22400, 15900, 3100, true, "NCERT & school bundles", today),
                DeptRecord("d5", DeptType.EXAM, "3rd Term Exam Papers & Setup", "Nursery–Class 8", 6500, 3400, 0, true, "A4 back-to-back papers & duty chart", today)
            ),
            teachers = listOf(
                TeacherEntry("t1", "Sartaz Sir", "UKG Class Teacher · Computer, Science, Urdu", "UKG", "8825373713", 9000, 0, true, "Dec 2026"),
                TeacherEntry("t2", "Sample Teacher 2", "Math & Science", "Class 4", "9000000001", 8500, 500, false, "Dec 2026"),
                TeacherEntry("t3", "Sample Teacher 3", "English & Hindi", "Class 2", "9000000002", 7500, 0, true, "Dec 2026")
            ),
            students = listOf(
                StudentEntry("s1", "01", "Aarav Kumar", "UKG", "Rajesh Kumar", "9000000101", 1200, 400, "Issued", "Issued"),
                StudentEntry("s2", "02", "Amina Khatoon", "UKG", "Tariq Alam", "9000000102", 1600, 0, "Issued", "Pending"),
                StudentEntry("s3", "03", "Rohan Yadav", "Class 1", "Mahesh Yadav", "9000000103", 900, 600, "Pending", "Issued"),
                StudentEntry("s4", "04", "Zoya Parveen", "Class 4", "Imran Ali", "9000000104", 1800, 0, "Issued", "Issued"),
                StudentEntry("s5", "05", "Ankit Singh", "Class 3", "Suresh Singh", "9000000105", 1000, 500, "Issued", "Issued")
            ),
            dailyHomework = listOf(
                DailyHomeworkCard(
                    id = "hw_UKG_$todayIso",
                    className = "UKG",
                    dateIso = todayIso,
                    displayDate = today,
                    dayName = todayDay,
                    thought = "निरंतर मेहनत और अभ्यास ही सफलता की कुंजी है।",
                    tip = "ठंड बढ़ गई है! बच्चों को पूरे गर्म कपड़े पहनाकर भेजें व रोज़ Revision कराएँ।",
                    items = listOf(
                        HomeworkSubjectItem("Math", "Write counting 1 to 100 & revise tables 2 to 5."),
                        HomeworkSubjectItem("EVS", "Learn & write 10 Animals Name."),
                        HomeworkSubjectItem("Urdu", "Clean handwriting 1 page.")
                    )
                ),
                DailyHomeworkCard(
                    id = "hw_Class 1_2026-12-18",
                    className = "Class 1",
                    dateIso = "2026-12-18",
                    displayDate = "18 Dec 2026",
                    dayName = "Friday",
                    thought = "निरंतर मेहनत और अनुशासन ही बच्चों को परीक्षा में अव्वल बनाते हैं।",
                    tip = "ठंड बढ़ गई है! बच्चों को पूरे गर्म कपड़े (टोपी, मोज़ा, जूता, स्वेटर) पहनाकर भेजें व 3rd Term Exam का रिविज़न कराएँ।",
                    items = listOf(
                        HomeworkSubjectItem("Hindi", "वस्तुओं के नाम लिखें"),
                        HomeworkSubjectItem("English", "Use of (is, am, are)"),
                        HomeworkSubjectItem("Science", "Musical Instruments"),
                        HomeworkSubjectItem("Math", "Write the numbers name"),
                        HomeworkSubjectItem("Computer", "Question / Answer (10 times)"),
                        HomeworkSubjectItem("T.S", "Translation")
                    )
                ),
                DailyHomeworkCard(
                    id = "hw_Class 4_2026-11-23",
                    className = "Class 4",
                    dateIso = "2026-11-23",
                    displayDate = "23 November 2026",
                    dayName = "Monday",
                    thought = "नई शुरुआत के लिए आज से बेहतर कोई दिन नहीं होता।",
                    tip = "बच्चों के साथ रोज़ थोड़ा समय बिताएं और उनकी बातें ध्यान से सुनें—इससे उनमें आत्मविश्वास और सीखने की ललक बढ़ती है।",
                    items = listOf(
                        HomeworkSubjectItem("Hindi", "अध्याय 10 का पूरा बनाएँ"),
                        HomeworkSubjectItem("English", "Ch - 09 (W|R)"),
                        HomeworkSubjectItem("Science", "Ch - 10 Reading & difficult words write"),
                        HomeworkSubjectItem("S.S.T", "Test paper 1 & 2 write"),
                        HomeworkSubjectItem("Math", "Test paper 3 Solve"),
                        HomeworkSubjectItem("G.K", "Full forms & 20 Ministers Name"),
                        HomeworkSubjectItem("Urdu", "Ch - 03 Reading & (W|R)"),
                        HomeworkSubjectItem("T.S", "Ex - 153 (10 from each)")
                    )
                )
            ),
            notices = listOf(
                NoticeEntry("n1", "3rd Term Examination Reminder", "All students from Nursery to Class 8 must revise syllabus properly. Please ensure timely arrival.", today, "Exam"),
                NoticeEntry("n2", "Winter Uniform & Timing", "Students must come in proper winter dress/sweater. Mon–Fri: 7:00 AM–1:00 PM, Sat: 7:00–11:00 AM.", today, "General"),
                NoticeEntry("n3", "3rd Annual Function — 18 April", "Save the date! Children Convent School Tulsia celebrates Annual Function every year on 18 April.", "18 Apr 2027", "Event")
            ),
            leaves = listOf(
                LeaveRequest("l1", "Rohan Yadav", "Class 1", "Fever / doctor visit", "25 Dec 2026", "Pending")
            ),
            attendance = emptyMap()
        )
    }

    private fun encode(s: SchoolSnapshot): JSONObject = JSONObject().apply {
        put("deptRecords", JSONArray().apply {
            s.deptRecords.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("dept", d.dept.name); put("title", d.title)
                    put("className", d.className); put("income", d.income); put("expense", d.expense)
                    put("due", d.due); put("isPaid", d.isPaid); put("note", d.note); put("date", d.date)
                })
            }
        })
        put("teachers", JSONArray().apply {
            s.teachers.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("name", t.name); put("role", t.role)
                    put("assignedClass", t.assignedClass); put("phone", t.phone)
                    put("monthlySalary", t.monthlySalary); put("advanceCut", t.advanceCut)
                    put("isPaid", t.isPaid); put("monthLabel", t.monthLabel)
                })
            }
        })
        put("students", JSONArray().apply {
            s.students.forEach { st ->
                put(JSONObject().apply {
                    put("id", st.id); put("rollNo", st.rollNo); put("name", st.name)
                    put("className", st.className); put("guardianName", st.guardianName)
                    put("phone", st.phone); put("feePaid", st.feePaid); put("feeDue", st.feeDue)
                    put("dressStatus", st.dressStatus); put("bookStatus", st.bookStatus)
                })
            }
        })
        put("dailyHomework", JSONArray().apply {
            s.dailyHomework.forEach { card ->
                put(JSONObject().apply {
                    put("id", card.id)
                    put("className", card.className)
                    put("dateIso", card.dateIso)
                    put("displayDate", card.displayDate)
                    put("dayName", card.dayName)
                    put("thought", card.thought)
                    put("tip", card.tip)
                    put("items", JSONArray().apply {
                        card.items.forEach { it ->
                            put(JSONObject().apply {
                                put("subject", it.subject)
                                put("detail", it.detail)
                            })
                        }
                    })
                })
            }
        })
        put("notices", JSONArray().apply {
            s.notices.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id); put("title", n.title); put("body", n.body)
                    put("date", n.date); put("category", n.category)
                })
            }
        })
        put("leaves", JSONArray().apply {
            s.leaves.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("studentName", l.studentName); put("className", l.className)
                    put("reason", l.reason); put("dates", l.dates); put("status", l.status)
                })
            }
        })
        put("attendance", JSONObject().apply {
            s.attendance.forEach { (k, v) -> put(k, v) }
        })
    }

    private fun decode(j: JSONObject): SchoolSnapshot {
        val depts = mutableListOf<DeptRecord>()
        j.optJSONArray("deptRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                depts.add(DeptRecord(o.getString("id"), DeptType.valueOf(o.getString("dept")), o.getString("title"), o.optString("className", "All"), o.optInt("income"), o.optInt("expense"), o.optInt("due"), o.optBoolean("isPaid", true), o.optString("note"), o.optString("date")))
            }
        }
        val teachers = mutableListOf<TeacherEntry>()
        j.optJSONArray("teachers")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                teachers.add(TeacherEntry(o.getString("id"), o.getString("name"), o.optString("role"), o.optString("assignedClass"), o.optString("phone"), o.optInt("monthlySalary"), o.optInt("advanceCut"), o.optBoolean("isPaid"), o.optString("monthLabel", "Dec 2026")))
            }
        }
        val students = mutableListOf<StudentEntry>()
        j.optJSONArray("students")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                students.add(StudentEntry(o.getString("id"), o.optString("rollNo"), o.getString("name"), o.optString("className"), o.optString("guardianName"), o.optString("phone"), o.optInt("feePaid"), o.optInt("feeDue"), o.optString("dressStatus", "Pending"), o.optString("bookStatus", "Pending")))
            }
        }
        val hw = mutableListOf<DailyHomeworkCard>()
        j.optJSONArray("dailyHomework")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val items = mutableListOf<HomeworkSubjectItem>()
                o.optJSONArray("items")?.let { ia ->
                    for (k in 0 until ia.length()) {
                        val io = ia.getJSONObject(k)
                        items.add(HomeworkSubjectItem(io.optString("subject"), io.optString("detail")))
                    }
                }
                hw.add(DailyHomeworkCard(o.getString("id"), o.getString("className"), o.optString("dateIso", todayIso()), o.optString("displayDate"), o.optString("dayName"), o.optString("thought"), o.optString("tip"), items))
            }
        }
        val notices = mutableListOf<NoticeEntry>()
        j.optJSONArray("notices")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                notices.add(NoticeEntry(o.getString("id"), o.getString("title"), o.getString("body"), o.optString("date"), o.optString("category", "General")))
            }
        }
        val leaves = mutableListOf<LeaveRequest>()
        j.optJSONArray("leaves")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                leaves.add(LeaveRequest(o.getString("id"), o.getString("studentName"), o.getString("className"), o.getString("reason"), o.getString("dates"), o.optString("status", "Pending")))
            }
        }
        val att = mutableMapOf<String, String>()
        j.optJSONObject("attendance")?.let { ao ->
            val keys = ao.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                att[k] = ao.optString(k)
            }
        }
        return SchoolSnapshot(depts, teachers, students, hw, notices, leaves, att)
    }
}
