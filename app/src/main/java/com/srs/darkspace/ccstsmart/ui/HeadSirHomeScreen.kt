package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import kotlinx.coroutines.launch

@Composable
fun HeadSirHomeScreen(
    snapshot: SchoolSnapshot,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenQuickSetup: () -> Unit,
    onBackToParentView: () -> Unit,
    onOpenTeacherPreview: () -> Unit = {},
    onConfigPublished: (ParentViewConfig) -> Unit = {},
    onUpdate: (SchoolSnapshot) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Home, 1=Notices, 2=Reports, 3=Customize, 4=More
    var showAdmissionWizard by remember { mutableStateOf(false) }
    var showBulkImport by remember { mutableStateOf(false) }
    var showStudentDirectory by remember { mutableStateOf(false) }
    var showDriverMap by remember { mutableStateOf(false) }
    var showViewSwitcher by remember { mutableStateOf(false) }
    var showAiCenter by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    if (showAdmissionWizard) {
        AdmissionWizardScreen(
            snapshot = snapshot,
            onBack = { showAdmissionWizard = false },
            onSaved = { updated, _ -> onUpdate(updated) }
        )
        return
    }
    if (showBulkImport) {
        BulkImportScreen(
            snapshot = snapshot,
            onBack = { showBulkImport = false },
            onImportComplete = { updated -> onUpdate(updated) }
        )
        return
    }
    if (showAiCenter) {
        CcstAiScreen(
            snapshot = snapshot,
            onBack = { showAiCenter = false },
            onUpdateSnapshot = onUpdate,
            onConfigPublished = onConfigPublished
        )
        return
    }
    if (showDriverMap) {
        HeadSirDriverMapScreen(onBack = { showDriverMap = false })
        return
    }
    if (showStudentDirectory) {
        StudentDirectoryScreen(
            snapshot = snapshot,
            onBack = { showStudentDirectory = false },
            onAddStudent = {
                showStudentDirectory = false
                showAdmissionWizard = true
            },
            onUpdate = { onUpdate(it) }
        )
        return
    }

    Scaffold(
        topBar = {
            Surface(color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showViewSwitcher = true }) {
                        Icon(Icons.Rounded.Menu, "Menu", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Children Convent School",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            maxLines = 1
                        )
                        Text(
                            "Head Sir Panel · Session ${snapshot.academicSession}",
                            color = CcstColors.GoldBright,
                            fontSize = 10.5.sp
                        )
                    }
                    IconButton(onClick = { tab = 1 }) {
                        Icon(Icons.Rounded.Notifications, "Notices", tint = Color.White)
                    }
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            "Theme",
                            tint = CcstColors.GoldBright
                        )
                    }
                    IconButton(onClick = onBackToParentView) {
                        Icon(Icons.Rounded.ExitToApp, "Parent View", tint = Color.White)
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAiCenter = true },
                containerColor = CcstColors.Gold,
                contentColor = CcstColors.NavyDeep,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.AutoAwesome, "SRS Darkspace AI")
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Rounded.Home, null) }, label = { Text("Home", fontSize = 10.5.sp) })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Rounded.Campaign, null) }, label = { Text("Notices", fontSize = 10.5.sp) })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Rounded.Assessment, null) }, label = { Text("Reports", fontSize = 10.5.sp) })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Rounded.DashboardCustomize, null) }, label = { Text("Customize", fontSize = 10.5.sp) })
                NavigationBarItem(selected = tab == 4, onClick = { tab = 4 }, icon = { Icon(Icons.Rounded.GridView, null) }, label = { Text("More", fontSize = 10.5.sp) })
            }
        }
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> HeadSirDashboardTab(
                    snapshot = snapshot,
                    onGoNotices = { tab = 1 },
                    onGoReports = { tab = 2 },
                    onGoStudents = { showStudentDirectory = true },
                    onGoMore = { tab = 4 },
                    onAddStudentClick = { showAdmissionWizard = true },
                    onCollectFeeClick = {
                        Toast.makeText(ctx, "Opening Fee & Accounts summary", Toast.LENGTH_SHORT).show()
                        tab = 2
                    }
                )
                1 -> HeadSirNoticesTab(snapshot = snapshot, onUpdate = onUpdate)
                2 -> HeadSirReportsTab(snapshot = snapshot)
                3 -> ParentViewStudioTab(darkMode = darkMode, onToggleDarkMode = onToggleDarkMode, onOpenQuickSetup = onOpenQuickSetup, onConfigPublished = onConfigPublished)
                4 -> HeadSirMoreTab(snapshot = snapshot, onOpenQuickSetup = onOpenQuickSetup, onOpenBulkImport = { showBulkImport = true },
                    onOpenStudents = { showStudentDirectory = true },
                    onOpenDriverMap = { showDriverMap = true }, onOpenAiCenter = { showAiCenter = true }, onUpdate = onUpdate)
            }
        }
    }

    if (showViewSwitcher) {
        AlertDialog(
            onDismissRequest = { showViewSwitcher = false },
            title = { Text("Switch View", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ListItem(
                        headlineContent = { Text("Head Sir Dashboard", fontWeight = FontWeight.Bold) },
                        leadingContent = { Icon(Icons.Rounded.AdminPanelSettings, null, tint = CcstColors.RoyalBlue) },
                        modifier = Modifier.clickable { showViewSwitcher = false; tab = 0 }
                    )
                    ListItem(
                        headlineContent = { Text("Teacher View", fontWeight = FontWeight.Bold) },
                        leadingContent = { Icon(Icons.Rounded.Badge, null, tint = CcstColors.NavyMid) },
                        modifier = Modifier.clickable { showViewSwitcher = false; onOpenTeacherPreview() }
                    )
                    ListItem(
                        headlineContent = { Text("Parent View", fontWeight = FontWeight.Bold) },
                        leadingContent = { Icon(Icons.Rounded.FamilyRestroom, null, tint = CcstColors.Success) },
                        modifier = Modifier.clickable { showViewSwitcher = false; onBackToParentView() }
                    )
                    ListItem(
                        headlineContent = { Text("Driver Live Location", fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("Free OpenStreetMap (Head Sir Only)", fontSize = 11.sp) },
                        leadingContent = { Icon(Icons.Rounded.DirectionsBus, null, tint = CcstColors.Warning) },
                        modifier = Modifier.clickable { showViewSwitcher = false; showDriverMap = true }
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showViewSwitcher = false }) { Text("Close") } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeadSirDashboardTab(
    snapshot: SchoolSnapshot,
    onGoNotices: () -> Unit,
    onGoReports: () -> Unit,
    onGoStudents: () -> Unit,
    onGoMore: () -> Unit,
    onAddStudentClick: () -> Unit,
    onCollectFeeClick: () -> Unit
) {
    val today = CcstRepository.todayStr()
    val presentToday = snapshot.attendance.count { (k, v) -> k.startsWith("$today|") && v == "P" }
    val totalFeePaid = snapshot.students.sumOf { it.feePaid } + snapshot.deptRecords.sumOf { it.income }
    val totalDue = snapshot.students.sumOf { it.feeDue } + snapshot.deptRecords.sumOf { it.due }
    val totalExp = snapshot.deptRecords.sumOf { it.expense }
    val pagerState = rememberPagerState(pageCount = { 4 })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Highlights Carousel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(CcstColors.NavyDeep, CcstColors.RoyalBlue)))
                    .padding(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when (page) {
                                    0 -> {
                                        Text("School Highlights", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Text("Academic Session: ${snapshot.academicSession}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                                        Spacer(Modifier.height(10.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            HighlightStat("Active", "${snapshot.students.size}")
                                            HighlightStat("Teachers", "${snapshot.teachers.size}")
                                            HighlightStat("Classes", "${snapshot.classFees.size}")
                                        }
                                    }
                                    1 -> {
                                        Text("Session Accounts", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Spacer(Modifier.height(10.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                            HighlightStat("Collection", "₹$totalFeePaid", CcstColors.Success)
                                            HighlightStat("Expenses", "₹$totalExp", CcstColors.Danger)
                                            HighlightStat("Balance", "₹${totalFeePaid - totalExp}", CcstColors.RoyalBlue)
                                        }
                                    }
                                    2 -> {
                                        Text("School Notices", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            snapshot.notices.firstOrNull()?.title ?: "No notices yet",
                                            fontSize = 12.5.sp,
                                            color = CcstColors.TextSecondary
                                        )
                                        TextButton(onClick = onGoNotices) { Text("View all notices") }
                                    }
                                    else -> {
                                        Text("Pending Dues", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text("₹$totalDue", fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = CcstColors.Warning)
                                        TextButton(onClick = onGoReports) { Text("View fee report") }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(4) { i ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (pagerState.currentPage == i) CcstColors.GoldBright else Color.White.copy(alpha = 0.4f))
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Text("Quick Actions", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddStudentClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.PersonAdd, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Student", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Button(
                    onClick = onCollectFeeClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Rounded.Payments, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Collect Fee", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Student Management
        item {
            Text("Student Management", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashMetricCard("Active Students", "${snapshot.students.size}", Icons.Rounded.Groups, CcstColors.RoyalBlue, Modifier.weight(1f)) { onGoStudents() }
                DashMetricCard("Present Today", "$presentToday", Icons.Rounded.CheckCircle, CcstColors.Success, Modifier.weight(1f)) { onGoReports() }
            }
        }

        // Fees & Accounts
        item {
            Text("Fees & Accounts", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashMetricCard("Due Fees", "₹$totalDue", Icons.Rounded.AccountBalanceWallet, CcstColors.Warning, Modifier.weight(1f)) { onGoReports() }
                DashMetricCard("Fee Collection", "₹$totalFeePaid", Icons.Rounded.TrendingUp, CcstColors.Success, Modifier.weight(1f)) { onGoReports() }
            }
        }

        // Teachers & Staff
        item {
            Text("Teachers & Staff", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashMetricCard("Teachers", "${snapshot.teachers.size}", Icons.Rounded.Badge, CcstColors.NavyMid, Modifier.weight(1f)) { onGoMore() }
                DashMetricCard("Locked Phones", "${snapshot.teachers.count { it.boundDeviceId.isNotBlank() }}", Icons.Rounded.PhoneAndroid, CcstColors.Danger, Modifier.weight(1f)) { onGoMore() }
            }
        }

        // Classes & Learning
        item {
            Text("Classes & Learning", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DashMetricCard("Classes", "${snapshot.classFees.size}", Icons.Rounded.Class, CcstColors.RoyalBlue, Modifier.weight(1f)) { onGoMore() }
                DashMetricCard("Homework Cards", "${snapshot.dailyHomework.size}", Icons.Rounded.MenuBook, CcstColors.Gold, Modifier.weight(1f)) { onGoNotices() }
            }
        }
    }
}

@Composable
private fun HighlightStat(label: String, value: String, color: Color = CcstColors.RoyalBlue) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = color)
        Text(label, fontSize = 10.5.sp, color = CcstColors.TextSecondary)
    }
}

@Composable
private fun DashMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 11.5.sp, color = CcstColors.TextSecondary, maxLines = 1)
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = tint)
        }
    }
}

@Composable
private fun HeadSirNoticesTab(snapshot: SchoolSnapshot, onUpdate: (SchoolSnapshot) -> Unit) {
    val ctx = LocalContext.current
    var showAdd by remember { mutableStateOf(false) }
    var receiptsMap by remember { mutableStateOf<Map<String, Set<String>>>(emptyMap()) }
    var viewingReceiptsFor by remember { mutableStateOf<NoticeEntry?>(null) }

    LaunchedEffect(Unit) {
        receiptsMap = CcstReadReceipts.fetchAllReceipts(ctx)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = { showAdd = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New Notice", fontWeight = FontWeight.Bold)
            }
        }
        items(snapshot.notices) { n ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(n.category, fontSize = 10.5.sp, color = CcstColors.RoyalBlue, fontWeight = FontWeight.Bold)
                        Text(n.date, fontSize = 10.5.sp, color = CcstColors.TextSecondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(n.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(n.body, fontSize = 12.5.sp, color = CcstColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    val safeId = CcstReadReceipts.safeKey(n.id)
                    val seenCount = receiptsMap[safeId]?.size ?: 0
                    TextButton(
                        onClick = { viewingReceiptsFor = n },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.DoneAll, null, tint = CcstColors.Success, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Seen $seenCount / ${snapshot.students.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CcstColors.Success)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("General") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Publish Notice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("General", "Holiday", "Exam", "Event").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 10.5.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        val n = NoticeEntry("n_${System.currentTimeMillis()}", title.trim(), body.trim(), CcstRepository.todayStr(), category)
                        onUpdate(snapshot.copy(notices = listOf(n) + snapshot.notices))
                        Toast.makeText(ctx, "Notice published!", Toast.LENGTH_SHORT).show()
                        showAdd = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }

    viewingReceiptsFor?.let { n ->
        val safeId = CcstReadReceipts.safeKey(n.id)
        val viewers = receiptsMap[safeId]?.toList()?.sorted() ?: emptyList()
        AlertDialog(
            onDismissRequest = { viewingReceiptsFor = null },
            title = { Text("Seen By (${viewers.size})") },
            text = {
                Text(
                    if (viewers.isEmpty()) "No parent read receipts yet. (Enable Firebase Sync URL in More tab for live cross-phone receipts.)"
                    else viewers.take(30).joinToString(", "),
                    fontSize = 12.5.sp
                )
            },
            confirmButton = { TextButton(onClick = { viewingReceiptsFor = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun HeadSirReportsTab(snapshot: SchoolSnapshot) {
    val reports = listOf(
        "Student Report" to "${snapshot.students.size} students",
        "Attendance Report" to "${snapshot.attendance.size} entries",
        "Fee Collection" to "₹${snapshot.students.sumOf { it.feePaid }}",
        "Outstanding Fees" to "₹${snapshot.students.sumOf { it.feeDue }}",
        "Expense Report" to "₹${snapshot.deptRecords.sumOf { it.expense }}",
        "Salary Report" to "₹${snapshot.teachers.sumOf { it.monthlySalary - it.advanceCut }}",
        "Transport Report" to "Phase 4D",
        "Profit & Loss" to "Phase 4D"
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Reports & Analytics (${snapshot.academicSession})", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text("Full View | PDF | .xlsx export unlocks in Phase 4D", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
        }
        items(reports) { (title, stat) ->
            Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(stat, fontSize = 12.sp, color = CcstColors.RoyalBlue)
                    }
                    Icon(Icons.Rounded.Description, null, tint = CcstColors.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun HeadSirCustomizeTab(
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenQuickSetup: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Appearance & Setup", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) }
        item {
            Card(shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Dark Mode", fontWeight = FontWeight.Bold)
                        Text("Switch light / dark school theme", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                    }
                    Switch(checked = darkMode, onCheckedChange = { onToggleDarkMode() })
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable { onOpenQuickSetup() }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Tune, null, tint = CcstColors.RoyalBlue)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("School Quick Setup (Classes & Yearly Fees)", fontWeight = FontWeight.Bold)
                        Text("Configure Nursery–Class 8 sections & fees", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeadSirMoreTab(
    snapshot: SchoolSnapshot,
    onOpenQuickSetup: () -> Unit,
    onOpenBulkImport: () -> Unit,
    onOpenStudents: () -> Unit,
    onOpenDriverMap: () -> Unit,
    onOpenAiCenter: () -> Unit,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cloudUrl by remember { mutableStateOf(CcstAuthManager.getCloudUrl(ctx)) }
    var syncStatus by remember { mutableStateOf("") }
    var showAddTeacher by remember { mutableStateOf(false) }
    var editingTeacher by remember { mutableStateOf<TeacherEntry?>(null) }
    var deletingTeacher by remember { mutableStateOf<TeacherEntry?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Teacher Device Lock Manager
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Teachers & 1-Phone Lock (${snapshot.teachers.size})", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, maxLines = 1)
                            Text("Login = Username (teacher1) + Password", fontSize = 11.sp, color = CcstColors.TextSecondary)
                        }
                        Button(
                            onClick = { showAddTeacher = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontSize = 12.sp)
                        }
                    }
                    if (snapshot.teachers.size < 20) {
                        OutlinedButton(
                            onClick = {
                                val merged = CcstRepository.mergeDefaultTeachers(snapshot.teachers)
                                val added = merged.size - snapshot.teachers.size
                                onUpdate(snapshot.copy(teachers = merged))
                                Toast.makeText(ctx, if (added > 0) "Loaded $added Teacher IDs (teacher1–teacher20)!" else "All 20 Teacher IDs already loaded!", Toast.LENGTH_LONG).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.GroupAdd, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Load 20 Teacher IDs (teacher1–teacher20)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    snapshot.teachers.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        t.name + if (t.username.isNotBlank()) " (@${t.username})" else "",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        "Class: ${t.assignedClass.ifBlank { "All" }} · Pass: ${t.dobPassword}",
                                        fontSize = 11.sp,
                                        color = CcstColors.RoyalBlue,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (t.boundDeviceId.isNotBlank()) "Locked to 1 phone" else "Open (not logged in yet)",
                                        fontSize = 10.5.sp,
                                        color = if (t.boundDeviceId.isNotBlank()) CcstColors.Danger else CcstColors.Success,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (t.boundDeviceId.isNotBlank()) {
                                        IconButton(onClick = {
                                            val updated = snapshot.teachers.map {
                                                if (it.id == t.id) it.copy(boundDeviceId = "") else it
                                            }
                                            onUpdate(snapshot.copy(teachers = updated))
                                            Toast.makeText(ctx, "${t.name} device lock reset!", Toast.LENGTH_SHORT).show()
                                        }) { Icon(Icons.Rounded.LockOpen, "Reset Lock", tint = CcstColors.Warning, modifier = Modifier.size(18.dp)) }
                                    }
                                    IconButton(onClick = { editingTeacher = t }) {
                                        Icon(Icons.Rounded.Edit, "Edit", tint = CcstColors.RoyalBlue, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deletingTeacher = t }) {
                                        Icon(Icons.Rounded.Delete, "Delete", tint = CcstColors.Danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Firebase Live Sync Setup
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Firebase Live Sync (1-Phone Lock & Cloud)", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text(
                        "Paste your free Firebase Realtime Database https:// URL to sync teachers, device locks & school data across phones.",
                        fontSize = 11.sp,
                        color = CcstColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = cloudUrl,
                        onValueChange = { cloudUrl = it },
                        label = { Text("Firebase RTDB URL") },
                        placeholder = { Text("https://ccst-smart-default-rtdb.firebaseio.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = {
                            CcstAuthManager.saveCloudUrl(ctx, cloudUrl)
                            syncStatus = "URL saved!"
                        }, modifier = Modifier.weight(1f)) { Text("Save", fontSize = 11.5.sp) }
                        OutlinedButton(onClick = {
                            CcstAuthManager.saveCloudUrl(ctx, cloudUrl)
                            scope.launch {
                                val r = CcstCloudSync.pushToFirebase(ctx)
                                syncStatus = r.fold(onSuccess = { it }, onFailure = { "Error: ${it.message}" })
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Push", fontSize = 11.5.sp) }
                        OutlinedButton(onClick = {
                            CcstAuthManager.saveCloudUrl(ctx, cloudUrl)
                            scope.launch {
                                val r = CcstCloudSync.pullFromFirebase(ctx)
                                r.onSuccess { onUpdate(it); syncStatus = "Synced from cloud!" }
                                r.onFailure { syncStatus = "Error: ${it.message}" }
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Pull", fontSize = 11.5.sp) }
                    }
                    if (syncStatus.isNotBlank()) {
                        Text(syncStatus, fontSize = 11.5.sp, color = CcstColors.RoyalBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Online CCST AI Command Center
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CcstColors.NavyDeep),
                modifier = Modifier.fillMaxWidth().clickable { onOpenAiCenter() }
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = CcstColors.GoldBright)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("SRS Darkspace AI", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text("by srs.darkspace · 26+ Indian Languages", fontSize = 11.sp, color = CcstColors.GoldBright)
                    }
                }
            }
        }
        // Drivers & Bus Live Tracking
        item {
            DriversManagerCard(onOpenLiveMap = { onOpenDriverMap() })
        }
        // Quick Actions
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().clickable { onOpenStudents() }) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Groups, null, tint = CcstColors.RoyalBlue)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Manage Students (${snapshot.students.size})", fontWeight = FontWeight.Bold)
                        Text("Search, Edit, Delete, Call & Documents", fontSize = 11.sp, color = CcstColors.TextSecondary)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().clickable { onOpenBulkImport() }) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.UploadFile, null, tint = CcstColors.RoyalBlue)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Bulk Import Students (.xlsx + .zip)", fontWeight = FontWeight.Bold)
                        Text("Auto-reads multi-tab Excel & matches photos", fontSize = 11.sp, color = CcstColors.TextSecondary)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { onOpenQuickSetup() }) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Settings, null, tint = CcstColors.RoyalBlue)
                    Spacer(Modifier.width(12.dp))
                    Text("School Quick Setup (Classes & Fees)", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { CcstCloudSync.exportJsonBackup(ctx) }) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Download, null, tint = CcstColors.Success)
                    Spacer(Modifier.width(12.dp))
                    Text("Export JSON Backup", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddTeacher) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("teacher${snapshot.teachers.size + 1}") }
        var phone by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        var assignedClass by remember { mutableStateOf("UKG") }
        AlertDialog(
            onDismissRequest = { showAddTeacher = false },
            title = { Text("Add Teacher Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Teacher Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it.trim() }, label = { Text("Username (e.g. teacher21)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it.trim() },
                        label = { Text("Password (e.g. CCST4821 or DOB)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = assignedClass, onValueChange = { assignedClass = it }, label = { Text("Class Teacher Of (e.g. Nursery, LKG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (Optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && pass.isNotBlank()) {
                        val t = TeacherEntry(
                            id = "t_${System.currentTimeMillis()}",
                            name = name.trim(),
                            role = "${assignedClass.trim()} Class Teacher",
                            assignedClass = assignedClass.trim(),
                            phone = phone.trim(),
                            monthlySalary = 8000,
                            advanceCut = 0,
                            isPaid = false,
                            monthLabel = snapshot.academicSession,
                            dobPassword = pass.trim(),
                            username = username.trim()
                        )
                        onUpdate(snapshot.copy(teachers = snapshot.teachers + t))
                        Toast.makeText(ctx, "Added ${t.name}! Login: ${t.username.ifBlank { t.name }} / ${t.dobPassword}", Toast.LENGTH_LONG).show()
                        showAddTeacher = false
                    } else {
                        Toast.makeText(ctx, "Enter Teacher Name & Password", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddTeacher = false }) { Text("Cancel") } }
        )
    }

    editingTeacher?.let { t ->
        var name by remember(t.id) { mutableStateOf(t.name) }
        var username by remember(t.id) { mutableStateOf(t.username) }
        var pass by remember(t.id) { mutableStateOf(t.dobPassword) }
        var cls by remember(t.id) { mutableStateOf(t.assignedClass) }
        var phone by remember(t.id) { mutableStateOf(t.phone) }
        AlertDialog(
            onDismissRequest = { editingTeacher = null },
            title = { Text("Edit Teacher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Teacher Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it.trim() }, label = { Text("Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pass, onValueChange = { pass = it.trim() }, label = { Text("Password / DOB") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class Teacher Of (2 teachers allowed)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && pass.isNotBlank()) {
                        val updated = snapshot.teachers.map {
                            if (it.id == t.id) it.copy(
                                name = name.trim(),
                                username = username.trim(),
                                dobPassword = pass.trim(),
                                assignedClass = cls.trim(),
                                phone = phone.trim(),
                                role = "${cls.trim()} Class Teacher"
                            ) else it
                        }
                        onUpdate(snapshot.copy(teachers = updated))
                        Toast.makeText(ctx, "Teacher updated!", Toast.LENGTH_SHORT).show()
                        editingTeacher = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingTeacher = null }) { Text("Cancel") } }
        )
    }

    deletingTeacher?.let { t ->
        AlertDialog(
            onDismissRequest = { deletingTeacher = null },
            title = { Text("Delete Teacher?") },
            text = { Text("Remove ${t.name} (${t.assignedClass})? They will no longer be able to log in.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Danger),
                    onClick = {
                        onUpdate(snapshot.copy(teachers = snapshot.teachers.filterNot { it.id == t.id }))
                        Toast.makeText(ctx, "${t.name} removed", Toast.LENGTH_SHORT).show()
                        deletingTeacher = null
                    }
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { deletingTeacher = null }) { Text("Cancel") } }
        )
    }
}


@Composable
private fun DriversManagerCard(onOpenLiveMap: () -> Unit) {
    val ctx = LocalContext.current
    var drivers by remember { mutableStateOf(CcstRemoteConfig.loadDrivers(ctx)) }
    var showAdd by remember { mutableStateOf(false) }

    Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Drivers & Bus Live GPS", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text("Set Driver 4-digit PIN & track on map", fontSize = 11.sp, color = CcstColors.TextSecondary)
                }
                Button(onClick = { showAdd = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("+ Add", fontSize = 12.sp)
                }
            }
            OutlinedButton(onClick = onOpenLiveMap, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Map, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Live Driver Map (OpenStreetMap)", fontSize = 12.sp)
            }
            drivers.forEach { d ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${d.name} (${d.vehicleNo})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Route: ${d.route} · PIN: ${d.pin}", fontSize = 11.sp, color = CcstColors.TextSecondary)
                        }
                        IconButton(onClick = {
                            drivers = drivers.filterNot { it.id == d.id }
                            CcstRemoteConfig.saveDrivers(ctx, drivers)
                        }) { Icon(Icons.Rounded.Delete, "Delete", tint = CcstColors.Danger, modifier = Modifier.size(18.dp)) }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("") }
        var route by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Driver") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Driver Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vehicle, onValueChange = { vehicle = it }, label = { Text("Bus / Van No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = route, onValueChange = { route = it }, label = { Text("Route (e.g. Tulsia–New Market)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pin, onValueChange = { pin = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("4-digit PIN") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && pin.length == 4) {
                        val d = DriverEntry("drv_${System.currentTimeMillis()}", name.trim(), vehicle.trim().ifBlank { "Bus 1" }, route.trim().ifBlank { "Main" }, pin)
                        drivers = drivers + d
                        CcstRemoteConfig.saveDrivers(ctx, drivers)
                        showAdd = false
                        Toast.makeText(ctx, "Driver ${d.name} added! Login PIN: ${d.pin}", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
