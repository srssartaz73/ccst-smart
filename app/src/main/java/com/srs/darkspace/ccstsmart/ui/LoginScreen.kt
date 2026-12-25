package com.srs.darkspace.ccstsmart.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.R
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors

@Composable
fun LoginScreen(
    snapshot: SchoolSnapshot,
    onLoginSuccess: (ActiveSession) -> Unit
) {
    val ctx = LocalContext.current
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDemoHelp by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CcstColors.NavyDeep, CcstColors.NavyMid, CcstColors.Background)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .border(3.dp, CcstColors.GoldBright, CircleShape)
                    .background(Color.White)
                    .padding(4.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ccst_logo),
                    contentDescription = "CCST Logo",
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text("CCST Smart", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text("Children Convent School Tulsia · ESTD 1992", color = CcstColors.GoldBright, fontSize = 12.sp, textAlign = TextAlign.Center)

            Spacer(Modifier.height(26.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Secure Role Login", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = CcstColors.NavyDeep)
                    Text("Enter your registered mobile number & PIN. The app opens the right dashboard automatically.", fontSize = 12.sp, color = CcstColors.TextSecondary)

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { Text("Registered Mobile Number") },
                        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, tint = CcstColors.NavyDeep) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it; errorMsg = null },
                        label = { Text("4-Digit PIN") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = CcstColors.NavyDeep) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMsg?.let {
                        Text(it, color = CcstColors.Danger, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val session = CcstAuthManager.authenticate(ctx, phone, pin, snapshot)
                            if (session != null) {
                                CcstAuthManager.saveSession(ctx, session)
                                onLoginSuccess(session)
                            } else {
                                errorMsg = "Invalid mobile number or PIN. Check demo logins below."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CcstColors.NavyDeep)
                    ) {
                        Text("Login to Dashboard", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                    }

                    HorizontalDivider(color = CcstColors.Border)
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showDemoHelp = !showDemoHelp },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quick Test Logins (Tap to Fill)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CcstColors.NavyMid, modifier = Modifier.weight(1f))
                        Icon(if (showDemoHelp) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = CcstColors.NavyMid)
                    }

                    if (showDemoHelp) {
                        DemoLoginRow("Head Sir (Full Watch)", "8825373713", CcstAuthManager.getAdminPin(ctx), CcstColors.GoldSoft) {
                            phone = "8825373713"; pin = CcstAuthManager.getAdminPin(ctx)
                        }
                        val firstTeacher = snapshot.teachers.firstOrNull()
                        if (firstTeacher != null) {
                            DemoLoginRow("Teacher (${firstTeacher.name})", firstTeacher.phone, CcstAuthManager.getTeacherPin(ctx), CcstColors.NavySoft) {
                                phone = firstTeacher.phone; pin = CcstAuthManager.getTeacherPin(ctx)
                            }
                        }
                        val firstStudent = snapshot.students.firstOrNull()
                        if (firstStudent != null) {
                            DemoLoginRow("Parent (${firstStudent.name} · ${firstStudent.className})", firstStudent.phone, CcstAuthManager.getParentPin(ctx), CcstColors.SuccessSoft) {
                                phone = firstStudent.phone; pin = CcstAuthManager.getParentPin(ctx)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text("CCST Smart v3.0  ·  srs.darkspace", color = CcstColors.TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun DemoLoginRow(title: String, phone: String, pin: String, bg: Color, onTap: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, CcstColors.Border),
        modifier = Modifier.fillMaxWidth().clickable { onTap() }
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = CcstColors.NavyDeep)
                Text("Mobile: $phone  ·  PIN: $pin", fontSize = 11.sp, color = CcstColors.TextSecondary)
            }
            Text("Fill", color = CcstColors.NavyDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}
