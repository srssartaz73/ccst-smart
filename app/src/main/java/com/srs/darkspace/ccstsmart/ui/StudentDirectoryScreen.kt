package com.srs.darkspace.ccstsmart.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import java.io.File

@Composable
fun StudentDirectoryScreen(
    snapshot: SchoolSnapshot,
    onBack: () -> Unit,
    onAddStudent: () -> Unit,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("All") }
    var selectedIssue by remember { mutableStateOf(AuditIssue.ALL) }
    var infoStudent by remember { mutableStateOf<StudentEntry?>(null) }
    var editingStudent by remember { mutableStateOf<StudentEntry?>(null) }
    var deletingStudent by remember { mutableStateOf<StudentEntry?>(null) }

    val auditReport = remember(snapshot.students) { StudentDataAuditor.analyze(snapshot.students) }
    val classOptions = listOf("All") + snapshot.classFees.map { it.className }
    val filtered = remember(snapshot.students, query, selectedClass, selectedIssue, auditReport) {
        snapshot.students.filter { st ->
            val clsOk = selectedClass == "All" || st.className.equals(selectedClass, ignoreCase = true)
            val issueOk = StudentDataAuditor.matchesIssue(st, selectedIssue, auditReport)
            val q = query.trim().lowercase()
            val qOk = q.isEmpty() || st.name.lowercase().contains(q) || st.phone.contains(q) ||
                st.admissionNo.lowercase().contains(q) || st.rollNo.lowercase().contains(q) ||
                st.guardianName.lowercase().contains(q)
            clsOk && issueOk && qOk
        }
    }

    Scaffold(
        topBar = {
            Surface(color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Students (${filtered.size})", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text("360° Info, Smart Audit, Edit & Delete", color = CcstColors.GoldBright, fontSize = 10.5.sp)
                    }
                    IconButton(onClick = onAddStudent) { Icon(Icons.Rounded.PersonAdd, "Add", tint = CcstColors.GoldBright) }
                }
            }
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name, father, phone, roll, adm. no.") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                // Class Filter Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(classOptions) { cls ->
                        FilterChip(
                            selected = selectedClass == cls,
                            onClick = { selectedClass = cls },
                            label = { Text(cls, fontSize = 11.5.sp) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Smart Data Health Audit Bar
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (auditReport.totalIssuesCount > 0) CcstColors.Warning.copy(alpha = 0.5f) else CcstColors.Success.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(
                                if (auditReport.totalIssuesCount > 0) Icons.Rounded.HealthAndSafety else Icons.Rounded.Verified,
                                null,
                                tint = if (auditReport.totalIssuesCount > 0) CcstColors.Warning else CcstColors.Success,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Smart Data Audit (Tap to filter)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(AuditIssue.values().toList()) { issue ->
                                val count = auditReport.countFor(issue)
                                val isAlert = issue != AuditIssue.ALL && count > 0
                                FilterChip(
                                    selected = selectedIssue == issue,
                                    onClick = { selectedIssue = issue },
                                    label = {
                                        Text(
                                            "${issue.label} ($count)",
                                            fontSize = 10.5.sp,
                                            fontWeight = if (isAlert || selectedIssue == issue) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedIssue == issue) MaterialTheme.colorScheme.primary else if (isAlert) CcstColors.Danger else CcstColors.TextSecondary
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.SearchOff, null, tint = CcstColors.TextSecondary, modifier = Modifier.size(32.dp))
                            Text("No matching students found", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Try changing class or audit filter.", fontSize = 12.sp, color = CcstColors.TextSecondary)
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { st ->
                val isDupName = st.id in auditReport.duplicateStudentIds
                val isDupRoll = st.id in auditReport.duplicateRollIds
                val hasNoPhoto = st.id in auditReport.missingPhotoIds
                val hasNoPhone = st.id in auditReport.missingPhoneIds

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isDupName || isDupRoll) CcstColors.Danger.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val bm = remember(st.photoPath) {
                                if (st.photoPath.isNotBlank() && File(st.photoPath).exists()) BitmapFactory.decodeFile(st.photoPath) else null
                            }
                            if (bm != null) {
                                Image(bm.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(CircleShape))
                            } else {
                                Box(modifier = Modifier.size(46.dp).clip(CircleShape).background(CcstColors.NavySoft), contentAlignment = Alignment.Center) {
                                    Text(st.name.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = CcstColors.NavyDeep)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text(
                                    "${st.className} (${st.section}) · Roll ${st.rollNo}" +
                                        if (st.admissionNo.isNotBlank()) " · ${st.admissionNo}" else "",
                                    fontSize = 11.sp,
                                    color = CcstColors.TextSecondary
                                )
                                Text(
                                    "Paid ₹${st.feePaid} · Due ₹${st.feeDue}" +
                                        if (st.documents.isNotEmpty()) " · ${st.documents.size} Docs" else " · No Docs",
                                    fontSize = 11.sp,
                                    color = if (st.feeDue > 0) CcstColors.Danger else CcstColors.Success,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (isDupName || isDupRoll || hasNoPhoto || hasNoPhone) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                                        if (isDupName) IssueBadge("Dup Name", CcstColors.Danger)
                                        if (isDupRoll) IssueBadge("Dup Roll", CcstColors.Danger)
                                        if (hasNoPhoto) IssueBadge("No Photo", CcstColors.Warning)
                                        if (hasNoPhone) IssueBadge("No Phone", CcstColors.Warning)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { infoStudent = st }) {
                                Icon(Icons.Rounded.Info, "Student 360 Info", tint = CcstColors.NavyDeep, modifier = Modifier.size(21.dp))
                            }
                            if (st.phone.isNotBlank()) {
                                IconButton(onClick = { CcstRepository.dialNumber(ctx, st.phone) }) {
                                    Icon(Icons.Rounded.Call, "Call", tint = CcstColors.Success, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { CcstRepository.openWhatsApp(ctx, st.phone, "Hello ${st.guardianName} (${st.name})") }) {
                                    Icon(Icons.Rounded.Chat, "WhatsApp", tint = CcstColors.WhatsApp, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = { editingStudent = st }) {
                                Icon(Icons.Rounded.Edit, "Edit", tint = CcstColors.RoyalBlue, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { deletingStudent = st }) {
                                Icon(Icons.Rounded.Delete, "Delete", tint = CcstColors.Danger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Student 360 Info Profile Dialog
    infoStudent?.let { st ->
        Student360Dialog(
            student = st,
            attendance = snapshot.attendance,
            onDismiss = { infoStudent = null },
            onCall = { CcstRepository.dialNumber(ctx, st.phone) },
            onWhatsApp = { CcstRepository.openWhatsApp(ctx, st.phone, "Hello ${st.guardianName} (${st.name})") },
            onEdit = {
                infoStudent = null
                editingStudent = st
            }
        )
    }

    // Edit Student Dialog
    editingStudent?.let { st ->
        var name by remember(st.id) { mutableStateOf(st.name) }
        var className by remember(st.id) { mutableStateOf(st.className) }
        var section by remember(st.id) { mutableStateOf(st.section) }
        var rollNo by remember(st.id) { mutableStateOf(st.rollNo) }
        var guardian by remember(st.id) { mutableStateOf(st.guardianName) }
        var phone by remember(st.id) { mutableStateOf(st.phone) }
        var paid by remember(st.id) { mutableStateOf(st.feePaid.toString()) }
        var due by remember(st.id) { mutableStateOf(st.feeDue.toString()) }

        AlertDialog(
            onDismissRequest = { editingStudent = null },
            title = { Text("Edit Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.weight(0.55f))
                        OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll") }, singleLine = true, modifier = Modifier.weight(0.65f))
                    }
                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Father / Guardian") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = paid, onValueChange = { paid = it.filter { c -> c.isDigit() } }, label = { Text("Fee Paid ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = due, onValueChange = { due = it.filter { c -> c.isDigit() } }, label = { Text("Fee Due ₹") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val updated = snapshot.students.map {
                            if (it.id == st.id) it.copy(
                                name = name.trim(),
                                className = className.trim(),
                                section = section.trim().ifBlank { "A" },
                                rollNo = rollNo.trim(),
                                guardianName = guardian.trim(),
                                phone = phone.trim(),
                                feePaid = paid.toIntOrNull() ?: 0,
                                feeDue = due.toIntOrNull() ?: 0
                            ) else it
                        }
                        onUpdate(snapshot.copy(students = updated))
                        Toast.makeText(ctx, "Student updated!", Toast.LENGTH_SHORT).show()
                        editingStudent = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingStudent = null }) { Text("Cancel") } }
        )
    }

    // Delete Confirm Dialog
    deletingStudent?.let { st ->
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text("Delete Student?") },
            text = { Text("Are you sure you want to permanently remove ${st.name} (${st.className})?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Danger),
                    onClick = {
                        onUpdate(snapshot.copy(students = snapshot.students.filterNot { it.id == st.id }))
                        Toast.makeText(ctx, "${st.name} removed", Toast.LENGTH_SHORT).show()
                        deletingStudent = null
                    }
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { deletingStudent = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun IssueBadge(text: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text,
            color = color,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun Student360Dialog(
    student: StudentEntry,
    attendance: Map<String, String>,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit
) {
    val presentCount = remember(attendance, student.id) {
        attendance.count { (k, v) -> k.endsWith("|${student.id}") && v.equals("P", ignoreCase = true) }
    }
    val absentCount = remember(attendance, student.id) {
        attendance.count { (k, v) -> k.endsWith("|${student.id}") && v.equals("A", ignoreCase = true) }
    }
    val leaveCount = remember(attendance, student.id) {
        attendance.count { (k, v) -> k.endsWith("|${student.id}") && v.equals("L", ignoreCase = true) }
    }
    val bm = remember(student.photoPath) {
        if (student.photoPath.isNotBlank() && File(student.photoPath).exists()) BitmapFactory.decodeFile(student.photoPath) else null
    }
    val requiredDocs = listOf("Aadhaar Card", "Birth Certificate", "TC", "Previous Marksheet", "Other")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (bm != null) {
                    Image(bm.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(CircleShape))
                } else {
                    Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(CcstColors.NavySoft), contentAlignment = Alignment.Center) {
                        Text(student.name.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = CcstColors.NavyDeep)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(student.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    Text(
                        "${student.className} (${student.section}) · Roll ${student.rollNo.ifBlank { "-" }}",
                        fontSize = 12.sp,
                        color = CcstColors.RoyalBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (student.admissionNo.isNotBlank()) {
                        Text("Adm No: ${student.admissionNo}", fontSize = 10.5.sp, color = CcstColors.TextSecondary)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Attendance Summary Strip
                Surface(color = CcstColors.NavySoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MiniStatBox("Present", "$presentCount", CcstColors.Success)
                        MiniStatBox("Absent", "$absentCount", CcstColors.Danger)
                        MiniStatBox("Leave", "$leaveCount", CcstColors.Warning)
                    }
                }

                // Fee & Store Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Fees & School Status", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        InfoLine("Fee Paid", "₹${student.feePaid}", CcstColors.Success)
                        InfoLine("Fee Due", "₹${student.feeDue}", if (student.feeDue > 0) CcstColors.Danger else CcstColors.Success)
                        if (student.discount > 0) InfoLine("Discount", "₹${student.discount}")
                        if (student.admissionFee > 0) InfoLine("Admission Fee", "₹${student.admissionFee}")
                        InfoLine("Dress / Books", "${student.dressStatus} / ${student.bookStatus}")
                        InfoLine("Transport", if (student.transportRequired) "Required" else "Not required")
                    }
                }

                // Personal & Family Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Personal & Guardian Details", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        InfoLine("Father / Guardian", student.guardianName.ifBlank { "—" })
                        if (student.motherName.isNotBlank()) InfoLine("Mother", student.motherName)
                        InfoLine("Mobile", student.phone.ifBlank { "Missing" }, if (student.phone.length < 10) CcstColors.Danger else CcstColors.TextPrimary)
                        if (student.dob.isNotBlank()) InfoLine("DOB", student.dob)
                        if (student.gender.isNotBlank()) InfoLine("Gender", student.gender)
                        if (student.address.isNotBlank()) InfoLine("Address", student.address)
                        if (student.prevSchool.isNotBlank()) InfoLine("Prev School", student.prevSchool)
                        if (student.photoCode.isNotBlank()) InfoLine("Photo Code", student.photoCode)
                    }
                }

                // Documents Checklist
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Documents (${student.documents.size} Uploaded)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        requiredDocs.forEach { docName ->
                            val has = student.documents.keys.any { it.equals(docName, ignoreCase = true) }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(docName, fontSize = 11.5.sp)
                                Text(
                                    if (has) "Uploaded" else "Missing",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (has) CcstColors.Success else CcstColors.Warning
                                )
                            }
                        }
                    }
                }

                if (student.phone.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onCall, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Call, null, Modifier.size(16.dp), tint = CcstColors.Success)
                            Spacer(Modifier.width(4.dp))
                            Text("Call", fontSize = 12.sp)
                        }
                        Button(
                            onClick = onWhatsApp,
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.WhatsApp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Chat, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun MiniStatBox(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = color)
        Text(label, fontSize = 10.5.sp, color = CcstColors.TextSecondary)
    }
}

@Composable
private fun InfoLine(label: String, value: String, valueColor: Color = CcstColors.TextPrimary) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 11.5.sp, color = CcstColors.TextSecondary)
        Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
