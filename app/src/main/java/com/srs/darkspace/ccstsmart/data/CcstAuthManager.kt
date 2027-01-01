package com.srs.darkspace.ccstsmart.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings

data class ActiveSession(
    val phone: String,
    val role: UserRole,
    val displayName: String,
    val linkedClass: String = "",
    val linkedStudentId: String = "",
    val linkedTeacherId: String = "",
    val photoUri: String = ""
)

sealed class TeacherAuthResult {
    data class Success(val session: ActiveSession, val updatedSnapshot: SchoolSnapshot, val boundNow: Boolean) : TeacherAuthResult()
    data class Error(val message: String) : TeacherAuthResult()
}

object CcstAuthManager {
    private const val PREF_AUTH = "ccst_auth_prefs_v4"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_CLOUD_URL = "firebase_rtdb_url"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_QUICK_T_ID = "qt_id"
    private const val KEY_QUICK_T_NAME = "qt_name"
    private const val KEY_QUICK_T_CLASS = "qt_class"
    private const val KEY_QUICK_T_PHONE = "qt_phone"
    private const val KEY_QUICK_T_PHOTO = "qt_photo"
    private const val KEY_ADMIN_UNLOCKED = "admin_unlocked"

    @SuppressLint("HardwareIds")
    fun getDeviceId(ctx: Context): String {
        return try {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "UNKNOWN_DEV"
        } catch (_: Exception) {
            "UNKNOWN_DEV"
        }
    }

    fun getAdminPin(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_ADMIN_PIN, "1992") ?: "1992"

    fun saveAdminPin(ctx: Context, pin: String) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_ADMIN_PIN, pin.trim().ifBlank { "1992" })
            .apply()
    }

    fun savePins(ctx: Context, adminPin: String, @Suppress("UNUSED_PARAMETER") teacherPin: String, @Suppress("UNUSED_PARAMETER") parentPin: String) {
        saveAdminPin(ctx, adminPin)
    }

    fun getTeacherPin(@Suppress("UNUSED_PARAMETER") ctx: Context): String = "Password / DOB"
    fun getParentPin(@Suppress("UNUSED_PARAMETER") ctx: Context): String = "Open"

    fun getDarkMode(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getBoolean(KEY_DARK_MODE, false)

    fun saveDarkMode(ctx: Context, enabled: Boolean) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun getCloudUrl(ctx: Context): String =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getString(KEY_CLOUD_URL, "") ?: ""

    fun saveCloudUrl(ctx: Context, url: String) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_CLOUD_URL, url.trim().trimEnd('/'))
            .apply()
    }

    fun isAdminUnlocked(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).getBoolean(KEY_ADMIN_UNLOCKED, false)

    fun setAdminUnlocked(ctx: Context, value: Boolean) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ADMIN_UNLOCKED, value).apply()
    }

    fun saveTeacherQuickSession(ctx: Context, s: ActiveSession) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .putString(KEY_QUICK_T_ID, s.linkedTeacherId)
            .putString(KEY_QUICK_T_NAME, s.displayName)
            .putString(KEY_QUICK_T_CLASS, s.linkedClass)
            .putString(KEY_QUICK_T_PHONE, s.phone)
            .putString(KEY_QUICK_T_PHOTO, s.photoUri)
            .apply()
    }

    fun getSavedTeacherQuickSession(ctx: Context): ActiveSession? {
        val sp = ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE)
        val tid = sp.getString(KEY_QUICK_T_ID, null) ?: return null
        return ActiveSession(
            phone = sp.getString(KEY_QUICK_T_PHONE, "") ?: "",
            role = UserRole.TEACHER,
            displayName = sp.getString(KEY_QUICK_T_NAME, "Teacher") ?: "Teacher",
            linkedClass = sp.getString(KEY_QUICK_T_CLASS, "") ?: "",
            linkedTeacherId = tid,
            photoUri = sp.getString(KEY_QUICK_T_PHOTO, "") ?: ""
        )
    }

    fun clearTeacherQuickSession(ctx: Context) {
        ctx.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE).edit()
            .remove(KEY_QUICK_T_ID)
            .remove(KEY_QUICK_T_NAME)
            .remove(KEY_QUICK_T_CLASS)
            .remove(KEY_QUICK_T_PHONE)
            .remove(KEY_QUICK_T_PHOTO)
            .apply()
    }

    private fun cleanDigits(raw: String): String = raw.filter { it.isDigit() }

    fun authenticateAdmin(ctx: Context, phoneInput: String, pinInput: String): ActiveSession? {
        val phone = cleanDigits(phoneInput).let { if (it.length > 10) it.takeLast(10) else it }
        val officePhone = cleanDigits(SchoolConstants.SCHOOL_PHONE).let { if (it.length > 10) it.takeLast(10) else it }
        return if (phone == officePhone && pinInput.trim() == getAdminPin(ctx)) {
            setAdminUnlocked(ctx, true)
            ActiveSession(phone, UserRole.ADMIN, "Head Sir / Principal")
        } else null
    }

    fun authenticateTeacher(
        ctx: Context,
        nameInput: String,
        dobInput: String,
        snapshot: SchoolSnapshot
    ): TeacherAuthResult {
        val cleanId = nameInput.trim().lowercase()
        val rawSecret = dobInput.trim()
        val cleanDob = cleanDigits(rawSecret)
        if (cleanId.isEmpty() || rawSecret.isEmpty()) {
            return TeacherAuthResult.Error("Enter Username (e.g. teacher1) or Teacher Name & Password.")
        }
        val teacher = snapshot.teachers.firstOrNull { t ->
            val idMatch = t.name.trim().lowercase() == cleanId ||
                (t.username.isNotBlank() && t.username.trim().lowercase() == cleanId)
            val passMatch = t.dobPassword.trim().equals(rawSecret, ignoreCase = true) ||
                (cleanDob.length == 8 && cleanDigits(t.dobPassword) == cleanDob)
            idMatch && passMatch
        } ?: return TeacherAuthResult.Error("Username/Name or Password did not match. Ask Head Sir to check your ID.")

        val thisDevice = getDeviceId(ctx)
        if (teacher.boundDeviceId.isNotBlank() && teacher.boundDeviceId != thisDevice) {
            return TeacherAuthResult.Error("This Teacher ID is locked to another phone! Ask Head Sir to reset Device Lock.")
        }

        val boundNow = teacher.boundDeviceId.isBlank()
        val updatedTeachers = snapshot.teachers.map {
            if (it.id == teacher.id) it.copy(boundDeviceId = thisDevice) else it
        }
        val updatedSnapshot = snapshot.copy(teachers = updatedTeachers)
        val session = ActiveSession(
            phone = teacher.phone,
            role = UserRole.TEACHER,
            displayName = teacher.name,
            linkedClass = teacher.assignedClass,
            linkedTeacherId = teacher.id,
            photoUri = teacher.photoUri
        )
        saveTeacherQuickSession(ctx, session)
        return TeacherAuthResult.Success(session, updatedSnapshot, boundNow)
    }

    // Legacy compatibility helper
    fun getSavedSession(ctx: Context): ActiveSession? = getSavedTeacherQuickSession(ctx)
    fun logout(ctx: Context) {
        clearTeacherQuickSession(ctx)
        setAdminUnlocked(ctx, false)
    }
}
