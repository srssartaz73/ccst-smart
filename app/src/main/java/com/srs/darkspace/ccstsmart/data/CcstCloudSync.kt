package com.srs.darkspace.ccstsmart.data

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object CcstCloudSync {

    fun exportJsonBackup(ctx: Context) {
        try {
            val prefs = ctx.getSharedPreferences("ccst_smart_prefs_v2", Context.MODE_PRIVATE)
            val raw = prefs.getString("school_data_json_v2", "{}") ?: "{}"
            val dir = File(ctx.cacheDir, "pdfs").apply { mkdirs() }
            val file = File(dir, "CCST_Backup_${CcstRepository.todayIso()}.json")
            file.writeText(raw)
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ctx.startActivity(Intent.createChooser(intent, "Save / Share School Backup"))
        } catch (e: Exception) {
            Toast.makeText(ctx, "Backup failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun pushToFirebase(ctx: Context): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = CcstAuthManager.getCloudUrl(ctx)
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Enter valid Firebase https:// URL first"))
            }
            val raw = ctx.getSharedPreferences("ccst_smart_prefs_v2", Context.MODE_PRIVATE)
                .getString("school_data_json_v2", "") ?: ""
            val conn = (URL("$base/ccst_school_data.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(raw) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) Result.success("Uploaded to cloud!")
            else Result.failure(RuntimeException("HTTP $code from Firebase"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullFromFirebase(ctx: Context): Result<SchoolSnapshot> = withContext(Dispatchers.IO) {
        try {
            val base = CcstAuthManager.getCloudUrl(ctx)
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Enter valid Firebase https:// URL first"))
            }
            val conn = (URL("$base/ccst_school_data.json").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(RuntimeException("HTTP $code from Firebase"))
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()
            if (body.isBlank() || body == "null") {
                return@withContext Result.failure(IllegalStateException("Cloud database is empty yet"))
            }
            ctx.getSharedPreferences("ccst_smart_prefs_v2", Context.MODE_PRIVATE)
                .edit().putString("school_data_json_v2", body).apply()
            Result.success(CcstRepository.load(ctx))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
