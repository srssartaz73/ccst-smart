package com.srs.darkspace.ccstsmart.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AiActionProposal(
    val type: String, // "UPDATE_PARENT_CONFIG" | "PUBLISH_NOTICE"
    val label: String,
    val payload: JSONObject
)

data class AiChatTurn(
    val fromUser: Boolean,
    val text: String
)

data class AiReplyResult(
    val text: String,
    val action: AiActionProposal? = null,
    val usedOnlineApi: Boolean = false
)

object CcstAiEngine {
    private const val PREF = "ccst_ai_prefs_v4f"
    private const val KEY_API = "gemini_api_key"
    private const val KEY_LANG = "preferred_ai_lang"
    private val MODELS = listOf("gemini-3.5-flash-lite", "gemini-3.8-flash", "gemini-3.5-flash", "gemini-3.1-flash-lite", "gemini-2.5-flash-lite")

    val INDIAN_LANGUAGES = listOf(
        "Auto (Same as User)",
        "Hinglish",
        "Hindi (हिन्दी)",
        "Urdu (اردو)",
        "Bengali (বাংলা)",
        "Maithili (मैथिली)",
        "Bhojpuri (भोजपुरी)",
        "English",
        "Marathi (मराठी)",
        "Gujarati (ગુજરાતી)",
        "Punjabi (ਪੰਜਾਬੀ)",
        "Tamil (தமிழ்)",
        "Telugu (తెలుగు)",
        "Kannada (ಕನ್ನಡ)",
        "Malayalam (മലയാളം)",
        "Odia (ଓଡ଼ିଆ)",
        "Assamese (অসমীয়া)",
        "Nepali (नेपाली)",
        "Sanskrit (संस्कृतम्)",
        "Kashmiri (کٲشُر)",
        "Sindhi (سنڌي)",
        "Konkani (कोंकणी)",
        "Manipuri (মৈতৈলোন্)",
        "Dogri (डोगरी)",
        "Santali (ᱥᱟᱱᱛᱟᱲᱤ)",
        "Bodo (बड़ो)"
    )

    fun getApiKey(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_API, "") ?: ""

    fun saveApiKey(ctx: Context, key: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_API, key.trim()).apply()
    }

    fun getPreferredLang(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_LANG, INDIAN_LANGUAGES.first())
            ?: INDIAN_LANGUAGES.first()

    fun savePreferredLang(ctx: Context, lang: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_LANG, lang).apply()
    }

    private fun buildSystemContext(
        snapshot: SchoolSnapshot,
        config: ParentViewConfig,
        preferredLang: String
    ): String {
        val audit = StudentDataAuditor.analyze(snapshot.students)
        val totalPaid = snapshot.students.sumOf { it.feePaid }
        val totalDue = snapshot.students.sumOf { it.feeDue }
        val classSummary = snapshot.students.groupBy { it.className }
            .entries.sortedBy { it.key }
            .joinToString(", ") { "${it.key}:${it.value.size}" }

        return """
You are **SRS Darkspace AI** (powered by **srs.darkspace**), a warm, sharp, conversational AI assistant built inside Children Convent School Tulsia's Android app (CCST Smart v4.6).
Speak like a helpful, friendly human collaborator — warm, natural, crisp, and smart.
On casual greetings like "hello", "hi", "kaise ho", respond warmly and briefly like a real friend/assistant (do NOT dump a huge stats wall unless asked!).

MULTILINGUAL INDIAN LANGUAGE SUPPORT:
- You are fluent in ALL Indian languages (all 22 Scheduled Languages + Hinglish, Bhojpuri, Angika, Magahi, Rajasthani, Haryanvi, Tulu, etc.).
- Language Mode: $preferredLang.
- If mode is "Auto (Same as User)", ALWAYS reply in the EXACT SAME language and script the user wrote in.
- Keep numbers, class names, app button names, and ACTION JSON keys in standard English so remote actions execute cleanly.

LIVE SCHOOL DATA (use only when relevant to the user's question):
- School: ${SchoolConstants.SCHOOL_NAME} (Session ${snapshot.academicSession})
- Active Students: ${snapshot.students.size} ($classSummary)
- Teachers: ${snapshot.teachers.size} (IDs: teacher1–teacher20, edit/reset lock in More tab)
- Fee Paid: ₹$totalPaid | Fee Due: ₹$totalDue
- Notices: ${snapshot.notices.size} | Homework Cards: ${snapshot.dailyHomework.size}
- Smart Data Audit: Dup Name=${audit.duplicateStudentIds.size}, Dup Roll=${audit.duplicateRollIds.size}, No Photo=${audit.missingPhotoIds.size}, No Docs=${audit.missingDocsIds.size}, No Phone=${audit.missingPhoneIds.size}
- Active Parent View: themeMode=${config.themeMode}, homeworkStyle=${config.homeworkStyle.name}, bannerTitle="${config.bannerTitle}"

APP FEATURES YOU KNOW A TO Z:
- Default screen: Parent View (optional Parent Phone Link protects private fee card & targeted notices).
- Login Icon: Teacher (Username + Password or DOB, 1-phone lock), Head Sir (8825373713 / PIN 1992), Driver (Name + 4-digit PIN).
- Top-Left Menu (☰): Switch between Head Sir Dashboard, Teacher View, Parent View, Driver Live Location (free OpenStreetMap).
- Home Tab: Carousel, Add Student (4-step Wizard + Photo Cropper + Documents), Collect Fee, KPI Cards.
- Notices Tab: Publish notices + Read Receipts (Seen X / Total).
- Reports Tab: 8 school reports.
- Customize Tab: Parent View Studio (theme, homework card style, ON/OFF toggles, font scale, banner text, live Firebase push).
- More Tab: 20 Teacher IDs (multi-teacher per class, password visible & editable), Firebase Sync URL, Drivers GPS, Manage Students (360° Info + Smart Audit chips), Bulk Import (.xlsx + .zip photos), Quick Setup, JSON Backup, SRS Darkspace AI.

LIVE REMOTE ACTION FORMAT (append ONLY when user asks to change Parent View or publish a Notice):
For Parent View update:
<<<ACTION{"type":"UPDATE_PARENT_CONFIG","label":"Apply Parent View Update","themeMode":"ROYAL_BLACK_GOLD","homeworkStyle":"ROYAL_BORDER","bannerTitle":"...","bannerSub":"...","showFeeCard":true,"showHomework":true,"showCalendar":true,"showNotices":true,"showThought":true,"showTip":true,"showTimings":true}ACTION>>>
For Notice publish:
<<<ACTION{"type":"PUBLISH_NOTICE","label":"Publish Notice Now","title":"Short Title","body":"Full message","category":"Holiday"}ACTION>>>
        """.trimIndent()
    }

    private fun parseAction(raw: String): Pair<String, AiActionProposal?> {
        val start = raw.indexOf("<<<ACTION")
        val end = raw.indexOf("ACTION>>>")
        if (start >= 0 && end > start) {
            val jsonStr = raw.substring(start + 9, end).trim()
            val cleanText = (raw.substring(0, start) + raw.substring(end + 9)).trim()
            return try {
                val obj = JSONObject(jsonStr)
                val type = obj.optString("type")
                val label = obj.optString("label", "Apply Change")
                if (type == "UPDATE_PARENT_CONFIG" || type == "PUBLISH_NOTICE") {
                    cleanText to AiActionProposal(type, label, obj)
                } else {
                    cleanText to null
                }
            } catch (_: Exception) {
                cleanText to null
            }
        }
        return raw.trim() to null
    }

    suspend fun ask(
        ctx: Context,
        prompt: String,
        history: List<AiChatTurn>,
        snapshot: SchoolSnapshot,
        currentConfig: ParentViewConfig
    ): AiReplyResult = withContext(Dispatchers.IO) {
        val apiKey = getApiKey(ctx)
        if (apiKey.isBlank()) {
            return@withContext localSmartReply(prompt, snapshot, currentConfig)
        }

        val contents = JSONArray().apply {
            history.takeLast(10).forEach { turn ->
                put(JSONObject().apply {
                    put("role", if (turn.fromUser) "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                })
            }
            put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            })
        }

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", buildSystemContext(snapshot, currentConfig, getPreferredLang(ctx)))))
            })
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.65)
                put("maxOutputTokens", 800)
            })
        }

        var lastCode = 0
        for (model in MODELS) {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("x-goog-api-key", apiKey)
                    connectTimeout = 12000
                    readTimeout = 20000
                    doOutput = true
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
                val code = conn.responseCode
                lastCode = code
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()

                if (code in 200..299) {
                    val root = JSONObject(body)
                    val text = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?: continue
                    val (clean, action) = parseAction(text)
                    return@withContext AiReplyResult(clean, action, usedOnlineApi = true)
                }
            } catch (e: Exception) {
                if (model == MODELS.last()) {
                    val fb = localSmartReply(prompt, snapshot, currentConfig)
                    return@withContext AiReplyResult(
                        "Internet issue (${e.message}). Offline mode mein jawab:\n\n${fb.text}",
                        fb.action,
                        usedOnlineApi = false
                    )
                }
            }
        }

        val fb = localSmartReply(prompt, snapshot, currentConfig)
        AiReplyResult(
            "Online API issue (HTTP $lastCode). Upar key icon (🔑) par Gemini API key check karein.\n\n${fb.text}",
            fb.action,
            usedOnlineApi = false
        )
    }

    private fun localSmartReply(
        prompt: String,
        snapshot: SchoolSnapshot,
        currentConfig: ParentViewConfig
    ): AiReplyResult {
        val raw = prompt.trim()
        val q = raw.lowercase()
        val audit = StudentDataAuditor.analyze(snapshot.students)

        // 1. Natural warm greetings — NEVER dump a robotic status wall!
        if (q.matches(Regex("^(hi+|hello+|hey+|hlo+|namaste|namaskar|salam|assalam.*|good morning|good afternoon|good evening|yo|gm|ge)[!. ]*$"))) {
            return AiReplyResult(
                "Hello Head Sir! Kaise hain aap? 🙂\n\n" +
                    "Bataiye aaj kya help karoon — kisi student ka record dhoondhna hai, notice bhejna hai, fees/audit dekhna hai, ya Parent View ka design badalna hai?"
            )
        }
        if (q.contains("kaise ho") || q.contains("kya hal") || q.contains("how are you") || q.contains("kaisa hai")) {
            return AiReplyResult(
                "Main bilkul badhiya hoon Sir, ready to help! Aap sunaiye—school ka kaam kaisa chal raha hai? Koi task complete karna ho to seedha bol dijiye."
            )
        }
        if (q.contains("thank") || q.contains("shukriya") || q.contains("dhanyavad") || q.contains("thx")) {
            return AiReplyResult("Hamesha welcome Sir! Aur koi help chahiye to bas message kar dijiye. ✨")
        }
        if (q.contains("who are you") || q.contains("tum kaun") || q.contains("aap kaun") || q.contains("brand")) {
            return AiReplyResult(
                "Main **SRS Darkspace AI** hoon—**srs.darkspace** dwara banaya gaya aapka smart school assistant!\n" +
                    "Online Gemini API key jodte hi main duniya ke kisi bhi sawal aur **26+ Indian languages** mein baat kar sakta hoon."
            )
        }

        // 2. Live Audit
        if (q.contains("audit") || q.contains("duplicate") || q.contains("missing") || q.contains("photo") || q.contains("error")) {
            return AiReplyResult(
                "Smart Data Audit (${audit.totalStudents} students):\n" +
                    "• Duplicate Names: ${audit.duplicateStudentIds.size}\n" +
                    "• Duplicate Roll No.: ${audit.duplicateRollIds.size}\n" +
                    "• Missing Photos: ${audit.missingPhotoIds.size}\n" +
                    "• Missing Docs: ${audit.missingDocsIds.size}\n" +
                    "• Missing Phone: ${audit.missingPhoneIds.size}\n\n" +
                    "Fix karne ke liye More → Manage Students kholein aur audit chips par tap karein."
            )
        }

        // 3. Fee Summary
        if (q.contains("fee") || q.contains("paisa") || q.contains("due") || q.contains("collection")) {
            val paid = snapshot.students.sumOf { it.feePaid }
            val due = snapshot.students.sumOf { it.feeDue }
            return AiReplyResult(
                "Fees Overview (${snapshot.academicSession}):\n" +
                    "• Total Collected: ₹$paid\n" +
                    "• Total Pending Due: ₹$due\n" +
                    "• Students with Due: ${snapshot.students.count { it.feeDue > 0 }} / ${snapshot.students.size}"
            )
        }

        // 4. Remote Parent View Actions
        if (q.contains("gold") || q.contains("royal") || q.contains("black") || q.contains("dark theme")) {
            val act = AiActionProposal(
                "UPDATE_PARENT_CONFIG",
                "Apply Royal Black & Gold Theme",
                JSONObject().apply {
                    put("themeMode", "ROYAL_BLACK_GOLD")
                    put("homeworkStyle", "ROYAL_BORDER")
                }
            )
            return AiReplyResult("Parent View ke liye Royal Black & Gold theme ready hai! Neeche button dabate hi live push ho jayega.", act)
        }
        if (q.contains("white") || q.contains("light") || q.contains("navy")) {
            val act = AiActionProposal(
                "UPDATE_PARENT_CONFIG",
                "Apply Clean White & Navy Theme",
                JSONObject().apply {
                    put("themeMode", "LIGHT_NAVY")
                    put("homeworkStyle", "MODERN_CARD")
                }
            )
            return AiReplyResult("Clean White & Navy theme ready hai! Apply karne ke liye neeche tap karein.", act)
        }
        if (q.contains("simple") && q.contains("homework")) {
            val act = AiActionProposal(
                "UPDATE_PARENT_CONFIG",
                "Switch Homework to Simple Text",
                JSONObject().apply { put("homeworkStyle", "SIMPLE_TEXT") }
            )
            return AiReplyResult("Homework card ko Simple Text mein switch karne ka action ready hai.", act)
        }
        if (q.contains("holiday") || q.contains("chhutti") || q.contains("notice")) {
            val act = AiActionProposal(
                "PUBLISH_NOTICE",
                "Publish Holiday Notice",
                JSONObject().apply {
                    put("title", "School Holiday Notice")
                    put("body", "Kal school band rahega. Agle din samay par school aayein.")
                    put("category", "Holiday")
                }
            )
            return AiReplyResult("Holiday notice draft ready hai! Publish button dabate hi sabhi parents ko dikh jayega.", act)
        }

        // 5. Teachers Help
        if (q.contains("teacher") || q.contains("password") || q.contains("id")) {
            return AiReplyResult(
                "Teachers manage karne ka aasaan tarika:\n" +
                    "1. More tab kholein → Teachers & 1-Phone Lock\n" +
                    "2. 'Load 20 Teacher IDs' par tap karein\n" +
                    "3. Edit icon se Name, Username, Password, ya Class (1 class par 2 teachers allowed) badlein."
            )
        }

        // 6. Live Student Lookup by name / roll / admission no.
        if (raw.length >= 3) {
            val matched = snapshot.students.filter {
                it.name.lowercase().contains(q) ||
                    (it.admissionNo.isNotBlank() && it.admissionNo.lowercase().contains(q))
            }.take(3)
            if (matched.isNotEmpty()) {
                val lines = matched.joinToString("\n\n") { st ->
                    "• ${st.name} (${st.className} · Roll ${st.rollNo})\n" +
                        "  Paid: ₹${st.feePaid} | Due: ₹${st.feeDue}\n" +
                        "  Phone: ${st.phone.ifBlank { "Missing" }} | Docs: ${st.documents.size}"
                }
                return AiReplyResult("Mujhe ye student record mila:\n\n$lines")
            }

            // Class strength lookup
            val clsMatch = snapshot.classFees.firstOrNull {
                q.contains(it.className.lowercase())
            }
            if (clsMatch != null) {
                val kids = snapshot.students.filter { it.className.equals(clsMatch.className, ignoreCase = true) }
                val paid = kids.sumOf { it.feePaid }
                val due = kids.sumOf { it.feeDue }
                return AiReplyResult(
                    "${clsMatch.className} Live Summary:\n" +
                        "• Students: ${kids.size}\n" +
                        "• Fee Paid: ₹$paid | Fee Due: ₹$due"
                )
            }
        }

        return AiReplyResult(
            "Achha sawal hai! Abhi main Offline Mode mein hoon, isliye general baat-cheet ke liye upar key icon (🔑) par apni free Gemini API key daal dijiye—phir main **26+ Indian languages** mein bilkul Gemini jaisa smart jawab dunga.\n\n" +
                "Abhi bina key ke aap mujhse kisi student ka naam, class (e.g. UKG, Class 1), 'Fee Summary', 'Audit Report', ya 'Gold Theme' poochh sakte hain!"
        )
    }

    fun applyConfigPatch(current: ParentViewConfig, patch: JSONObject): ParentViewConfig {
        val hwStyle = patch.optString("homeworkStyle", current.homeworkStyle.name).let { name ->
            runCatching { HomeworkStyle.valueOf(name) }.getOrDefault(current.homeworkStyle)
        }
        return current.copy(
            themeMode = patch.optString("themeMode", current.themeMode).ifBlank { current.themeMode },
            homeworkStyle = hwStyle,
            bannerTitle = patch.optString("bannerTitle", current.bannerTitle).ifBlank { current.bannerTitle },
            bannerSub = patch.optString("bannerSub", current.bannerSub).ifBlank { current.bannerSub },
            showFeeCard = patch.optBoolean("showFeeCard", current.showFeeCard),
            showHomework = patch.optBoolean("showHomework", current.showHomework),
            showCalendar = patch.optBoolean("showCalendar", current.showCalendar),
            showNotices = patch.optBoolean("showNotices", current.showNotices),
            showThought = patch.optBoolean("showThought", current.showThought),
            showTip = patch.optBoolean("showTip", current.showTip),
            showTimings = patch.optBoolean("showTimings", current.showTimings)
        )
    }
}
