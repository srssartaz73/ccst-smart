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

object CcstRemoteConfig {
    private const val PREF = "ccst_remote_v4d"
    private const val KEY_PVC = "parent_view_config"
    private const val KEY_DRIVERS = "drivers_list"
    private const val KEY_PARENT_PHONE = "parent_linked_phone"

    fun getLinkedParentPhone(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_PARENT_PHONE, "") ?: ""

    fun saveLinkedParentPhone(ctx: Context, phone: String) {
        val clean = phone.filter { it.isDigit() }.takeLast(10)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY_PARENT_PHONE, clean).apply()
    }

    fun loadParentViewConfig(ctx: Context): ParentViewConfig {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_PVC, null)
            ?: return ParentViewConfig()
        return runCatching {
            val j = JSONObject(raw)
            ParentViewConfig(
                showFeeCard = j.optBoolean("showFeeCard", true),
                showHomework = j.optBoolean("showHomework", true),
                showCalendar = j.optBoolean("showCalendar", true),
                showNotices = j.optBoolean("showNotices", true),
                showThought = j.optBoolean("showThought", true),
                showTip = j.optBoolean("showTip", true),
                showTimings = j.optBoolean("showTimings", true),
                homeworkStyle = runCatching { HomeworkStyle.valueOf(j.optString("homeworkStyle", "MODERN_CARD")) }.getOrDefault(HomeworkStyle.MODERN_CARD),
                themeMode = j.optString("themeMode", "LIGHT_NAVY"),
                fontScale = j.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
                bannerTitle = j.optString("bannerTitle", "Children Convent School Tulsia"),
                bannerSub = j.optString("bannerSub", "Welcome Parents · Daily Diary & Updates")
            )
        }.getOrDefault(ParentViewConfig())
    }

    fun saveParentViewConfig(ctx: Context, cfg: ParentViewConfig) {
        val j = JSONObject().apply {
            put("showFeeCard", cfg.showFeeCard)
            put("showHomework", cfg.showHomework)
            put("showCalendar", cfg.showCalendar)
            put("showNotices", cfg.showNotices)
            put("showThought", cfg.showThought)
            put("showTip", cfg.showTip)
            put("showTimings", cfg.showTimings)
            put("homeworkStyle", cfg.homeworkStyle.name)
            put("themeMode", cfg.themeMode)
            put("fontScale", cfg.fontScale.toDouble())
            put("bannerTitle", cfg.bannerTitle)
            put("bannerSub", cfg.bannerSub)
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_PVC, j.toString()).apply()
    }

    suspend fun pushParentViewConfig(ctx: Context, cfg: ParentViewConfig): Result<String> = withContext(Dispatchers.IO) {
        saveParentViewConfig(ctx, cfg)
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) {
            return@withContext Result.success("Saved locally! (Add Firebase URL in More tab to sync all parents)")
        }
        try {
            val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_PVC, "{}") ?: "{}"
            val conn = (URL("$base/parent_view_config.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 8000; readTimeout = 8000; doOutput = true
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(raw) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success("Published live to all parents!")
            else Result.failure(RuntimeException("HTTP $code"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullParentViewConfig(ctx: Context): ParentViewConfig = withContext(Dispatchers.IO) {
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) return@withContext loadParentViewConfig(ctx)
        return@withContext try {
            val conn = (URL("$base/parent_view_config.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()
                if (body.isNotBlank() && body != "null") {
                    ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_PVC, body).apply()
                }
            } else conn.disconnect()
            loadParentViewConfig(ctx)
        } catch (_: Exception) {
            loadParentViewConfig(ctx)
        }
    }

    fun loadDrivers(ctx: Context): List<DriverEntry> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_DRIVERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DriverEntry(
                    id = o.getString("id"),
                    name = o.optString("name"),
                    vehicleNo = o.optString("vehicleNo"),
                    route = o.optString("route"),
                    pin = o.optString("pin"),
                    lat = o.optDouble("lat", 0.0),
                    lng = o.optDouble("lng", 0.0),
                    isTracking = o.optBoolean("isTracking", false),
                    lastUpdated = o.optLong("lastUpdated", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveDrivers(ctx: Context, list: List<DriverEntry>) {
        val arr = JSONArray().apply {
            list.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id); put("name", d.name); put("vehicleNo", d.vehicleNo)
                    put("route", d.route); put("pin", d.pin); put("lat", d.lat)
                    put("lng", d.lng); put("isTracking", d.isTracking); put("lastUpdated", d.lastUpdated)
                })
            }
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_DRIVERS, arr.toString()).apply()
    }

    suspend fun pushDriverLive(ctx: Context, driver: DriverEntry): Boolean = withContext(Dispatchers.IO) {
        val local = loadDrivers(ctx).map { if (it.id == driver.id) driver else it }
        saveDrivers(ctx, if (local.any { it.id == driver.id }) local else local + driver)
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) return@withContext false
        try {
            val j = JSONObject().apply {
                put("id", driver.id); put("name", driver.name); put("vehicleNo", driver.vehicleNo)
                put("route", driver.route); put("pin", driver.pin)
                put("lat", driver.lat); put("lng", driver.lng)
                put("isTracking", driver.isTracking); put("lastUpdated", driver.lastUpdated)
            }
            val conn = (URL("$base/drivers_live/${driver.id}.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 6000; readTimeout = 6000; doOutput = true
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(j.toString()) }
            val ok = conn.responseCode in 200..299
            conn.disconnect()
            ok
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchAllDriversLive(ctx: Context): List<DriverEntry> = withContext(Dispatchers.IO) {
        val base = CcstAuthManager.getCloudUrl(ctx)
        if (!base.startsWith("https://")) return@withContext loadDrivers(ctx)
        try {
            val conn = (URL("$base/drivers_live.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"; connectTimeout = 6000; readTimeout = 6000
            }
            if (conn.responseCode in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
                conn.disconnect()
                if (body.isNotBlank() && body != "null") {
                    val obj = JSONObject(body)
                    val remote = mutableListOf<DriverEntry>()
                    val ks = obj.keys()
                    while (ks.hasNext()) {
                        val o = obj.getJSONObject(ks.next())
                        remote.add(
                            DriverEntry(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                vehicleNo = o.optString("vehicleNo"),
                                route = o.optString("route"),
                                pin = o.optString("pin"),
                                lat = o.optDouble("lat", 0.0),
                                lng = o.optDouble("lng", 0.0),
                                isTracking = o.optBoolean("isTracking", false),
                                lastUpdated = o.optLong("lastUpdated", 0L)
                            )
                        )
                    }
                    // Merge remote coordinates into local driver list
                    val localMap = loadDrivers(ctx).associateBy { it.id }.toMutableMap()
                    remote.forEach { localMap[it.id] = it }
                    val merged = localMap.values.toList()
                    saveDrivers(ctx, merged)
                    return@withContext merged
                }
            } else conn.disconnect()
        } catch (_: Exception) { }
        loadDrivers(ctx)
    }
}
