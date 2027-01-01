package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors

@Composable
fun TeacherAttendanceScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit,
    assignedClassOnly: String? = null
) {
    val ctx = LocalContext.current
    val today = CcstRepository.todayStr()
    var selectedClass by remember { mutableStateOf(assignedClassOnly?.takeIf { it.isNotBlank() } ?: "All") }
    val classOptions = if (!assignedClassOnly.isNullOrBlank()) listOf(assignedClassOnly) else listOf("All") + SchoolConstants.CLASSES
    val list = if (selectedClass == "All") snapshot.students else snapshot.students.filter { it.className == selectedClass }

    val presentCount = list.count { (snapshot.attendance["$today|${it.id}"] ?: "P") == "P" }
    val absentCount = list.count { snapshot.attendance["$today|${it.id}"] == "A" }
    val leaveCount = list.count { snapshot.attendance["$today|${it.id}"] == "L" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(if (isHindi) "1-टैप उपस्थिति ($today)" else "1-Tap Attendance ($today)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(classOptions) { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls, fontSize = 11.5.sp) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryBox("Present", "$presentCount", CcstColors.Success, Modifier.weight(1f))
                SummaryBox("Absent", "$absentCount", CcstColors.Danger, Modifier.weight(1f))
                SummaryBox("Leave", "$leaveCount", CcstColors.Warning, Modifier.weight(1f))
            }
        }

        items(list, key = { it.id }) { st ->
            val key = "$today|${st.id}"
            val state = snapshot.attendance[key] ?: "P"
            Surface(shape = RoundedCornerShape(14.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(st.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${st.className} · Roll ${st.rollNo}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AttChip("P", state == "P", CcstColors.Success) { onUpdate(snapshot.copy(attendance = snapshot.attendance + (key to "P"))) }
                        AttChip("A", state == "A", CcstColors.Danger) { onUpdate(snapshot.copy(attendance = snapshot.attendance + (key to "A"))) }
                        AttChip("L", state == "L", CcstColors.Warning) { onUpdate(snapshot.copy(attendance = snapshot.attendance + (key to "L"))) }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { Toast.makeText(ctx, "Attendance saved for $today!", Toast.LENGTH_SHORT).show() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
            ) {
                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Attendance")
            }
        }
    }
}

@Composable
private fun SummaryBox(label: String, count: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = tint.copy(alpha = 0.1f)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(count, color = tint, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun AttChip(text: String, selected: Boolean, tint: Color, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = if (selected) tint else tint.copy(alpha = 0.1f), modifier = Modifier.size(34.dp).clickable { onClick() }) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = if (selected) Color.White else tint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
fun TeacherHomeworkAndMarksScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var bulkMode by remember { mutableStateOf(true) }

    // Bulk Paste State
    var pasteText by remember { mutableStateOf("") }
    var previewCard by remember { mutableStateOf<DailyHomeworkCard?>(null) }

    // Single Subject Append State
    var cls by remember { mutableStateOf("UKG") }
    var subject by remember { mutableStateOf("Math") }
    var details by remember { mutableStateOf("") }
    var thoughtInput by remember { mutableStateOf("") }
    var tipInput by remember { mutableStateOf("") }

    // Marks State
    var markStudent by remember { mutableStateOf(snapshot.students.firstOrNull()) }
    val marks = remember { mutableStateMapOf("English" to "78", "Math" to "86", "Science" to "81", "Computer" to "90", "Urdu" to "84") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isHindi) "दैनिक होमवर्क पोस्ट करें" else "Publish Daily Homework", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = CcstColors.NavyDeep)

                    // Mode toggle: Bulk Paste | Single Entry
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = bulkMode,
                            onClick = { bulkMode = true },
                            label = { Text("Bulk Paste (WhatsApp)", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = !bulkMode,
                            onClick = { bulkMode = false },
                            label = { Text("Add Subject", fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
                        )
                    }

                    if (bulkMode) {
                        OutlinedTextField(
                            value = pasteText,
                            onValueChange = { pasteText = it; previewCard = null },
                            label = { Text("Paste complete WhatsApp diary here...") },
                            minLines = 5,
                            maxLines = 12,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val parsed = HomeworkBulkParser.parseWhatsAppFormat(pasteText)
                                    if (parsed != null) {
                                        previewCard = parsed
                                        Toast.makeText(ctx, "Detected ${parsed.className} · ${parsed.items.size} subjects!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(ctx, "Could not detect subjects. Check 'Subject: work' lines.", Toast.LENGTH_LONG).show()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Parse & Preview", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    val card = previewCard ?: HomeworkBulkParser.parseWhatsAppFormat(pasteText)
                                    if (card != null) {
                                        val updated = CcstRepository.upsertDailyCard(snapshot.dailyHomework, card)
                                        onUpdate(snapshot.copy(dailyHomework = updated))
                                        pasteText = ""
                                        previewCard = null
                                        Toast.makeText(ctx, "Published ${card.className} (${card.displayDate})!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(ctx, "Paste valid homework message first.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Publish Card", fontSize = 12.sp)
                            }
                        }

                        previewCard?.let { card ->
                            Text("Preview:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CcstColors.Success)
                            CombinedHomeworkDiaryCard(card = card, onShare = {})
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(cls, { cls = it }, label = { Text("Class") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        OutlinedTextField(details, { details = it }, label = { Text("Homework details / page no.") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(thoughtInput, { thoughtInput = it }, label = { Text("Thought of the Day (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(tipInput, { tipInput = it }, label = { Text("Parenting Tip / Reminder (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = {
                                if (details.isNotBlank()) {
                                    val iso = CcstRepository.todayIso()
                                    val existing = snapshot.dailyHomework.firstOrNull { it.className == cls.trim() && it.dateIso == iso }
                                    val newItem = HomeworkSubjectItem(subject.trim(), details.trim())
                                    val card = if (existing != null) {
                                        existing.copy(
                                            thought = thoughtInput.ifBlank { existing.thought },
                                            tip = tipInput.ifBlank { existing.tip },
                                            items = existing.items.filterNot { it.subject.equals(subject.trim(), ignoreCase = true) } + newItem
                                        )
                                    } else {
                                        DailyHomeworkCard(
                                            id = "hw_${cls.trim()}_$iso",
                                            className = cls.trim(),
                                            dateIso = iso,
                                            displayDate = CcstRepository.todayStr(),
                                            dayName = CcstRepository.todayDay(),
                                            thought = thoughtInput.trim(),
                                            tip = tipInput.trim(),
                                            items = listOf(newItem)
                                        )
                                    }
                                    onUpdate(snapshot.copy(dailyHomework = CcstRepository.upsertDailyCard(snapshot.dailyHomework, card)))
                                    details = ""
                                    Toast.makeText(ctx, "Added $subject to ${cls.trim()} diary card!", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                        ) { Text("Add to Today's Diary Card") }
                    }
                }
            }
        }

        // Report Card Generator Card
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isHindi) "रिपोर्ट कार्ड PDF बनाएँ" else "Auto Report Card PDF", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = CcstColors.NavyDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(snapshot.students) { st ->
                            FilterChip(selected = markStudent?.id == st.id, onClick = { markStudent = st }, label = { Text("${st.name} (${st.className})", fontSize = 11.sp) })
                        }
                    }
                    marks.keys.toList().forEach { sub ->
                        OutlinedTextField(
                            value = marks[sub] ?: "",
                            onValueChange = { marks[sub] = it },
                            label = { Text("$sub (out of 100)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Button(
                        onClick = {
                            val st = markStudent
                            if (st != null) {
                                val parsed = marks.mapValues { (it.value.toIntOrNull() ?: 0).coerceIn(0, 100) }
                                CcstPdfGenerator.exportReportCardPdf(ctx, st, parsed)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Gold)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, null, tint = CcstColors.NavyDeep, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Branded A4 Report Card", color = CcstColors.NavyDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Leave Requests
        item {
            Text(if (isHindi) "छुट्टी के आवेदन" else "Leave Applications", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep)
        }
        items(snapshot.leaves, key = { it.id }) { l ->
            Surface(shape = RoundedCornerShape(14.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${l.studentName} (${l.className})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${l.dates} · ${l.reason}", fontSize = 12.sp, color = CcstColors.TextSecondary)
                        }
                        Text(l.status, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (l.status == "Approved") CcstColors.Success else if (l.status == "Rejected") CcstColors.Danger else CcstColors.Warning)
                    }
                    if (l.status == "Pending") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallActionBtn("Approve", Icons.Rounded.Check, CcstColors.Success) {
                                onUpdate(snapshot.copy(leaves = snapshot.leaves.map { if (it.id == l.id) it.copy(status = "Approved") else it }))
                            }
                            SmallActionBtn("Reject", Icons.Rounded.Close, CcstColors.Danger) {
                                onUpdate(snapshot.copy(leaves = snapshot.leaves.map { if (it.id == l.id) it.copy(status = "Rejected") else it }))
                            }
                        }
                    }
                }
            }
        }
    }
}
