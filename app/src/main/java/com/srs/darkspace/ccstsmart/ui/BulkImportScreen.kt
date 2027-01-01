package com.srs.darkspace.ccstsmart.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import java.io.File

@Composable
fun BulkImportScreen(
    snapshot: SchoolSnapshot,
    onBack: () -> Unit,
    onImportComplete: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var photoMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var preview by remember { mutableStateOf<ExcelImportPreview?>(null) }
    var statusMsg by remember { mutableStateOf("") }

    val currentAudit = remember(snapshot.students) { StudentDataAuditor.analyze(snapshot.students) }
    val previewAudit = remember(preview) {
        preview?.let { StudentDataAuditor.analyze(it.students) }
    }

    val feeLookup = remember(snapshot.classFees) {
        snapshot.classFees.associate { it.className to it.yearlyFee }
    }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val map = StudentExcelImporter.extractPhotoZip(ctx, uri)
                photoMap = map
                statusMsg = "${map.size} photos extracted from ZIP and ready to match!"
            } catch (e: Exception) {
                Toast.makeText(ctx, "ZIP error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val xlsxPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                val res = StudentExcelImporter.parseXlsxAndMatchPhotos(ctx, uri, photoMap, feeLookup)
                preview = res
                statusMsg = "Found ${res.students.size} students across ${res.tabNames.size} class tabs (${res.matchedPhotos} photos matched)!"
            } catch (e: Exception) {
                Toast.makeText(ctx, "Excel error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(color = CcstColors.RoyalBlue, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Text("Bulk Import & Smart Audit", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
        },
        bottomBar = {
            val pv = preview
            if (pv != null && pv.students.isNotEmpty()) {
                Surface(shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.navigationBarsPadding().padding(14.dp)) {
                        Button(
                            onClick = {
                                val existingKeys = snapshot.students.map { "${it.className.lowercase()}|${it.name.lowercase()}" }.toSet()
                                val fresh = pv.students.filter { "${it.className.lowercase()}|${it.name.lowercase()}" !in existingKeys }
                                val merged = snapshot.copy(students = fresh + snapshot.students)
                                onImportComplete(merged)
                                Toast.makeText(ctx, "Imported ${fresh.size} new students (${pv.students.size - fresh.size} duplicates skipped)!", Toast.LENGTH_LONG).show()
                                onBack()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Success),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDone, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Import New Students (${pv.students.size} checked)", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }
                    }
                }
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live School Data Health Card
            item {
                AuditSummaryCard(
                    title = "Current School Data Health (${currentAudit.totalStudents} students)",
                    report = currentAudit
                )
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Step 1 — Upload Student Photos (.zip)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text("Inside ZIP: C2-1.jpg, C2-2.jpg etc. matched automatically to Excel 'Images' column.", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                        OutlinedButton(
                            onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.FolderZip, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (photoMap.isEmpty()) "Choose Photos ZIP File" else "${photoMap.size} Photos Ready (Change)")
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Step 2 — Upload Multi-Tab Excel (.xlsx)", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        Text("Reads Nursery, LKG, UKG, ONE–FIVE tabs automatically. Columns: Name, Class, Roll, Mobile, DOB, Father, Address, Images.", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                        Button(
                            onClick = { xlsxPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.UploadFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Upload Student Excel (.xlsx)")
                        }
                    }
                }
            }
            if (statusMsg.isNotBlank()) {
                item {
                    Surface(color = CcstColors.SuccessSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(statusMsg, color = CcstColors.Success, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }
            previewAudit?.let { report ->
                item {
                    AuditSummaryCard(
                        title = "Uploaded Excel Audit Preview (${report.totalStudents} rows)",
                        report = report
                    )
                }
            }
            preview?.let { pv ->
                item {
                    Text("Detected Tabs: ${pv.tabNames.joinToString(", ")}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Showing first ${minOf(pv.students.size, 25)} preview students:", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                }
                items(pv.students.take(25)) { st ->
                    val dupName = previewAudit?.duplicateStudentIds?.contains(st.id) == true
                    val dupRoll = previewAudit?.duplicateRollIds?.contains(st.id) == true
                    Card(shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (dupName || dupRoll) CcstColors.Danger.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val bm = remember(st.photoPath) {
                                if (st.photoPath.isNotBlank() && File(st.photoPath).exists()) BitmapFactory.decodeFile(st.photoPath) else null
                            }
                            if (bm != null) {
                                Image(bm.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp).clip(CircleShape))
                            } else {
                                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(CcstColors.NavySoft), contentAlignment = Alignment.Center) {
                                    Text(st.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = CcstColors.RoyalBlue)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${st.name} (${st.className} · Roll ${st.rollNo})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Father: ${st.guardianName} · ${st.phone.ifBlank { "No phone" }}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                                if (st.photoCode.isNotBlank()) {
                                    Text(
                                        if (st.photoPath.isNotBlank()) "Photo Matched: ${st.photoCode}" else "Code: ${st.photoCode} (no zip match)",
                                        fontSize = 10.sp,
                                        color = if (st.photoPath.isNotBlank()) CcstColors.Success else CcstColors.Warning
                                    )
                                }
                                if (dupName || dupRoll) {
                                    Text(
                                        listOfNotNull(if (dupName) "Duplicate Name" else null, if (dupRoll) "Duplicate Roll" else null).joinToString(" · "),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CcstColors.Danger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditSummaryCard(title: String, report: StudentDataAuditReport) {
    Card(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (report.totalIssuesCount > 0) CcstColors.Warning.copy(alpha = 0.6f) else CcstColors.Success.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    if (report.totalIssuesCount > 0) Icons.Rounded.HealthAndSafety else Icons.Rounded.Verified,
                    null,
                    tint = if (report.totalIssuesCount > 0) CcstColors.Warning else CcstColors.Success,
                    modifier = Modifier.size(18.dp)
                )
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AuditMetric("Dup Name", report.duplicateStudentIds.size, if (report.duplicateStudentIds.isNotEmpty()) CcstColors.Danger else CcstColors.Success)
                AuditMetric("Dup Roll", report.duplicateRollIds.size, if (report.duplicateRollIds.isNotEmpty()) CcstColors.Danger else CcstColors.Success)
                AuditMetric("No Photo", report.missingPhotoIds.size, if (report.missingPhotoIds.isNotEmpty()) CcstColors.Warning else CcstColors.Success)
                AuditMetric("No Docs", report.missingDocsIds.size, if (report.missingDocsIds.isNotEmpty()) CcstColors.Warning else CcstColors.Success)
                AuditMetric("No Phone", report.missingPhoneIds.size, if (report.missingPhoneIds.isNotEmpty()) CcstColors.Danger else CcstColors.Success)
            }
        }
    }
}

@Composable
private fun AuditMetric(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color)
        Text(label, fontSize = 9.5.sp, color = CcstColors.TextSecondary)
    }
}
