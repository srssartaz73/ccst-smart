package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.R
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ParentHomeScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var selectedClass by remember { mutableStateOf("Class 4") }
    var selectedDateIso by remember { mutableStateOf(CcstRepository.todayIso()) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    val classCards = remember(snapshot.dailyHomework, selectedClass) {
        snapshot.dailyHomework.filter { it.className == selectedClass }.sortedByDescending { it.dateIso }
    }
    val hwDatesForClass = remember(classCards) { classCards.map { it.dateIso }.toSet() }
    val allHwDates = remember(snapshot.dailyHomework) { snapshot.dailyHomework.map { it.dateIso }.toSet() }

    // Active card for selected class + selected date
    val activeCard = classCards.firstOrNull { it.dateIso == selectedDateIso }
    val sampleStudent = snapshot.students.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // School Identity Card
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .border(2.dp, CcstColors.GoldBright, CircleShape)
                                .background(Color.White)
                                .padding(2.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ccst_logo),
                                contentDescription = "CCST Logo",
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Children Convent School", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text("Tulsia · ESTD 1992 · Nursery–8", color = CcstColors.GoldBright, fontSize = 11.5.sp)
                            Text(SchoolConstants.SCHOOL_TIMINGS, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { CcstRepository.dialNumber(ctx, SchoolConstants.SCHOOL_PHONE) },
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Gold),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = CcstColors.NavyDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Call Office", color = CcstColors.NavyDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { CcstRepository.openWhatsApp(ctx, SchoolConstants.SCHOOL_PHONE, "Hello CCST Office, I have a query.") },
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.WhatsApp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Chat, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Class Picker + Daily Homework Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isHindi) "दैनिक होमवर्क डायरी" else "Daily Homework Diary", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = CcstColors.NavyDeep, modifier = Modifier.weight(1f))
                TextButton(onClick = { showLeaveDialog = true }) {
                    Text("+ Leave App", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(SchoolConstants.CLASSES) { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = {
                            selectedClass = cls
                            // Auto-jump to latest available date if today has none for that class
                            val latest = snapshot.dailyHomework.filter { it.className == cls }.maxByOrNull { it.dateIso }
                            if (latest != null && snapshot.dailyHomework.none { it.className == cls && it.dateIso == selectedDateIso }) {
                                selectedDateIso = latest.dateIso
                                try { calendarMonth = YearMonth.from(LocalDate.parse(latest.dateIso)) } catch (_: Exception) {}
                            }
                        },
                        label = { Text(cls, fontSize = 11.5.sp, fontWeight = if (selectedClass == cls) FontWeight.Bold else FontWeight.Normal) }
                    )
                }
            }
        }

        // SINGLE COMBINED DAILY HOMEWORK CARD (ALL SUBJECTS IN ONE CARD!)
        item {
            if (activeCard != null) {
                CombinedHomeworkDiaryCard(
                    card = activeCard,
                    onShare = { CcstRepository.shareText(ctx, HomeworkBulkParser.toShareableText(activeCard)) }
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CcstColors.Surface,
                    border = BorderStroke(1.dp, CcstColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.EventAvailable, null, tint = CcstColors.TextSecondary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("No homework uploaded for $selectedClass", fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep, fontSize = 14.sp)
                        Text("Date: $selectedDateIso — tap a dotted date on the calendar below.", color = CcstColors.TextSecondary, fontSize = 11.5.sp, textAlign = TextAlign.Center)
                        classCards.firstOrNull()?.let { latest ->
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    selectedDateIso = latest.dateIso
                                    try { calendarMonth = YearMonth.from(LocalDate.parse(latest.dateIso)) } catch (_: Exception) {}
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("View Latest (${latest.displayDate})", fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // INTERACTIVE CALENDAR DIRECTLY BELOW HOMEWORK CARD
        item {
            HomeworkMiniCalendar(
                month = calendarMonth,
                selectedIso = selectedDateIso,
                classDates = hwDatesForClass,
                anyDates = allHwDates,
                onPrevMonth = { calendarMonth = calendarMonth.minusMonths(1) },
                onNextMonth = { calendarMonth = calendarMonth.plusMonths(1) },
                onSelectDate = { iso -> selectedDateIso = iso }
            )
        }

        // Fee Status Mini Card
        sampleStudent?.let { st ->
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${st.name} · ${st.className}", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("Paid ₹${st.feePaid} · Due ₹${st.feeDue}", fontSize = 12.sp, color = if (st.feeDue > 0) CcstColors.Danger else CcstColors.Success)
                            Text("Dress: ${st.dressStatus} · Books: ${st.bookStatus}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                        }
                        OutlinedButton(onClick = {
                            CcstPdfGenerator.exportReceiptPdf(
                                ctx,
                                title = "FEE STATUS RECEIPT",
                                subtitle = "${st.name} (${st.className})",
                                rows = listOf("Fee Paid" to "₹${st.feePaid}", "Fee Due" to "₹${st.feeDue}", "Dress" to st.dressStatus, "Books" to st.bookStatus),
                                totalLabel = "PENDING DUE",
                                totalValue = "₹${st.feeDue}"
                            )
                        }) { Text("PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp) }
                    }
                }
            }
        }

        // Notice Board
        item {
            Text(if (isHindi) "सूचना पट्ट एवं कार्यक्रम" else "Notice Board & Events", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyDeep, modifier = Modifier.padding(top = 4.dp))
        }
        items(snapshot.notices, key = { it.id }) { n ->
            Surface(shape = RoundedCornerShape(14.dp), color = if (n.category == "Event") CcstColors.GoldSoft else CcstColors.Surface, border = BorderStroke(1.dp, if (n.category == "Event") CcstColors.Gold else CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(n.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = CcstColors.NavyDeep, modifier = Modifier.weight(1f))
                        Text(n.date, fontSize = 10.5.sp, color = CcstColors.TextSecondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(n.body, fontSize = 12.5.sp, color = CcstColors.TextPrimary)
                }
            }
        }
    }

    if (showLeaveDialog) {
        var name by remember { mutableStateOf(sampleStudent?.name ?: "") }
        var cls by remember { mutableStateOf(selectedClass) }
        var dates by remember { mutableStateOf("Tomorrow") }
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Apply for Student Leave") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Student Name") }, singleLine = true)
                    OutlinedTextField(cls, { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(dates, { dates = it }, label = { Text("Date(s)") }, singleLine = true)
                    OutlinedTextField(reason, { reason = it }, label = { Text("Reason") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && reason.isNotBlank()) {
                            val req = LeaveRequest("l_${System.currentTimeMillis()}", name.trim(), cls.trim(), reason.trim(), dates.trim(), "Pending")
                            onUpdate(snapshot.copy(leaves = listOf(req) + snapshot.leaves))
                            showLeaveDialog = false
                            Toast.makeText(ctx, "Leave application sent to Teacher!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CombinedHomeworkDiaryCard(card: DailyHomeworkCard, onShare: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CcstColors.Surface,
        border = BorderStroke(1.5.dp, CcstColors.NavyDeep.copy(alpha = 0.25f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            // Luxury Navy + Gold Card Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(CcstColors.NavyDeep, CcstColors.NavyMid)))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ccst_logo),
                        contentDescription = null,
                        modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.White).padding(1.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("CLASS: ${card.className.uppercase(Locale.getDefault())} HOMEWORK", color = CcstColors.GoldBright, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text("${card.displayDate} · ${card.dayName}", color = Color.White.copy(alpha = 0.88f), fontSize = 11.5.sp)
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = CcstColors.GoldBright, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Thought of the Day
            if (card.thought.isNotBlank()) {
                Surface(color = CcstColors.GoldSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "💡 Thought: \"${card.thought}\"",
                        color = CcstColors.NavyDeep,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // All Subjects inside the SAME card!
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                card.items.forEachIndexed { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CcstColors.NavySoft,
                            modifier = Modifier.width(86.dp)
                        ) {
                            Text(
                                item.subject,
                                color = CcstColors.NavyDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            item.detail,
                            color = CcstColors.TextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.weight(1f).padding(top = 2.dp)
                        )
                    }
                    if (idx < card.items.lastIndex) {
                        HorizontalDivider(color = CcstColors.Border.copy(alpha = 0.7f))
                    }
                }
            }

            // Parenting Tip / Exam Reminder Footer
            if (card.tip.isNotBlank()) {
                Surface(
                    color = CcstColors.NavySoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "🌟 ${card.tip}",
                        color = CcstColors.NavyDeep,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeworkMiniCalendar(
    month: YearMonth,
    selectedIso: String,
    classDates: Set<String>,
    anyDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val firstDay = month.atDay(1)
    val startOffset = firstDay.dayOfWeek.value % 7 // Sun = 0
    val daysInMonth = month.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val todayIso = CcstRepository.todayIso()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CcstColors.Surface,
        border = BorderStroke(1.dp, CcstColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ChevronLeft, null, tint = CcstColors.NavyDeep)
                }
                Text(
                    "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
                    fontWeight = FontWeight.Bold,
                    color = CcstColors.NavyDeep,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onNextMonth, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.ChevronRight, null, tint = CcstColors.NavyDeep)
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                    Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CcstColors.TextSecondary)
                }
            }

            for (row in 0 until (totalCells / 7)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val idx = row * 7 + col
                        val dayNum = idx - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val dateObj = month.atDay(dayNum)
                            val iso = dateObj.toString()
                            val isSelected = iso == selectedIso
                            val hasClassHw = classDates.contains(iso)
                            val hasAnyHw = anyDates.contains(iso)
                            val isToday = iso == todayIso
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> CcstColors.NavyDeep
                                            isToday -> CcstColors.GoldSoft
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { onSelectDate(iso) }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "$dayNum",
                                    color = if (isSelected) Color.White else CcstColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected || hasClassHw || isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasClassHw && isSelected -> CcstColors.GoldBright
                                                hasClassHw -> CcstColors.Gold
                                                hasAnyHw -> CcstColors.NavyMid.copy(alpha = 0.35f)
                                                else -> Color.Transparent
                                            }
                                        )
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(CcstColors.Gold))
                Spacer(Modifier.width(4.dp))
                Text("Homework available", fontSize = 10.sp, color = CcstColors.TextSecondary)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Jump to Today",
                    fontSize = 10.5.sp,
                    color = CcstColors.NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onSelectDate(todayIso) }
                )
            }
        }
    }
}
