package com.srs.darkspace.ccstsmart

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import com.srs.darkspace.ccstsmart.ui.theme.CcstSmartTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CcstSmartTheme {
                CcstSmartApp()
            }
        }
    }
}

@Composable
fun CcstSmartApp() {
    val ctx = LocalContext.current
    var snapshot by remember { mutableStateOf(CcstRepository.load(ctx)) }
    var session by remember { mutableStateOf(CcstAuthManager.getSavedSession(ctx)) }
    var adminPreviewRole by remember { mutableStateOf<UserRole?>(null) }
    var adminTab by remember { mutableIntStateOf(0) }
    var teacherTab by remember { mutableIntStateOf(1) }
    var isHindi by remember { mutableStateOf(false) }

    fun saveUpdate(updated: SchoolSnapshot) {
        snapshot = updated
        CcstRepository.save(ctx, updated)
    }

    val currentSession = session
    if (currentSession == null) {
        LoginScreen(snapshot = snapshot) { newSession ->
            session = newSession
            adminPreviewRole = null
        }
        return
    }

    val effectiveRole = if (currentSession.role == UserRole.ADMIN) (adminPreviewRole ?: UserRole.ADMIN) else currentSession.role

    Scaffold(
        containerColor = CcstColors.Background,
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
                        Text(
                            if (adminPreviewRole != null) "Watching: ${effectiveRole.labelEn}" else "CCST Smart",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "${currentSession.displayName} · ${currentSession.role.labelEn}",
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (adminPreviewRole != null) {
                                adminPreviewRole = null
                            } else {
                                CcstAuthManager.logout(ctx)
                                session = null
                            }
                        }
                    ) {
                        Icon(
                            if (adminPreviewRole != null) Icons.Rounded.ArrowBack else Icons.Rounded.Logout,
                            contentDescription = "Back / Logout",
                            tint = Color.White
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(Color.White).navigationBarsPadding()) {
                when (effectiveRole) {
                    UserRole.ADMIN -> NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(selected = adminTab == 0, onClick = { adminTab = 0 }, icon = { Icon(Icons.Rounded.Dashboard, null) }, label = { Text("Money", fontSize = 10.5.sp) })
                        NavigationBarItem(selected = adminTab == 1, onClick = { adminTab = 1 }, icon = { Icon(Icons.Rounded.Badge, null) }, label = { Text("Staff", fontSize = 10.5.sp) })
                        NavigationBarItem(selected = adminTab == 2, onClick = { adminTab = 2 }, icon = { Icon(Icons.Rounded.Groups, null) }, label = { Text("Students", fontSize = 10.5.sp) })
                        NavigationBarItem(selected = adminTab == 3, onClick = { adminTab = 3 }, icon = { Icon(Icons.Rounded.AdminPanelSettings, null) }, label = { Text("Control", fontSize = 10.5.sp) })
                    }
                    UserRole.TEACHER -> NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(selected = teacherTab == 0, onClick = { teacherTab = 0 }, icon = { Icon(Icons.Rounded.FactCheck, null) }, label = { Text("Attendance") })
                        NavigationBarItem(selected = teacherTab == 1, onClick = { teacherTab = 1 }, icon = { Icon(Icons.Rounded.Assignment, null) }, label = { Text("HW & Marks") })
                    }
                    UserRole.PARENT -> {}
                }
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                    Text("CCST Smart v3.0  ·  srs.darkspace", fontSize = 9.5.sp, color = CcstColors.TextSecondary.copy(alpha = 0.7f))
                }
            }
        }
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            when (effectiveRole) {
                UserRole.ADMIN -> when (adminTab) {
                    0 -> AdminDashboardScreen(snapshot, isHindi, ::saveUpdate)
                    1 -> AdminTeachersScreen(snapshot, isHindi, ::saveUpdate)
                    2 -> AdminStudentsScreen(snapshot, isHindi, ::saveUpdate)
                    else -> AdminControlScreen(
                        snapshot = snapshot,
                        onSnapshotSynced = { snapshot = it },
                        onSwitchPreview = { adminPreviewRole = it },
                        onLogout = { CcstAuthManager.logout(ctx); session = null }
                    )
                }
                UserRole.TEACHER -> when (teacherTab) {
                    0 -> TeacherAttendanceScreen(snapshot, isHindi, ::saveUpdate)
                    else -> TeacherHomeworkAndMarksScreen(snapshot, isHindi, ::saveUpdate)
                }
                UserRole.PARENT -> ParentHomeScreen(snapshot, isHindi, ::saveUpdate)
            }
        }
    }
}
