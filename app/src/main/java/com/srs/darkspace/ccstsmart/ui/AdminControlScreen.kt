package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import kotlinx.coroutines.launch

@Composable
fun AdminControlScreen(
    snapshot: SchoolSnapshot,
    onSnapshotSynced: (SchoolSnapshot) -> Unit,
    onSwitchPreview: (UserRole) -> Unit,
    onLogout: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var adminPin by remember { mutableStateOf(CcstAuthManager.getAdminPin(ctx)) }
    var teacherPin by remember { mutableStateOf(CcstAuthManager.getTeacherPin(ctx)) }
    var parentPin by remember { mutableStateOf(CcstAuthManager.getParentPin(ctx)) }
    var cloudUrl by remember { mutableStateOf(CcstAuthManager.getCloudUrl(ctx)) }
    var syncStatus by remember { mutableStateOf("Ready (Offline + Optional Firebase Sync)") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Head Sir Control Center", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = CcstColors.NavyDeep)
            Text("Monitor Teachers & Parents, manage PINs, backup data, and sync cloud.", fontSize = 12.sp, color = CcstColors.TextSecondary)
        }

        // Quick Watch Preview (Head Sir watches all 3 views!)
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live Watch Mode", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CcstColors.NavyDeep)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSwitchPreview(UserRole.TEACHER) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyMid)) {
                            Text("Watch Teacher", fontSize = 11.5.sp)
                        }
                        Button(onClick = { onSwitchPreview(UserRole.PARENT) }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Gold)) {
                            Text("Watch Parent", fontSize = 11.5.sp, color = CcstColors.NavyDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Firebase Free Live Cloud Sync
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Firebase Live Cloud Sync (Free Tier)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CcstColors.NavyDeep)
                    Text("Paste your free Firebase Realtime Database URL to sync all school phones live.", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                    OutlinedTextField(
                        value = cloudUrl,
                        onValueChange = { cloudUrl = it },
                        label = { Text("https://your-project-rtdb.firebaseio.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(syncStatus, fontSize = 11.sp, color = CcstColors.NavyMid, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                CcstAuthManager.saveCloudUrl(ctx, cloudUrl)
                                syncStatus = "Uploading..."
                                scope.launch {
                                    val res = CcstCloudSync.pushToFirebase(ctx)
                                    syncStatus = res.getOrElse { "Error: ${it.message}" }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep),
                            modifier = Modifier.weight(1f)
                        ) { Text("Push Cloud", fontSize = 12.sp) }
                        OutlinedButton(
                            onClick = {
                                CcstAuthManager.saveCloudUrl(ctx, cloudUrl)
                                syncStatus = "Downloading..."
                                scope.launch {
                                    val res = CcstCloudSync.pullFromFirebase(ctx)
                                    res.onSuccess {
                                        onSnapshotSynced(it)
                                        syncStatus = "Synced latest data from cloud!"
                                    }.onFailure {
                                        syncStatus = "Error: ${it.message}"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Pull Cloud", fontSize = 12.sp) }
                    }
                }
            }
        }

        // PIN & Access Manager
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = CcstColors.Surface, border = BorderStroke(1.dp, CcstColors.Border)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Role PIN Access Manager", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = CcstColors.NavyDeep)
                    OutlinedTextField(adminPin, { adminPin = it }, label = { Text("Head Sir PIN (Mobile: ${SchoolConstants.SCHOOL_PHONE})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(teacherPin, { teacherPin = it }, label = { Text("Teachers Default PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(parentPin, { parentPin = it }, label = { Text("Parents Default PIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            CcstAuthManager.savePins(ctx, adminPin, teacherPin, parentPin)
                            Toast.makeText(ctx, "PINs updated!", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Success),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Security PINs") }
                }
            }
        }

        // Backup & Logout
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { CcstCloudSync.exportJsonBackup(ctx) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Backup JSON", fontSize = 12.sp)
                }
                Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = CcstColors.Danger), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Logout, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Logout", fontSize = 12.sp)
                }
            }
        }
    }
}
