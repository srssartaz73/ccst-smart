package com.srs.darkspace.ccstsmart.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import java.io.FileOutputStream
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdmissionWizardScreen(
    snapshot: SchoolSnapshot,
    onBack: () -> Unit,
    onSaved: (SchoolSnapshot, StudentEntry) -> Unit
) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(1) } // 1=Student, 2=Parent, 3=Class&Fees, 4=Review, 5=Success

    // Step 1
    var fullName by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var dob by remember { mutableStateOf("") }
    var rawPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCropper by remember { mutableStateOf(false) }
    var savedPhotoPath by remember { mutableStateOf("") }

    // Step 2
    var fatherName by remember { mutableStateOf("") }
    var motherName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }

    // Step 3
    var selectedClass by remember { mutableStateOf(snapshot.classFees.firstOrNull()?.className ?: "UKG") }
    var section by remember { mutableStateOf("A") }
    var rollNo by remember { mutableStateOf("") }
    var admNo by remember { mutableStateOf("") }
    var admDate by remember { mutableStateOf(CcstRepository.todayIso()) }
    var discountStr by remember { mutableStateOf("0") }
    var admFeeStr by remember { mutableStateOf("0") }
    var paidStr by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf("Cash") }
    var addressState by remember { mutableStateOf("Bihar") }
    var district by remember { mutableStateOf("Kishanganj") }
    var village by remember { mutableStateOf("Tulsia") }
    var transportRequired by remember { mutableStateOf(false) }
    var prevSchool by remember { mutableStateOf("") }

    // Expandable optional blocks
    var showAddr by remember { mutableStateOf(false) }
    var showTransport by remember { mutableStateOf(false) }
    var showPrev by remember { mutableStateOf(false) }
    var showDocs by remember { mutableStateOf(false) }
    var uploadedDocs by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingDocKey by remember { mutableStateOf("") }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null && pendingDocKey.isNotBlank()) {
            val fileLabel = uri.lastPathSegment?.substringAfterLast("/") ?: "attached"
            uploadedDocs = uploadedDocs.toMutableMap().apply { put(pendingDocKey, fileLabel) }
            Toast.makeText(ctx, "$pendingDocKey attached!", Toast.LENGTH_SHORT).show()
        }
    }
    var savedStudent by remember { mutableStateOf<StudentEntry?>(null) }

    val classFee = remember(selectedClass, snapshot.classFees) {
        snapshot.classFees.firstOrNull { it.className == selectedClass }?.yearlyFee ?: 6000
    }
    val discount = discountStr.toIntOrNull() ?: 0
    val admFee = admFeeStr.toIntOrNull() ?: 0
    val paid = paidStr.toIntOrNull() ?: 0
    val totalFee = (classFee - discount + admFee).coerceAtLeast(0)
    val totalDue = (totalFee - paid).coerceAtLeast(0)

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.openInputStream(uri)?.use { stream ->
                    rawPhotoBitmap = BitmapFactory.decodeStream(stream)
                    if (rawPhotoBitmap != null) showCropper = true
                }
            } catch (_: Exception) {
                Toast.makeText(ctx, "Could not load photo", Toast.LENGTH_SHORT).show()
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
                    IconButton(onClick = {
                        when (step) {
                            1, 5 -> onBack()
                            else -> step -= 1
                        }
                    }) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Text(
                        if (step == 5) "Admission Success" else "New Admission",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            }
        },
        bottomBar = {
            if (step in 1..4) {
                Surface(shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.navigationBarsPadding().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (step > 1) {
                            OutlinedButton(
                                onClick = { step -= 1 },
                                modifier = Modifier.weight(0.4f).height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Back") }
                        }
                        Button(
                            onClick = {
                                when (step) {
                                    1 -> if (fullName.isBlank()) Toast.makeText(ctx, "Enter student name", Toast.LENGTH_SHORT).show() else step = 2
                                    2 -> if (fatherName.isBlank() || mobile.length < 10) Toast.makeText(ctx, "Enter guardian name & 10-digit phone", Toast.LENGTH_SHORT).show() else step = 3
                                    3 -> step = 4
                                    4 -> {
                                        val nextSerial = snapshot.students.size + 1
                                        val finalAdmNo = admNo.trim().ifBlank {
                                            "CCST-2026-${nextSerial.toString().padStart(4, '0')}"
                                        }
                                        val entry = StudentEntry(
                                            id = "st_${System.currentTimeMillis()}",
                                            rollNo = rollNo.trim().ifBlank { (snapshot.students.count { it.className == selectedClass } + 1).toString() },
                                            name = fullName.trim(),
                                            className = selectedClass,
                                            guardianName = fatherName.trim(),
                                            phone = mobile.filter { it.isDigit() }.takeLast(10),
                                            feePaid = paid,
                                            feeDue = totalDue,
                                            dressStatus = "Pending",
                                            bookStatus = "Pending",
                                            dob = dob.trim(),
                                            address = "$village, $district, $addressState",
                                            section = section.trim().ifBlank { "A" },
                                            admissionNo = finalAdmNo,
                                            gender = gender,
                                            motherName = motherName.trim(),
                                            admissionDate = admDate,
                                            discount = discount,
                                            admissionFee = admFee,
                                            paymentMethod = paymentMethod,
                                            transportRequired = transportRequired,
                                            prevSchool = prevSchool.trim(),
                                            photoPath = savedPhotoPath,
                                            documents = uploadedDocs
                                        )
                                        val updated = snapshot.copy(students = listOf(entry) + snapshot.students)
                                        savedStudent = entry
                                        onSaved(updated, entry)
                                        step = 5
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (step == 4) "Confirm & Save" else "Continue", fontWeight = FontWeight.Bold)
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
            if (step in 1..4) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("1 Student", "2 Parent", "3 Class/Fee", "4 Review").forEachIndexed { idx, label ->
                            val sNum = idx + 1
                            val done = step > sNum
                            val active = step == sNum
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier.size(28.dp).clip(CircleShape)
                                        .background(if (done || active) CcstColors.RoyalBlue else MaterialTheme.colorScheme.outline),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    else Text("$sNum", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(label.substringAfter(" "), fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            when (step) {
                1 -> item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Student Details", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp))
                                        .background(CcstColors.NavySoft)
                                        .clickable { photoPicker.launch("image/*") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bm = remember(savedPhotoPath) {
                                        if (savedPhotoPath.isNotBlank() && File(savedPhotoPath).exists()) BitmapFactory.decodeFile(savedPhotoPath) else null
                                    }
                                    if (bm != null) Image(bm.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.AddAPhoto, null, tint = CcstColors.RoyalBlue)
                                }
                                Column {
                                    TextButton(onClick = { photoPicker.launch("image/*") }) {
                                        Text(if (savedPhotoPath.isBlank()) "+ Add Photo (with Cropper)" else "Change Photo")
                                    }
                                    Text("Supports 1:1, 3:4 & Rotate", fontSize = 10.5.sp, color = CcstColors.TextSecondary)
                                }
                            }
                            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Male", "Female", "Other").forEach { g ->
                                    FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g, fontSize = 12.sp) })
                                }
                            }
                            OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of birth (DD-MM-YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                2 -> item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Parent / Guardian", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father / Guardian Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Mobile Number *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = motherName, onValueChange = { motherName = it }, label = { Text("Mother Name (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                3 -> {
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Class & Admission", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                                Text("Class *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(snapshot.classFees.size) { i ->
                                        val cls = snapshot.classFees[i].className
                                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls, fontSize = 11.5.sp) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = rollNo, onValueChange = { rollNo = it }, label = { Text("Roll No.") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = admNo, onValueChange = { admNo = it }, label = { Text("Admission No. (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Fee Summary", fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp)
                                Text("Yearly Class Fee: ₹$classFee", fontWeight = FontWeight.Bold, color = CcstColors.RoyalBlue)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = discountStr, onValueChange = { discountStr = it.filter { c -> c.isDigit() } }, label = { Text("Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = admFeeStr, onValueChange = { admFeeStr = it.filter { c -> c.isDigit() } }, label = { Text("Adm. Fee ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = paidStr, onValueChange = { paidStr = it.filter { c -> c.isDigit() } }, label = { Text("Amount Paid Now ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Cash", "UPI", "Bank").forEach { pm ->
                                        FilterChip(selected = paymentMethod == pm, onClick = { paymentMethod = pm }, label = { Text(pm, fontSize = 11.5.sp) })
                                    }
                                }
                                Divider()
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total School Fee", fontWeight = FontWeight.Bold)
                                    Text("₹$totalFee", fontWeight = FontWeight.Bold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Total School Due", fontWeight = FontWeight.ExtraBold, color = CcstColors.Danger)
                                    Text("₹$totalDue", fontWeight = FontWeight.ExtraBold, color = CcstColors.Danger)
                                }
                            }
                        }
                    }
                    item {
                        CollapsibleBlock("Address", showAddr, { showAddr = !showAddr }) {
                            OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("Village / Locality") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text("District") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = addressState, onValueChange = { addressState = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        CollapsibleBlock("Transport", showTransport, { showTransport = !showTransport }) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Transport Required?")
                                Switch(checked = transportRequired, onCheckedChange = { transportRequired = it })
                            }
                        }
                    }
                    item {
                        CollapsibleBlock("Previous School", showPrev, { showPrev = !showPrev }) {
                            OutlinedTextField(value = prevSchool, onValueChange = { prevSchool = it }, label = { Text("Previous School Name / TC No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    item {
                        CollapsibleBlock("Documents (${uploadedDocs.size} uploaded)", showDocs, { showDocs = !showDocs }) {
                            listOf("Aadhaar Card", "Birth Certificate", "Transfer Certificate (TC)", "Previous Marksheet", "Other Document").forEach { docLabel ->
                                val attached = uploadedDocs[docLabel]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(docLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        if (attached != null) {
                                            Text("Attached: $attached", fontSize = 10.5.sp, color = CcstColors.Success)
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        pendingDocKey = docLabel
                                        docPicker.launch(arrayOf("image/*", "application/pdf"))
                                    }) {
                                        Text(if (attached == null) "Upload" else "Change", fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReviewHeader("Student Details") { step = 1 }
                            Text("Name: $fullName · $gender")
                            Text("DOB: ${dob.ifBlank { "—" }}")
                            Divider(Modifier.padding(vertical = 6.dp))
                            ReviewHeader("Parent / Guardian") { step = 2 }
                            Text("Father: $fatherName")
                            Text("Phone: $mobile")
                            if (motherName.isNotBlank()) Text("Mother: $motherName")
                            Divider(Modifier.padding(vertical = 6.dp))
                            ReviewHeader("Class & Fees") { step = 3 }
                            Text("Class: $selectedClass ($section) · Roll: ${rollNo.ifBlank { "Auto" }}")
                            Text("Total Fee: ₹$totalFee · Paid: ₹$paid · Due: ₹$totalDue ($paymentMethod)", color = CcstColors.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                5 -> item {
                    val st = savedStudent
                    Card(shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, CcstColors.Success)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = CcstColors.Success, modifier = Modifier.size(64.dp))
                            Text("Admission saved successfully", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                            Text(st?.name.orEmpty(), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Admission No: ${st?.admissionNo.orEmpty()}", color = CcstColors.RoyalBlue, fontWeight = FontWeight.Bold)
                            Text("${st?.className} / ${st?.section} · Session ${snapshot.academicSession}", fontSize = 12.5.sp, color = CcstColors.TextSecondary)
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    Toast.makeText(ctx, "Receipt ready in Reports / Student list!", Toast.LENGTH_SHORT).show()
                                    onBack()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue)
                            ) { Text("Done", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }

    // Built-in Photo Cropper Dialog (1:1, 3:4, Original, Rotate 90)
    if (showCropper && rawPhotoBitmap != null) {
        var aspect by remember { mutableStateOf("1:1") }
        var rotation by remember { mutableFloatStateOf(0f) }
        val preview = remember(rawPhotoBitmap, aspect, rotation) {
            cropAndRotate(rawPhotoBitmap!!, aspect, rotation)
        }
        AlertDialog(
            onDismissRequest = { showCropper = false },
            title = { Text("Crop Photo") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(220.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black),
                        contentScale = ContentScale.Fit
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("1:1", "3:4", "ORIG").forEach { a ->
                            FilterChip(selected = aspect == a, onClick = { aspect = a }, label = { Text(a, fontSize = 11.sp) })
                        }
                        IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                            Icon(Icons.Rounded.RotateRight, "Rotate")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dir = File(ctx.filesDir, "student_photos").apply { mkdirs() }
                    val out = File(dir, "adm_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(out).use { fos -> preview.compress(Bitmap.CompressFormat.JPEG, 88, fos) }
                    savedPhotoPath = out.absolutePath
                    showCropper = false
                    Toast.makeText(ctx, "Photo cropped & saved!", Toast.LENGTH_SHORT).show()
                }) { Text("Use Photo") }
            },
            dismissButton = { TextButton(onClick = { showCropper = false }) { Text("Cancel") } }
        )
    }
}

private fun cropAndRotate(src: Bitmap, aspect: String, rotation: Float): Bitmap {
    val matrix = Matrix().apply { postRotate(rotation) }
    val rotated = if (rotation != 0f) Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true) else src
    if (aspect == "ORIG") return rotated
    val targetRatio = if (aspect == "1:1") 1f else 0.75f
    val w = rotated.width
    val h = rotated.height
    val curRatio = w.toFloat() / h.toFloat()
    val (cw, ch) = if (curRatio > targetRatio) {
        (h * targetRatio).toInt() to h
    } else {
        w to (w / targetRatio).toInt()
    }
    val x = ((w - cw) / 2).coerceAtLeast(0)
    val y = ((h - ch) / 2).coerceAtLeast(0)
    return Bitmap.createBitmap(rotated, x, y, cw.coerceAtMost(w - x), ch.coerceAtMost(h - y))
}

@Composable
private fun CollapsibleBlock(title: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth().clickable { onToggle() }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
            if (expanded) content()
        }
    }
}

@Composable
private fun ReviewHeader(title: String, onEdit: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontWeight = FontWeight.ExtraBold, color = CcstColors.RoyalBlue)
        TextButton(onClick = onEdit) { Text("Edit") }
    }
}
