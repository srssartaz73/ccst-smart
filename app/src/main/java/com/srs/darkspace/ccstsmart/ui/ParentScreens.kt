package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ParentHomeScreen(
    snapshot: SchoolSnapshot,
    isHindi: Boolean,
    onUpdate: (SchoolSnapshot) -> Unit,
    remoteConfig: ParentViewConfig = CcstRemoteConfig.loadParentViewConfig(LocalContext.current)
) {
    val ctx = LocalContext.current
    val isRoyalDark = remoteConfig.themeMode == "ROYAL_BLACK_GOLD"
    val bg = if (isRoyalDark) CcstColors.DarkBackground else CcstColors.Background
    val cardBg = if (isRoyalDark) CcstColors.DarkSurface else Color.White
    val txtMain = if (isRoyalDark) Color(0xFFF8FAFC) else CcstColors.TextPrimary
    val txtSub = if (isRoyalDark) Color(0xFFC4C9D4) else CcstColors.TextSecondary
    val accent = if (isRoyalDark) CcstColors.Gold else CcstColors.NavyDeep
    val borderCol = if (isRoyalDark) CcstColors.DarkBorder else CcstColors.Border
    val fs = remoteConfig.fontScale

    var selectedClass by remember { mutableStateOf("All") }
    var selectedDateIso by remember { mutableStateOf(CcstRepository.todayIso()) }
    var expandFullCal by remember { mutableStateOf(false) }
    var linkedPhone by remember { mutableStateOf(CcstRemoteConfig.getLinkedParentPhone(ctx)) }
    var showPhoneDialog by remember { mutableStateOf(false) }

    val classOptions = listOf("All") + SchoolConstants.CLASSES
    val myStudents = remember(snapshot.students, linkedPhone) {
        if (linkedPhone.length >= 10) {
            snapshot.students.filter { it.phone.filter { c -> c.isDigit() }.takeLast(10) == linkedPhone }
        } else emptyList()
    }

    val hwForClass = remember(snapshot.dailyHomework, selectedClass) {
        if (selectedClass == "All") snapshot.dailyHomework else snapshot.dailyHomework.filter { it.className.equals(selectedClass, ignoreCase = true) }
    }
    val hwDates = remember(hwForClass) { hwForClass.map { it.dateIso }.toSet() }
    val activeCard = remember(hwForClass, selectedDateIso) {
        hwForClass.firstOrNull { it.dateIso == selectedDateIso } ?: hwForClass.firstOrNull()
    }
    LaunchedEffect(activeCard?.id, linkedPhone) {
        val viewer = if (linkedPhone.length >= 10) linkedPhone else "anon_${CcstAuthManager.getDeviceId(ctx).takeLast(6)}"
        activeCard?.let { card ->
            CcstNotificationHelper.markItemOpened(ctx, card.id)
            CcstReadReceipts.recordSeen(ctx, card.id, viewer)
        }
        snapshot.notices.take(5).forEach { n ->
            CcstNotificationHelper.markItemOpened(ctx, n.id)
            CcstReadReceipts.recordSeen(ctx, n.id, viewer)
        }
    }

    // Compact 7-day strip centered around today
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val dayShortFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val numFmt = remember { SimpleDateFormat("d", Locale.getDefault()) }
    val weekDates = remember {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -5)
        (0..6).map {
            val d = c.time
            val triple = Triple(isoFmt.format(d), dayShortFmt.format(d), numFmt.format(d))
            c.add(Calendar.DAY_OF_YEAR, 1)
            triple
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(bg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Branded Remote-Editable Welcome Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isRoyalDark) Brush.horizontalGradient(listOf(Color(0xFF1A160C), Color(0xFF2B2210)))
                        else Brush.horizontalGradient(listOf(CcstColors.NavyDeep, CcstColors.RoyalBlue))
                    )
                    .border(1.dp, if (isRoyalDark) CcstColors.Gold else Color.Transparent, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(remoteConfig.bannerTitle, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (15.5 * fs).sp)
                    Spacer(Modifier.height(2.dp))
                    Text(remoteConfig.bannerSub, color = CcstColors.GoldBright, fontSize = (11.5 * fs).sp)
                }
            }
        }

        // Optional Parent Phone Link (Privacy Guard)
        if (remoteConfig.showFeeCard) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth().clickable { showPhoneDialog = true }
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (linkedPhone.length >= 10) "Linked Mobile: $linkedPhone (${myStudents.size} child)"
                                else "Link mobile number (optional)",
                                color = txtMain,
                                fontWeight = FontWeight.Bold,
                                fontSize = (12.5 * fs).sp
                            )
                            Text(
                                if (linkedPhone.length >= 10) "Showing only your child's private fees & notices"
                                else "Enter registered phone to see private fees (tap here)",
                                color = txtSub,
                                fontSize = (10.5 * fs).sp
                            )
                        }
                        Icon(if (linkedPhone.length >= 10) Icons.Rounded.VerifiedUser else Icons.Rounded.PhoneAndroid, null, tint = accent)
                    }
                }
            }

            // ONLY show matched student's private fee card (ZERO leak to strangers!)
            items(myStudents) { st ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${st.name} · ${st.className}", color = txtMain, fontWeight = FontWeight.ExtraBold, fontSize = (14.5 * fs).sp)
                            Text("Paid ₹${st.feePaid} · Due ₹${st.feeDue}", color = if (st.feeDue > 0) CcstColors.Danger else CcstColors.Success, fontWeight = FontWeight.Bold, fontSize = (12.5 * fs).sp)
                            Text("Dress: ${st.dressStatus} · Books: ${st.bookStatus}", color = txtSub, fontSize = (11 * fs).sp)
                        }
                        OutlinedButton(onClick = {
                            CcstPdfGenerator.exportReceiptPdf(
                                ctx = ctx,
                                title = "STUDENT FEE RECEIPT",
                                subtitle = "${st.name} (${st.className} · Roll ${st.rollNo})",
                                rows = listOf(
                                    "Guardian" to st.guardianName,
                                    "Phone" to st.phone,
                                    "Dress Status" to st.dressStatus,
                                    "Books Status" to st.bookStatus,
                                    "Fee Paid" to "₹${st.feePaid}"
                                ),
                                totalLabel = "BALANCE DUE",
                                totalValue = "₹${st.feeDue}"
                            )
                        }, shape = RoundedCornerShape(10.dp)) { Text("PDF", fontSize = 12.sp) }
                    }
                }
            }
        }

        // Homework Section + Compact 7-Day Date Strip
        if (remoteConfig.showHomework) {
            item {
                Text(if (isHindi) "दैनिक गृहकार्य डायरी" else "Daily Homework Diary", color = txtMain, fontWeight = FontWeight.ExtraBold, fontSize = (16 * fs).sp)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(classOptions) { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls, fontSize = 11.sp) })
                    }
                }
            }

            if (remoteConfig.showCalendar) {
                item {
                    Surface(shape = RoundedCornerShape(16.dp), color = cardBg, border = BorderStroke(1.dp, borderCol)) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Quick Date Picker", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = txtSub)
                                Text(
                                    if (expandFullCal) "Compact ▴" else "More dates ▾",
                                    fontSize = 11.sp,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { expandFullCal = !expandFullCal }
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                weekDates.forEach { (iso, dayName, dayNum) ->
                                    val selected = iso == selectedDateIso
                                    val hasHw = iso in hwDates
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) accent else Color.Transparent)
                                            .clickable { selectedDateIso = iso }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(dayName.take(2), fontSize = 9.5.sp, color = if (selected) (if (isRoyalDark) Color.Black else Color.White) else txtSub)
                                        Text(dayNum, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = if (selected) (if (isRoyalDark) Color.Black else Color.White) else txtMain)
                                        Box(
                                            modifier = Modifier.size(5.dp).clip(CircleShape)
                                                .background(if (hasHw) CcstColors.GoldBright else Color.Transparent)
                                        )
                                    }
                                }
                            }
                            if (expandFullCal) {
                                Spacer(Modifier.height(8.dp))
                                val recentDates = hwForClass.map { it.dateIso to it.displayDate }.distinct().take(10)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(recentDates) { (iso, lbl) ->
                                        AssistChip(onClick = { selectedDateIso = iso }, label = { Text(lbl, fontSize = 10.5.sp) })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeCard != null) {
                item {
                    CombinedHomeworkDiaryCard(
                        card = activeCard,
                        style = remoteConfig.homeworkStyle,
                        showThought = remoteConfig.showThought,
                        showTip = remoteConfig.showTip,
                        isRoyalDark = isRoyalDark,
                        fontScale = fs,
                        onShare = {
                            val lines = activeCard.items.joinToString("\n") { "• ${it.subject}: ${it.detail}" }
                            CcstRepository.shareText(ctx, "${SchoolConstants.SCHOOL_NAME}\n${activeCard.className} — ${activeCard.displayDate}\n\n$lines")
                        }
                    )
                }
            }
        }

        // Notice Board (Public notices + targeted private notices for linkedPhone)
        if (remoteConfig.showNotices) {
            val visibleNotices = snapshot.notices.filter { n ->
                n.targetAudience == "ALL" || n.targetPhone.isBlank() ||
                    (linkedPhone.length >= 10 && n.targetPhone.filter { it.isDigit() }.takeLast(10) == linkedPhone)
            }
            item {
                Text(if (isHindi) "सूचना पट्ट एवं कार्यक्रम" else "Notice Board & Events", color = txtMain, fontWeight = FontWeight.ExtraBold, fontSize = (16 * fs).sp)
            }
            items(visibleNotices) { n ->
                val isEvent = n.category.equals("Event", ignoreCase = true)
                val nBg = when {
                    isRoyalDark -> CcstColors.DarkSurface
                    isEvent -> CcstColors.GoldSoft
                    else -> Color.White
                }
                val nTitleCol = if (isRoyalDark) CcstColors.GoldBright else CcstColors.NavyDeep
                val nBodyCol = if (isRoyalDark) Color(0xFFE2E8F0) else CcstColors.TextPrimary
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = nBg,
                    border = BorderStroke(1.dp, if (isEvent) CcstColors.Gold else borderCol),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, color = nTitleCol, fontWeight = FontWeight.ExtraBold, fontSize = (14 * fs).sp, modifier = Modifier.weight(1f))
                            Text(n.date, color = txtSub, fontSize = (10.5 * fs).sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(n.body, color = nBodyCol, fontSize = (12.5 * fs).sp, lineHeight = 18.sp)
                    }
                }
            }
        }

        if (remoteConfig.showTimings) {
            item {
                Text(SchoolConstants.SCHOOL_TIMINGS, color = txtSub, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    if (showPhoneDialog) {
        var phoneInput by remember { mutableStateOf(linkedPhone) }
        AlertDialog(
            onDismissRequest = { showPhoneDialog = false },
            title = { Text("Link Parent Mobile (Optional)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Enter the mobile number given at admission to view your child's private fees & notices. Leave blank for public view.", fontSize = 12.sp, color = CcstColors.TextSecondary)
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("10-digit Mobile Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    CcstRemoteConfig.saveLinkedParentPhone(ctx, phoneInput)
                    linkedPhone = phoneInput
                    showPhoneDialog = false
                    Toast.makeText(ctx, if (phoneInput.length == 10) "Linked $phoneInput!" else "Cleared linked number", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPhoneDialog = false }) { Text("Skip") } }
        )
    }
}

@Composable
fun CombinedHomeworkDiaryCard(
    card: DailyHomeworkCard,
    style: HomeworkStyle = HomeworkStyle.MODERN_CARD,
    showThought: Boolean = true,
    showTip: Boolean = true,
    isRoyalDark: Boolean = false,
    fontScale: Float = 1.0f,
    onShare: () -> Unit
) {
    val bg = if (isRoyalDark) CcstColors.DarkSurface else Color.White
    val txtMain = if (isRoyalDark) Color(0xFFF8FAFC) else CcstColors.TextPrimary
    val borderCol = when {
        style == HomeworkStyle.ROYAL_BORDER -> CcstColors.Gold
        isRoyalDark -> CcstColors.DarkBorder
        else -> CcstColors.NavyDeep.copy(alpha = 0.2f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = BorderStroke(if (style == HomeworkStyle.ROYAL_BORDER) 2.dp else 1.dp, borderCol),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("${card.className} · ${card.displayDate}", color = if (isRoyalDark) CcstColors.GoldBright else CcstColors.NavyDeep, fontWeight = FontWeight.ExtraBold, fontSize = (15 * fontScale).sp)
                    Text(card.dayName, fontSize = 11.sp, color = CcstColors.TextSecondary)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, "Share", tint = if (isRoyalDark) CcstColors.Gold else CcstColors.RoyalBlue)
                }
            }
            if (showThought && card.thought.isNotBlank()) {
                Text("\"${card.thought}\"", fontSize = (11.5 * fontScale).sp, color = if (isRoyalDark) CcstColors.GoldBright else CcstColors.RoyalBlue, fontWeight = FontWeight.Medium)
            }
            if (style == HomeworkStyle.SIMPLE_TEXT) {
                val plain = card.items.joinToString("\n") { "• ${it.subject}: ${it.detail}" }
                Text(plain, color = txtMain, fontSize = (13 * fontScale).sp, lineHeight = 20.sp)
            } else {
                card.items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isRoyalDark) CcstColors.DarkSurfaceAlt else CcstColors.NavySoft)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(item.subject, fontWeight = FontWeight.ExtraBold, fontSize = (12 * fontScale).sp, color = if (isRoyalDark) CcstColors.GoldBright else CcstColors.NavyDeep, modifier = Modifier.width(82.dp))
                        Text(item.detail, fontSize = (12.5 * fontScale).sp, color = txtMain, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (showTip && card.tip.isNotBlank()) {
                Surface(
                    color = if (isRoyalDark) CcstColors.DarkGoldSoft else CcstColors.GoldSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Tip: ${card.tip}",
                        fontSize = (11.5 * fontScale).sp,
                        color = if (isRoyalDark) CcstColors.GoldBright else CcstColors.TextPrimary,
                        modifier = Modifier.padding(9.dp)
                    )
                }
            }
        }
    }
}
