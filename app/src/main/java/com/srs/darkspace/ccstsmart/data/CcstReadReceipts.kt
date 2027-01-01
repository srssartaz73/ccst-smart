package com.srs.darkspace.ccstsmart.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.srs.darkspace.ccstsmart.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object CcstReadReceipts {
    private const val PREF = "ccst_receipts_v4f"
    private const val KEY_LOCAL = "local_seen_map"

    fun safeKey(raw: String): String =
        raw.replace(Regex("[.#$\\[\\]/\\s]"), "_").take(40).ifBlank { "item" }

    fun markSeenLocal(ctx: Context, itemId: String, viewerId: String) {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val obj = runCatching { JSONObject(sp.getString(KEY_LOCAL, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val ik = safeKey(itemId)
        val vk = safeKey(viewerId)
        val viewers = obj.optJSONObject(ik) ?: JSONObject()
        viewers.put(vk, System.currentTimeMillis())
        obj.put(ik, viewers)
        sp.edit().putString(KEY_LOCAL, obj.toString()).apply()
    }

    fun getLocalSeenMap(ctx: Context): Map<String, Set<String>> {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val obj = runCatching { JSONObject(sp.getString(KEY_LOCAL, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val out = mutableMapOf<String, Set<String>>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val vObj = obj.optJSONObject(k) ?: continue
            val vSet = mutableSetOf<String>()
            val vk = vObj.keys()
            while (vk.hasNext()) vSet.add(vk.next())
            out[k] = vSet
        }
        return out
    }

    suspend fun recordSeen(ctx: Context, itemId: String, viewerLabel: String) = withContext(Dispatchers.IO) {
        val ik = safeKey(itemId)
        val vk = safeKey(viewerLabel)
        markSeenLocal(ctx, ik, vk)
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) return@withContext
        try {
            val conn = (URL("$base/read_receipts/$ik/$vk.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 5000; readTimeout = 5000; doOutput = true
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(System.currentTimeMillis().toString())
            }
            conn.responseCode
            conn.disconnect()
        } catch (_: Exception) { }
    }

    suspend fun fetchAllReceipts(ctx: Context): Map<String, Set<String>> = withContext(Dispatchers.IO) {
        val merged = getLocalSeenMap(ctx).mapValues { it.value.toMutableSet() }.toMutableMap()
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) return@withContext merged
        try {
            val conn = (URL("$base/read_receipts.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()
                if (body.isNotBlank() && body != "null") {
                    val root = JSONObject(body)
                    val iks = root.keys()
                    while (iks.hasNext()) {
                        val ik = iks.next()
                        val vObj = root.optJSONObject(ik) ?: continue
                        val set = merged.getOrPut(ik) { mutableSetOf() }
                        val vks = vObj.keys()
                        while (vks.hasNext()) set.add(vks.next())
                    }
                }
            } else conn.disconnect()
        } catch (_: Exception) { }
        merged
    }
}

object CcstNotificationHelper {
    const val CHANNEL_ID = "ccst_smart_updates"
    private const val PREF = "ccst_notif_v4f"
    private const val KEY_REMINDER_COUNT = "reminder_count_map"
    private const val KEY_SEEN_LOCAL_ITEMS = "seen_notif_ids"
    private const val MAX_REMINDERS = 3

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "CCST Smart Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily homework, notices, and polite reminders from Children Convent School Tulsia"
            }
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    fun showNotification(ctx: Context, notifId: Int, title: String, message: String) {
        try {
            ensureChannel(ctx)
            val intent = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                ctx, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            NotificationManagerCompat.from(ctx).notify(notifId, notif)
        } catch (_: SecurityException) {
            // Permission not granted yet on Android 13+
        } catch (_: Exception) { }
    }

    fun markItemOpened(ctx: Context, itemId: String) {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val set = (sp.getStringSet(KEY_SEEN_LOCAL_ITEMS, emptySet()) ?: emptySet()).toMutableSet()
        set.add(itemId)
        sp.edit().putStringSet(KEY_SEEN_LOCAL_ITEMS, set).apply()
    }

    fun shouldSendReminder(ctx: Context, itemId: String): Boolean {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val seen = sp.getStringSet(KEY_SEEN_LOCAL_ITEMS, emptySet()) ?: emptySet()
        if (itemId in seen) return false
        val counts = runCatching { JSONObject(sp.getString(KEY_REMINDER_COUNT, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val already = counts.optInt(itemId, 0)
        if (already >= MAX_REMINDERS) return false
        counts.put(itemId, already + 1)
        sp.edit().putString(KEY_REMINDER_COUNT, counts.toString()).apply()
        return true
    }

    fun isItemLocallySeen(ctx: Context, itemId: String): Boolean {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return itemId in (sp.getStringSet(KEY_SEEN_LOCAL_ITEMS, emptySet()) ?: emptySet())
    }
}
