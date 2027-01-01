package com.srs.darkspace.ccstsmart.data

import java.io.File

enum class AuditIssue(val label: String) {
    ALL("All"),
    DUPLICATE_STUDENT("Dup Name"),
    DUPLICATE_ROLL("Dup Roll"),
    MISSING_PHOTO("No Photo"),
    MISSING_DOCS("No Docs"),
    MISSING_PHONE("No Phone")
}

data class StudentDataAuditReport(
    val totalStudents: Int,
    val duplicateStudentIds: Set<String>,
    val duplicateRollIds: Set<String>,
    val missingPhotoIds: Set<String>,
    val missingDocsIds: Set<String>,
    val missingPhoneIds: Set<String>
) {
    val totalIssuesCount: Int
        get() = duplicateStudentIds.size + duplicateRollIds.size + missingPhotoIds.size + missingDocsIds.size + missingPhoneIds.size

    fun countFor(issue: AuditIssue): Int = when (issue) {
        AuditIssue.ALL -> totalStudents
        AuditIssue.DUPLICATE_STUDENT -> duplicateStudentIds.size
        AuditIssue.DUPLICATE_ROLL -> duplicateRollIds.size
        AuditIssue.MISSING_PHOTO -> missingPhotoIds.size
        AuditIssue.MISSING_DOCS -> missingDocsIds.size
        AuditIssue.MISSING_PHONE -> missingPhoneIds.size
    }
}

object StudentDataAuditor {
    fun analyze(students: List<StudentEntry>): StudentDataAuditReport {
        val dupStudentIds = mutableSetOf<String>()
        val dupRollIds = mutableSetOf<String>()
        val noPhotoIds = mutableSetOf<String>()
        val noDocsIds = mutableSetOf<String>()
        val noPhoneIds = mutableSetOf<String>()

        // Group by (className, normalized name)
        students.groupBy { "${it.className.trim().lowercase()}|${it.name.trim().lowercase().replace(Regex("\\s+"), " ")}" }
            .values
            .filter { it.size > 1 && it.first().name.isNotBlank() }
            .forEach { group -> group.forEach { dupStudentIds.add(it.id) } }

        // Group by (className, normalized rollNo)
        students.filter { it.rollNo.trim().isNotBlank() }
            .groupBy { "${it.className.trim().lowercase()}|${it.rollNo.trim().lowercase().trimStart('0').ifEmpty { "0" }}" }
            .values
            .filter { it.size > 1 }
            .forEach { group -> group.forEach { dupRollIds.add(it.id) } }

        students.forEach { st ->
            val hasPhoto = st.photoPath.isNotBlank() && try {
                File(st.photoPath).exists()
            } catch (_: Exception) {
                false
            }
            if (!hasPhoto) noPhotoIds.add(st.id)
            if (st.documents.isEmpty()) noDocsIds.add(st.id)
            val phoneDigits = st.phone.filter { it.isDigit() }
            if (phoneDigits.length < 10) noPhoneIds.add(st.id)
        }

        return StudentDataAuditReport(
            totalStudents = students.size,
            duplicateStudentIds = dupStudentIds,
            duplicateRollIds = dupRollIds,
            missingPhotoIds = noPhotoIds,
            missingDocsIds = noDocsIds,
            missingPhoneIds = noPhoneIds
        )
    }

    fun matchesIssue(st: StudentEntry, issue: AuditIssue, report: StudentDataAuditReport): Boolean = when (issue) {
        AuditIssue.ALL -> true
        AuditIssue.DUPLICATE_STUDENT -> st.id in report.duplicateStudentIds
        AuditIssue.DUPLICATE_ROLL -> st.id in report.duplicateRollIds
        AuditIssue.MISSING_PHOTO -> st.id in report.missingPhotoIds
        AuditIssue.MISSING_DOCS -> st.id in report.missingDocsIds
        AuditIssue.MISSING_PHONE -> st.id in report.missingPhoneIds
    }
}
