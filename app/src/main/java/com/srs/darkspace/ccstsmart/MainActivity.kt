package com.srs.darkspace.ccstsmart

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import com.srs.darkspace.ccstsmart.ui.theme.CcstSmartTheme

private enum class AppScreen { PARENT, TEACHER, HEAD_SIR, QUICK_SETUP, DRIVER }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CcstNotificationHelper.ensureChannel(this)
        CcstUpdateJobService.schedulePeriodic(this)
        setContent {
            val ctx = LocalContext.current
            var darkMode by remember { mutableStateOf(CcstAuthManager.getDarkMode(ctx)) }
            CcstSmartTheme(darkTheme = darkMode) {
                CcstSmartApp(
                    darkMode = darkMode,
                    onToggleDarkMode = {
                        darkMode = !darkMode
                        CcstAuthManager.saveDarkMode(ctx, darkMode)
                    }
                )
            }
        }
    }
}

@Composable
fun CcstSmartApp(
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit
) {
    val ctx = LocalContext.current
    var snapshot by remember { mutableStateOf(CcstRepository.load(ctx)) }
    // App ALWAYS starts in Parent View for everyone!
    var screen by remember { mutableStateOf(AppScreen.PARENT) }
    var teacherSession by remember { mutableStateOf(CcstAuthManager.getSavedTeacherQuickSession(ctx)) }
    var adminUnlocked by remember { mutableStateOf(CcstAuthManager.isAdminUnlocked(ctx)) }
    var activeDriver by remember { mutableStateOf<DriverEntry?>(null) }
    var remoteConfig by remember { mutableStateOf(CcstRemoteConfig.loadParentViewConfig(ctx)) }
    LaunchedEffect(Unit) {
        remoteConfig = CcstRemoteConfig.pullParentViewConfig(ctx)
    }
    var showLoginDialog by remember { mutableStateOf(false) }
    var teacherTab by remember { mutableIntStateOf(0) }
    var isHindi by remember { mutableStateOf(false) }

    fun saveUpdate(updated: SchoolSnapshot) {
        snapshot = updated
        CcstRepository.save(ctx, updated)
    }

    when (screen) {
        AppScreen.QUICK_SETUP -> {
            SchoolQuickSetupScreen(
                snapshot = snapshot,
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onBack = { screen = AppScreen.HEAD_SIR },
                onSave = { updated ->
                    saveUpdate(updated)
                    Toast.makeText(ctx, "Classes & Yearly Fees saved!", Toast.LENGTH_SHORT).show()
                    screen = AppScreen.HEAD_SIR
                }
            )
            return
        }

        AppScreen.DRIVER -> {
            val drv = activeDriver
            if (drv != null) {
                DriverTripScreen(driver = drv, onBackToParent = { screen = AppScreen.PARENT })
            } else {
                screen = AppScreen.PARENT
            }
            return
        }

        AppScreen.HEAD_SIR -> {
            HeadSirHomeScreen(
                snapshot = snapshot,
                darkMode = darkMode,
                onToggleDarkMode = onToggleDarkMode,
                onOpenQuickSetup = { screen = AppScreen.QUICK_SETUP },
                onBackToParentView = { screen = AppScreen.PARENT },
                onOpenTeacherPreview = { screen = AppScreen.TEACHER },
                onConfigPublished = { remoteConfig = it },
                onUpdate = { saveUpdate(it) }
            )
            return
        }

        AppScreen.TEACHER -> {
            val activeTeacher = teacherSession
            Scaffold(
                topBar = {
                    Surface(color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { screen = AppScreen.PARENT }) {
                                Icon(Icons.Rounded.ArrowBack, "Parent View", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    activeTeacher?.displayName ?: "Teacher Panel",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    "Class: ${activeTeacher?.linkedClass?.ifBlank { "Assigned" } ?: "All"} · View Only (Add HW / Att.)",
                                    color = CcstColors.GoldBright,
                                    fontSize = 10.5.sp
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.clickable { isHindi = !isHindi }
                            ) {
                                Text(
                                    if (isHindi) "हिंदी" else "EN",
                                    color = CcstColors.GoldBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(selected = teacherTab == 0, onClick = { teacherTab = 0 }, icon = { Icon(Icons.Rounded.Checklist, null) }, label = { Text("Attendance", fontSize = 10.5.sp) })
                        NavigationBarItem(selected = teacherTab == 1, onClick = { teacherTab = 1 }, icon = { Icon(Icons.Rounded.MenuBook, null) }, label = { Text("Homework", fontSize = 10.5.sp) })
                        NavigationBarItem(selected = teacherTab == 2, onClick = { teacherTab = 2 }, icon = { Icon(Icons.Rounded.EventNote, null) }, label = { Text("Leaves", fontSize = 10.5.sp) })
                    }
                }
            ) { pad ->
                Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                    when (teacherTab) {
                        0 -> TeacherAttendanceScreen(
                            snapshot = snapshot,
                            isHindi = isHindi,
                            onUpdate = { saveUpdate(it) },
                            assignedClassOnly = activeTeacher?.linkedClass?.takeIf { it.isNotBlank() }
                        )
                        1 -> TeacherHomeworkAndMarksScreen(snapshot = snapshot, isHindi = isHindi, onUpdate = { saveUpdate(it) })
                        else -> TeacherComplaintsAndLeavesTab(snapshot = snapshot, teacherName = activeTeacher?.displayName ?: "Teacher", assignedClass = activeTeacher?.linkedClass.orEmpty(), onUpdate = { saveUpdate(it) })
                    }
                }
            }
            return
        }

        AppScreen.PARENT -> {
            Scaffold(
                topBar = {
                    Column(modifier = Modifier.background(CcstColors.NavyDeep).statusBarsPadding()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, CcstColors.GoldBright, CircleShape)
                                    .background(Color.White)
                                    .padding(1.5.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ccst_logo),
                                    contentDescription = "CCST Logo",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CCST Smart", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Children Convent School Tulsia", color = CcstColors.GoldBright, fontSize = 10.5.sp)
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.clickable { isHindi = !isHindi }
                            ) {
                                Text(
                                    if (isHindi) "हिंदी" else "EN",
                                    color = CcstColors.GoldBright,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))

                            // Corner Quick-Switch Icon (Teacher Avatar if saved, else + Teacher Login!)
                            val savedTeacher = teacherSession
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            adminUnlocked -> CcstColors.GoldBright
                                            savedTeacher != null -> CcstColors.RoyalBlue
                                            else -> Color.White.copy(alpha = 0.16f)
                                        }
                                    )
                                    .border(1.5.dp, CcstColors.GoldBright, CircleShape)
                                    .clickable {
                                        when {
                                            adminUnlocked -> screen = AppScreen.HEAD_SIR
                                            savedTeacher != null -> screen = AppScreen.TEACHER
                                            else -> showLoginDialog = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    adminUnlocked -> Icon(Icons.Rounded.AdminPanelSettings, "Head Sir", tint = CcstColors.NavyDeep, modifier = Modifier.size(20.dp))
                                    savedTeacher != null -> {
                                        val initials = savedTeacher.displayName
                                            .split(" ")
                                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                            .take(2)
                                            .joinToString("")
                                            .ifBlank { "T" }
                                        Text(initials, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                    else -> Icon(Icons.Rounded.PersonAdd, "Teacher Login", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            ) { pad ->
                Box(modifier = Modifier.fillMaxSize().padding(pad)) {
                    ParentHomeScreen(snapshot = snapshot, isHindi = isHindi, onUpdate = { saveUpdate(it) }, remoteConfig = remoteConfig)
                }
            }

            if (showLoginDialog) {
                RoleLoginDialog(
                    snapshot = snapshot,
                    onDismiss = { showLoginDialog = false },
                    onTeacherSuccess = { s, updatedSnap, boundNow ->
                        saveUpdate(updatedSnap)
                        teacherSession = s
                        showLoginDialog = false
                        screen = AppScreen.TEACHER
                        val msg = if (boundNow) "Logged in! ID locked to this phone." else "Welcome back, ${s.displayName}!"
                        Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                    },
                    onAdminSuccess = {
                        adminUnlocked = true
                        showLoginDialog = false
                        screen = if (!snapshot.quickSetupDone) AppScreen.QUICK_SETUP else AppScreen.HEAD_SIR
                    },
                    onDriverSuccess = { drv ->
                        activeDriver = drv
                        showLoginDialog = false
                        screen = AppScreen.DRIVER
                    }
                )
            }
        }
    }
}


@Composable
private fun TeacherComplaintsAndLeavesTab(
    snapshot: SchoolSnapshot,
    teacherName: String,
    assignedClass: String,
    onUpdate: (SchoolSnapshot) -> Unit
) {
    val ctx = LocalContext.current
    var showAddComplaint by remember { mutableStateOf(false) }
    val classLeaves = if (assignedClass.isNotBlank()) snapshot.leaves.filter { it.className.equals(assignedClass, ignoreCase = true) } else snapshot.leaves
    val classComplaints = if (assignedClass.isNotBlank()) snapshot.complaints.filter { it.className.equals(assignedClass, ignoreCase = true) } else snapshot.complaints

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = { showAddComplaint = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.ReportProblem, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Student Complaint / Note", fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text("Student Complaints (${classComplaints.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        items(classComplaints) { c ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${c.studentName} (${c.className})", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(c.date, fontSize = 10.5.sp, color = CcstColors.TextSecondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(c.note, fontSize = 12.5.sp)
                }
            }
        }
        item {
            Text("Leave Requests (${classLeaves.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
        items(classLeaves) { lv ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("${lv.studentName} · ${lv.className}", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    Text("${lv.reason} (${lv.dates})", fontSize = 12.sp, color = CcstColors.TextSecondary)
                    Text("Status: ${lv.status}", fontSize = 11.sp, color = CcstColors.RoyalBlue, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showAddComplaint) {
        var studentName by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddComplaint = false },
            title = { Text("Add Complaint / Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = studentName, onValueChange = { studentName = it }, label = { Text("Student Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Complaint / Behavior Note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (studentName.isNotBlank() && note.isNotBlank()) {
                        val entry = ComplaintEntry(
                            id = "c_${System.currentTimeMillis()}",
                            studentName = studentName.trim(),
                            className = assignedClass.ifBlank { "General" },
                            teacherName = teacherName,
                            note = note.trim(),
                            date = CcstRepository.todayStr()
                        )
                        onUpdate(snapshot.copy(complaints = listOf(entry) + snapshot.complaints))
                        Toast.makeText(ctx, "Note saved for Head Sir!", Toast.LENGTH_SHORT).show()
                        showAddComplaint = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddComplaint = false }) { Text("Cancel") } }
        )
    }
}
