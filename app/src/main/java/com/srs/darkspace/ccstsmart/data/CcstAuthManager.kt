package com.srs.darkspace.ccstsmart.data

import android.content.Context

data class LoginAccount(
    val phone: String,
    val pin: String,
    val role: UserRole,
    val displayName: String,
    val linkedClass: String = "",
    val linkedStudentId: String = "",
    val linkedTeacherId: String = ""
)

data class ActiveSession(
    val phone: String,
    val role: UserRole,
    val displayName: String,
    val linkedClass: String = "",
    val linkedStudentId: String = "",
    val linkedTeacherId: String = ""
)

object CcstAuthManager {
    private const val PREF_AUTH = "ccst_auth_prefs_v3"
    private const val KEY_SESSION_PHONE = "s_phone"
    private const val KEY_SESSION_ROLE = "s_role"
    private const val KEY_SESSION_NAME = "s_name"
    private const val KEY_SESSION_CLASS = "s_class"
    private const val KEY_SESSION_STUDENT = "s_student"
    private const val KEY_SESSION_TEACHER = "s_teacher"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_TEACHER_PIN = "teacher_default_pin"
    private const val KEY_PARENT_PIN = "parent_default_pin"
    private const val KEY_CLOUD_URL = "firebase_rtdb_url"

    fun getAdminPin(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_ADMIN_PIN, "1992") ?: "1992"

    fun getTeacherPin(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_TEACHER_PIN, "2222") ?: "2222"

    fun getParentPin(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_PARENT_PIN, "1111") ?: "1111"

    fun savePins(ctx: Context, adminPin: String, teacherPin: String, parentPin: String) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_ADMIN_PIN, adminPin.ifBlank { "1992" })
            .putString(KEY_TEACHER_PIN, teacherPin.ifBlank { "2222" })
            .putString(KEY_PARENT_PIN, parentPin.ifBlank { "1111" })
            .apply()
    }

    fun getCloudUrl(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_CLOUD_URL, "") ?: ""

    fun saveCloudUrl(ctx: Context, url: String) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_CLOUD_URL, url.trim().trimEnd('/'))
            .apply()
    }

    fun getSavedSession(ctx: Context): ActiveSession? {
        val sp = ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE)
        val roleStr = sp.getString(KEY_SESSION_ROLE, null) ?: return null
        val role = try { UserRole.valueOf(roleStr) } catch (_: Exception) { return null }
        return ActiveSession(
            phone = sp.getString(KEY_SESSION_PHONE, "") ?: "",
            role = role,
            displayName = sp.getString(KEY_SESSION_NAME, role.labelEn) ?: role.labelEn,
            linkedClass = sp.getString(KEY_SESSION_CLASS, "") ?: "",
            linkedStudentId = sp.getString(KEY_SESSION_STUDENT, "") ?: "",
            linkedTeacherId = sp.getString(KEY_SESSION_TEACHER, "") ?: ""
        )
    }

    fun saveSession(ctx: Context, s: ActiveSession) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_SESSION_PHONE, s.phone)
            .putString(KEY_SESSION_ROLE, s.role.name)
            .putString(KEY_SESSION_NAME, s.displayName)
            .putString(KEY_SESSION_CLASS, s.linkedClass)
            .putString(KEY_SESSION_STUDENT, s.linkedStudentId)
            .putString(KEY_SESSION_TEACHER, s.linkedTeacherId)
            .apply()
    }

    fun logout(ctx: Context) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .remove(KEY_SESSION_PHONE)
            .remove(KEY_SESSION_ROLE)
            .remove(KEY_SESSION_NAME)
            .remove(KEY_SESSION_CLASS)
            .remove(KEY_SESSION_STUDENT)
            .remove(KEY_SESSION_TEACHER)
            .apply()
    }

    private fun cleanPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun authenticate(
        ctx: Context,
        phoneInput: String,
        pinInput: String,
        snapshot: SchoolSnapshot
    ): ActiveSession? {
        val phone = cleanPhone(phoneInput)
        val pin = pinInput.trim()
        if (phone.length < 4 || pin.isEmpty()) return null

        // 1. Head Sir / Principal (Admin)
        val officePhone = cleanPhone(SchoolConstants.SCHOOL_PHONE)
        if (phone == officePhone && pin == getAdminPin(ctx)) {
            return ActiveSession(phone, UserRole.ADMIN, "Head Sir / Principal")
        }

        // 2. Teacher match
        val teacher = snapshot.teachers.firstOrNull { cleanPhone(it.phone) == phone }
        if (teacher != null && pin == getTeacherPin(ctx)) {
            return ActiveSession(
                phone = phone,
                role = UserRole.TEACHER,
                displayName = teacher.name,
                linkedClass = teacher.assignedClass,
                linkedTeacherId = teacher.id
            )
        }

        // 3. Parent match (linked to specific student & class!)
        val student = snapshot.students.firstOrNull { cleanPhone(it.phone) == phone }
        if (student != null && pin == getParentPin(ctx)) {
            return ActiveSession(
                phone = phone,
                role = UserRole.PARENT,
                displayName = student.guardianName,
                linkedClass = student.className,
                linkedStudentId = student.id
            )
        }

        return null
    }
}
