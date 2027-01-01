package com.srs.darkspace.ccstsmart.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.ClassFeeSetup
import com.srs.darkspace.ccstsmart.data.SchoolConstants
import com.srs.darkspace.ccstsmart.data.SchoolSnapshot
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolQuickSetupScreen(
    snapshot: SchoolSnapshot,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onBack: () -> Unit,
    onSave: (SchoolSnapshot) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedClasses by remember {
        mutableStateOf(snapshot.classFees.map { it.className }.ifEmpty { SchoolConstants.CLASSES })
    }
    var feeMap by remember {
        mutableStateOf(
            SchoolConstants.CLASSES.associateWith { cls ->
                val existing = snapshot.classFees.firstOrNull { it.className == cls }
                (existing?.yearlyFee ?: if (cls in listOf("Nursery", "LKG", "UKG")) 4800 else 6000).toString()
            }
        )
    }
    var sectionMap by remember {
        mutableStateOf(
            SchoolConstants.CLASSES.associateWith { cls ->
                val existing = snapshot.classFees.firstOrNull { it.className == cls }
                existing?.sections?.joinToString(",") ?: "A"
            }
        )
    }

    Scaffold(
        topBar = {
            Surface(color = CcstColors.RoyalBlue, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (step == 2) step = 1 else onBack() }) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White)
                    }
                    Text(
                        "School Quick Setup",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            if (darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            "Theme",
                            tint = Color.White
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(shadowElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.navigationBarsPadding().padding(14.dp)) {
                    Button(
                        onClick = {
                            if (step == 1) {
                                if (selectedClasses.isNotEmpty()) step = 2
                            } else {
                                val updatedFees = selectedClasses.map { cls ->
                                    val secs = (sectionMap[cls] ?: "A")
                                        .split(",")
                                        .map { it.trim().uppercase() }
                                        .filter { it.isNotBlank() }
                                        .ifEmpty { listOf("A") }
                                    val fee = feeMap[cls]?.toIntOrNull() ?: 0
                                    ClassFeeSetup(cls, secs, fee)
                                }
                                onSave(snapshot.copy(classFees = updatedFees, quickSetupDone = true))
                            }
                        },
                        enabled = selectedClasses.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CcstColors.RoyalBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(
                            if (step == 1) "Continue to Fees (${selectedClasses.size} classes)" else "Save classes & fees",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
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
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Your classes, your fee plan", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${selectedClasses.size} classes selected · Academic session ${snapshot.academicSession}",
                            fontSize = 12.sp,
                            color = CcstColors.TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { if (step == 1) 0.5f else 1f },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = CcstColors.RoyalBlue
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("1 · Classes", fontSize = 11.5.sp, fontWeight = if (step == 1) FontWeight.Bold else FontWeight.Normal)
                            Text("2 · Fees", fontSize = 11.5.sp, fontWeight = if (step == 2) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            if (step == 1) {
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Select Classes", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SchoolConstants.CLASSES.forEach { cls ->
                                    val sel = cls in selectedClasses
                                    FilterChip(
                                        selected = sel,
                                        onClick = {
                                            selectedClasses = if (sel) selectedClasses - cls else selectedClasses + cls
                                        },
                                        label = { Text(cls, fontWeight = FontWeight.Medium) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    TextButton(onClick = { step = 1 }) {
                        Icon(Icons.Rounded.ArrowBack, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Change selected classes")
                    }
                    Text(
                        "Set each class fee · Yearly by default (enter 0 for free class)",
                        fontSize = 12.5.sp,
                        color = CcstColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                items(selectedClasses) { cls ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(cls, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            OutlinedTextField(
                                value = sectionMap[cls] ?: "A",
                                onValueChange = { v -> sectionMap = sectionMap.toMutableMap().apply { put(cls, v) } },
                                label = { Text("Section(s) e.g. A, B") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = feeMap[cls] ?: "6000",
                                onValueChange = { v -> feeMap = feeMap.toMutableMap().apply { put(cls, v.filter { it.isDigit() }) } },
                                label = { Text("Yearly Fee (₹)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
