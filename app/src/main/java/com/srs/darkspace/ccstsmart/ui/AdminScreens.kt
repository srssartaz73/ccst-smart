package com.srs.darkspace.ccstsmart.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors

@Composable
fun AdminDashboardScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var selectedDept by remember { mutableStateOf<DeptType?>(null) }
    var showAddEntry by remember { mutableStateOf<DeptType?>(null) }

    val totalIncome = snapshot.deptRecords.sumOf { it.income }
    val totalDeptExpense = snapshot.deptRecords.sumOf { it.expense }
    val totalSalaryPaid = snapshot.teachers.filter { it.isPaid }.sumOf { it.monthlySalary - it.advanceCut }
    val totalSalaryPending = snapshot.teachers.filter { !it.isPaid }.sumOf { it.monthlySalary - it.advanceCut }
    val totalExpense = totalDeptExpense + totalSalaryPaid
    val netProfit = totalIncome - totalExpense
    val totalDue = snapshot.deptRecords.sumOf { it.due }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Money & Profit Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(listOf(CcstColors.NavyDeep, CcstColors.NavyMid))
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = CcstColors.GoldBright, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isHindi) "कुल आय एवं लाभ डैशबोर्ड" else "Master Money & Profit",
                            color = CcstColors.GoldBright,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "₹$netProfit",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (isHindi) "शुद्ध लाभ (बचा हुआ)" else "Net Profit (Income − Paid Expenses)",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.5.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MiniStat("Income", "₹$totalIncome", CcstColors.GoldBright)
                        MiniStat("Expense", "₹$totalExpense", Color(0xFFFCA5A5))
                        MiniStat("Due", "₹$totalDue", Color(0xFFFDE68A))
                    }
                    if (totalSalaryPending > 0) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White.copy(alpha = 0.12f)
                        ) {
                            Text(
                                "Pending Staff Salary: ₹$totalSalaryPending",
                                color = Color(0xFFFDE68A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                if (isHindi) "विभाग (समस्या · समाधान · लाभ)" else "Departments (Problem · Solution · Profit)",
                color = CcstColors.NavyDeep,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // 5 Department Cards
        items(DeptType.values().toList()) { dept ->
            val items = snapshot.deptRecords.filter { it.dept == dept }
            val inc = items.sumOf { it.income }
            val exp = items.sumOf { it.expense }
            val due = items.sumOf { it.due }
            val profit = inc - exp
            val icon = when (dept) {
                DeptType.ADMISSION -> Icons.Rounded.PersonAdd
                DeptType.FEES -> Icons.Rounded.Payments
                DeptType.DRESS -> Icons.Rounded.Checkroom
                DeptType.BOOKS -> Icons.Rounded.MenuBook
                DeptType.EXAM -> Icons.Rounded.EventNote
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedDept = if (selectedDept == dept) null else dept },
                shape = RoundedCornerShape(16.dp),
                color = CcstColors.Surface,
                border = BorderStroke(1.dp, if (selectedDept == dept) CcstColors.NavyDeep else CcstColors.Border)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CcstColors.NavySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = CcstColors.NavyDeep, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isHindi) dept.titleHi else dept.titleEn, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CcstColors.TextPrimary)
                            Text("Income ₹$inc · Exp ₹$exp · Due ₹$due", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (profit >= 0) CcstColors.SuccessSoft else CcstColors.DangerSoft
                        ) {
                            Text(
                                "₹$profit",
                                color = if (profit >= 0) CcstColors.Success else CcstColors.Danger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Problem / Solution / Profit strip
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadgeChip("Problem", if (due > 0) "₹$due Due" else "Clear", if (due > 0) CcstColors.Warning else CcstColors.Success, Modifier.weight(1f))
                        BadgeChip("Solution", dept.defaultSolution, CcstColors.NavyDeep, Modifier.weight(1.4f))
                    }

                    if (selectedDept == dept) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = CcstColors.Border)
                        Spacer(Modifier.height(8.dp))
                        items.forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${rec.className} · ${rec.note}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                                }
                                TextButton(onClick = {
                                    CcstPdfGenerator.exportReceiptPdf(
                                        ctx,
                                        title = "${dept.titleEn} Summary",
                                        subtitle = rec.title,
                                        rows = listOf(
                                            "Department" to dept.titleEn,
                                            "Class" to rec.className,
                                            "Income Collected" to "₹${rec.income}",
                                            "Expense / Cost" to "₹${rec.expense}",
                                            "Pending Due" to "₹${rec.due}",
                                            "Note" to rec.note
                                        ),
                                        totalLabel = "NET PROFIT",
                                        totalValue = "₹${rec.income - rec.expense}"
                                    )
                                }) {
                                    Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Button(
                            onClick = { showAddEntry = dept },
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add ${dept.titleEn} Entry")
                        }
                    }
                }
            }
        }
    }

    showAddEntry?.let { dept ->
        AddDeptEntryDialog(
            dept = dept,
            onDismiss = { showAddEntry = null },
            onSave = { rec ->
                onUpdate(snapshot.copy(deptRecords = listOf(rec) + snapshot.deptRecords))
                showAddEntry = null
            }
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun BadgeChip(tag: String, text: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.08f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(tag.uppercase(), color = tint, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            Text(text, color = CcstColors.TextPrimary, fontSize = 10.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun AddDeptEntryDialog(dept: DeptType, onDismiss: () -> Unit, onSave: (DeptRecord) -> Unit) {
    var title by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("All Classes") }
    var income by remember { mutableStateOf("") }
    var expense by remember { mutableStateOf("") }
    var due by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add ${dept.titleEn} Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title / Item") }, singleLine = true)
                OutlinedTextField(className, { className = it }, label = { Text("Class") }, singleLine = true)
                OutlinedTextField(income, { income = it }, label = { Text("Income (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(expense, { expense = it }, label = { Text("Expense / Cost (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(due, { due = it }, label = { Text("Pending Due (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("Note / Solution") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            DeptRecord(
                                id = "d_${System.currentTimeMillis()}",
                                dept = dept,
                                title = title.trim(),
                                className = className.ifBlank { "All" },
                                income = income.toIntOrNull() ?: 0,
                                expense = expense.toIntOrNull() ?: 0,
                                due = due.toIntOrNull() ?: 0,
                                isPaid = (due.toIntOrNull() ?: 0) == 0,
                                note = note.trim(),
                                date = CcstRepository.todayStr()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminTeachersScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (isHindi) "शिक्षक और वेतन (Payroll)" else "Teachers & Payroll", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep)
                    Text("${snapshot.teachers.size} Staff Members", fontSize = 12.sp, color = CcstColors.TextSecondary)
                }
                Button(
                    onClick = { showAdd = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }

        items(snapshot.teachers, key = { it.id }) { t ->
            val net = t.monthlySalary - t.advanceCut
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CcstColors.Surface,
                border = BorderStroke(1.dp, CcstColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(CcstColors.NavySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(t.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep, fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${t.role} · ${t.assignedClass}", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (t.isPaid) CcstColors.SuccessSoft else CcstColors.WarningSoft,
                            modifier = Modifier.clickable {
                                val updated = snapshot.teachers.map { if (it.id == t.id) it.copy(isPaid = !it.isPaid) else it }
                                onUpdate(snapshot.copy(teachers = updated))
                            }
                        ) {
                            Text(
                                if (t.isPaid) "PAID" else "PENDING",
                                color = if (t.isPaid) CcstColors.Success else CcstColors.Warning,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Salary: ₹${t.monthlySalary}  |  Cut: ₹${t.advanceCut}  |  Net: ₹$net", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        OutlinedButton(
                            onClick = {
                                CcstPdfGenerator.exportReceiptPdf(
                                    ctx,
                                    title = "SALARY SLIP — ${t.monthLabel}",
                                    subtitle = "Staff: ${t.name} (${t.assignedClass})",
                                    rows = listOf(
                                        "Designation" to t.role,
                                        "Phone" to t.phone,
                                        "Monthly Salary" to "₹${t.monthlySalary}",
                                        "Advance / Deduction" to "₹${t.advanceCut}",
                                        "Status" to if (t.isPaid) "PAID" else "PENDING"
                                    ),
                                    totalLabel = "NET PAYABLE",
                                    totalValue = "₹$net"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Slip PDF", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("") }
        var cls by remember { mutableStateOf("Class 1") }
        var phone by remember { mutableStateOf("") }
        var salary by remember { mutableStateOf("8000") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Teacher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Teacher Name") }, singleLine = true)
                    OutlinedTextField(role, { role = it }, label = { Text("Subjects / Role") }, singleLine = true)
                    OutlinedTextField(cls, { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(salary, { salary = it }, label = { Text("Monthly Salary (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val t = TeacherEntry("t_${System.currentTimeMillis()}", name.trim(), role.ifBlank { "Teacher" }, cls.ifBlank { "All" }, phone.trim(), salary.toIntOrNull() ?: 8000, 0, false, "Dec 2026")
                            onUpdate(snapshot.copy(teachers = snapshot.teachers + t))
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminStudentsScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val filtered = snapshot.students.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true) || it.className.contains(query, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isHindi) "छात्र निर्देशिका" else "Students Directory", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep, modifier = Modifier.weight(1f))
                Button(onClick = { showAdd = true }, colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search student or class...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.id }) { st ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CcstColors.Surface,
                border = BorderStroke(1.dp, CcstColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${st.name} (${st.className})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Roll ${st.rollNo} · Guardian: ${st.guardianName}", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                            Text("Dress: ${st.dressStatus} · Books: ${st.bookStatus}", fontSize = 11.sp, color = CcstColors.NavyMid)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (st.feeDue == 0) CcstColors.SuccessSoft else CcstColors.DangerSoft
                        ) {
                            Text(
                                if (st.feeDue == 0) "PAID" else "Due ₹${st.feeDue}",
                                color = if (st.feeDue == 0) CcstColors.Success else CcstColors.Danger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallActionBtn("Call", Icons.Rounded.Call, CcstColors.NavyDeep) { CcstRepository.dialNumber(ctx, st.phone) }
                        SmallActionBtn("WhatsApp", Icons.Rounded.Chat, CcstColors.WhatsApp) {
                            CcstRepository.openWhatsApp(ctx, st.phone, "CCST Update for ${st.name} (${st.className}): Fee Due ₹${st.feeDue}.")
                        }
                        SmallActionBtn("Receipt PDF", Icons.Rounded.PictureAsPdf, CcstColors.Warning) {
                            CcstPdfGenerator.exportReceiptPdf(
                                ctx,
                                title = "STUDENT FEE RECEIPT",
                                subtitle = "${st.name} · ${st.className} · Roll ${st.rollNo}",
                                rows = listOf(
                                    "Guardian" to st.guardianName,
                                    "Phone" to st.phone,
                                    "Fee Paid" to "₹${st.feePaid}",
                                    "Fee Due" to "₹${st.feeDue}",
                                    "Dress Status" to st.dressStatus,
                                    "Books Status" to st.bookStatus
                                ),
                                totalLabel = "BALANCE DUE",
                                totalValue = "₹${st.feeDue}"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var cls by remember { mutableStateOf("UKG") }
        var roll by remember { mutableStateOf("01") }
        var guardian by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("500") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Student") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(cls, { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(roll, { roll = it }, label = { Text("Roll No") }, singleLine = true)
                    OutlinedTextField(guardian, { guardian = it }, label = { Text("Guardian Name") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                    OutlinedTextField(due, { due = it }, label = { Text("Fee Due (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val st = StudentEntry("s_${System.currentTimeMillis()}", roll, name.trim(), cls, guardian.ifBlank { "Parent" }, phone.trim(), 0, due.toIntOrNull() ?: 0, "Pending", "Pending")
                            onUpdate(snapshot.copy(students = listOf(st) + snapshot.students))
                            showAdd = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SmallActionBtn(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.1f),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}
