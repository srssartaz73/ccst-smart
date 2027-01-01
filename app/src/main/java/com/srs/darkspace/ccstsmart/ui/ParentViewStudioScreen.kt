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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import kotlinx.coroutines.launch

@Composable
fun ParentViewStudioTab(
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenQuickSetup: () -> Unit,
    onConfigPublished: (ParentViewConfig) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(CcstRemoteConfig.loadParentViewConfig(ctx)) }
    var status by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Parent View Studio (Remote Control)", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            Text("Changes publish live to all parents via Firebase — no APK re-download needed!", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
        }

        // Homework Format Style
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Homework Design Format", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HomeworkStyle.entries.forEach { st ->
                            FilterChip(
                                selected = cfg.homeworkStyle == st,
                                onClick = { cfg = cfg.copy(homeworkStyle = st) },
                                label = { Text(st.label, fontSize = 10.5.sp) }
                            )
                        }
                    }
                    Text("Parent View Theme", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = cfg.themeMode == "LIGHT_NAVY",
                            onClick = { cfg = cfg.copy(themeMode = "LIGHT_NAVY") },
                            label = { Text("Clean White/Navy", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = cfg.themeMode == "ROYAL_BLACK_GOLD",
                            onClick = { cfg = cfg.copy(themeMode = "ROYAL_BLACK_GOLD") },
                            label = { Text("Royal Black & Gold", fontSize = 11.sp) }
                        )
                    }
                    Text("Text Size: ${"%.0f".format(cfg.fontScale * 100)}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(value = cfg.fontScale, onValueChange = { cfg = cfg.copy(fontScale = it) }, valueRange = 0.85f..1.20f)
                }
            }
        }

        // Banner Text Editor
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Top Welcome Banner Text", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    OutlinedTextField(value = cfg.bannerTitle, onValueChange = { cfg = cfg.copy(bannerTitle = it) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cfg.bannerSub, onValueChange = { cfg = cfg.copy(bannerSub = it) }, label = { Text("Subtitle / Announcement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Section Show/Hide Toggles
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Show / Hide Sections", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    ToggleRow("Homework Diary Section", cfg.showHomework) { cfg = cfg.copy(showHomework = it) }
                    ToggleRow("Compact Date Strip Calendar", cfg.showCalendar) { cfg = cfg.copy(showCalendar = it) }
                    ToggleRow("Private Student Fee Card (Phone-linked only)", cfg.showFeeCard) { cfg = cfg.copy(showFeeCard = it) }
                    ToggleRow("Notice Board & Events", cfg.showNotices) { cfg = cfg.copy(showNotices = it) }
                    ToggleRow("Thought of the Day", cfg.showThought) { cfg = cfg.copy(showThought = it) }
                    ToggleRow("Parenting Tip / Exam Reminder", cfg.showTip) { cfg = cfg.copy(showTip = it) }
                    ToggleRow("School Timings Footer", cfg.showTimings) { cfg = cfg.copy(showTimings = it) }
                }
            }
        }

        item {
            Button(
                onClick = {
                    scope.launch {
                        val r = CcstRemoteConfig.pushParentViewConfig(ctx, cfg)
                        r.onSuccess { msg ->
                            status = msg
                            onConfigPublished(cfg)
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
                        }
                        r.onFailure { status = "Sync failed: ${it.message}" }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.CloudUpload, null)
                Spacer(Modifier.width(8.dp))
                Text("Save & Publish Live to Parents", fontWeight = FontWeight.Bold)
            }
            if (status.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(status, fontSize = 11.5.sp, color = CcstColors.Success, fontWeight = FontWeight.SemiBold)
            }
        }

        // App Admin Controls
        item {
            Card(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Head Sir Dark Mode (TopperAdda Gold)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text("Switch admin panel Light / Royal Black-Gold", fontSize = 11.sp, color = CcstColors.TextSecondary)
                    }
                    Switch(checked = darkMode, onCheckedChange = { onToggleDarkMode() })
                }
            }
        }
        item {
            OutlinedButton(onClick = onOpenQuickSetup, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Tune, null)
                Spacer(Modifier.width(8.dp))
                Text("Open School Quick Setup (Classes & Fees)")
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
