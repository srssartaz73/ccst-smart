package com.srs.darkspace.ccstsmart.data

enum class UserRole(val labelEn: String, val labelHi: String) {
    ADMIN("Head Sir", "प्रधानाध्यापक"),
    TEACHER("Teacher", "शिक्षक"),
    PARENT("Parent", "अभिभावक")
}

enum class DeptType(
    val titleEn: String,
    val titleHi: String,
    val defaultProblem: String,
    val defaultSolution: String
) {
    ADMISSION("Admission", "नामांकन", "Follow-up pending inquiries", "Call guardians & confirm seats"),
    FEES("Fees", "फ़ीस", "Monthly fee dues pending", "Send PDF receipt & reminder"),
    DRESS("Dress / Uniform", "ड्रेस / यूनिफ़ॉर्म", "Pending stock & sizes", "Track issued sets & balance"),
    BOOKS("Books Store", "किताबें", "Class sets due / unsold", "Update stock & collect dues"),
    EXAM("Exam Program", "परीक्षा कार्यक्रम", "Duty chart & paper prep", "Publish datesheet & admit cards")
}

data class DeptRecord(
    val id: String,
    val dept: DeptType,
    val title: String,
    val className: String,
    val income: Int,
    val expense: Int,
    val due: Int,
    val isPaid: Boolean,
    val note: String,
    val date: String
)

data class TeacherEntry(
    val id: String,
    val name: String,
    val role: String,
    val assignedClass: String,
    val phone: String,
    val monthlySalary: Int,
    val advanceCut: Int,
    val isPaid: Boolean,
    val monthLabel: String
)

data class StudentEntry(
    val id: String,
    val rollNo: String,
    val name: String,
    val className: String,
    val guardianName: String,
    val phone: String,
    val feePaid: Int,
    val feeDue: Int,
    val dressStatus: String,
    val bookStatus: String
)

data class HomeworkSubjectItem(
    val subject: String,
    val detail: String
)

data class DailyHomeworkCard(
    val id: String,
    val className: String,
    val dateIso: String,      // YYYY-MM-DD (used by Calendar)
    val displayDate: String,  // e.g. 23 November 2026
    val dayName: String,      // e.g. Monday
    val thought: String,      // optional quote of the day
    val tip: String,          // optional Parenting Tip / Exam Reminder
    val items: List<HomeworkSubjectItem>
)

data class NoticeEntry(
    val id: String,
    val title: String,
    val body: String,
    val date: String,
    val category: String
)

data class LeaveRequest(
    val id: String,
    val studentName: String,
    val className: String,
    val reason: String,
    val dates: String,
    val status: String
)

data class SchoolSnapshot(
    val deptRecords: List<DeptRecord>,
    val teachers: List<TeacherEntry>,
    val students: List<StudentEntry>,
    val dailyHomework: List<DailyHomeworkCard>,
    val notices: List<NoticeEntry>,
    val leaves: List<LeaveRequest>,
    val attendance: Map<String, String>
)

object SchoolConstants {
    const val SCHOOL_NAME = "CHILDREN CONVENT SCHOOL TULSIA"
    const val SCHOOL_SHORT = "C.C.S.T."
    const val SCHOOL_TAGLINE = "ESTD 1992 · New Market, Tulsia, Kishanganj"
    const val SCHOOL_PHONE = "+91 88253 73713"
    const val SCHOOL_TIMINGS = "Mon–Fri: 7:00 AM–1:00 PM · Sat: 7:00–11:00 AM"
    val CLASSES = listOf("Nursery", "LKG", "UKG", "Class 1", "Class 2", "Class 3", "Class 4", "Class 5", "Class 6", "Class 7", "Class 8")
    val SUBJECTS = listOf("Hindi", "English", "Math", "Science", "S.S.T", "Computer", "G.K", "Urdu", "T.S", "EVS")
}
