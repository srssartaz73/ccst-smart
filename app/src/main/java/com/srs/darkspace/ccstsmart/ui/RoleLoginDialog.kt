package com.srs.darkspace.ccstsmart.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors

@Composable
fun RoleLoginDialog(
    snapshot: SchoolSnapshot,
    onDismiss: () -> Unit,
    onTeacherSuccess: (ActiveSession, SchoolSnapshot, Boolean) -> Unit,
    onAdminSuccess: (ActiveSession) -> Unit,
    onDriverSuccess: (DriverEntry) -> Unit = {}
) {
    val ctx = LocalContext.current
    var roleMode by remember { mutableIntStateOf(0) } // 0=Teacher, 1=Head Sir, 2=Driver
    var nameOrPhone by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text(
                    when (roleMode) { 1 -> "Head Sir Login"; 2 -> "Driver Login"; else -> "Teacher Login" },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                )
                Text(
                    when (roleMode) {
                        1 -> "Full school control panel"
                        2 -> "Share live GPS trip with Head Sir"
                        else -> "1 ID = 1 Phone · Username (teacher1) + Password"
                    },
                    fontSize = 11.5.sp,
                    color = CcstColors.TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = roleMode == 0, onClick = { roleMode = 0; errorMsg = null; nameOrPhone = ""; secret = "" }, label = { Text("Teacher", fontSize = 10.5.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = roleMode == 1, onClick = { roleMode = 1; errorMsg = null; nameOrPhone = ""; secret = "" }, label = { Text("Head Sir", fontSize = 10.5.sp) }, modifier = Modifier.weight(1f))
                    FilterChip(selected = roleMode == 2, onClick = { roleMode = 2; errorMsg = null; nameOrPhone = ""; secret = "" }, label = { Text("Driver", fontSize = 10.5.sp) }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = nameOrPhone,
                    onValueChange = { nameOrPhone = it; errorMsg = null },
                    label = { Text(when (roleMode) { 1 -> "Office Phone"; 2 -> "Driver Name"; else -> "Username / Teacher Name" }) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = if (roleMode == 1) KeyboardType.Phone else KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it; errorMsg = null },
                    label = { Text(when (roleMode) { 1 -> "Head Sir PIN"; 2 -> "4-digit Driver PIN"; else -> "Password / DOB" }) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = if (roleMode == 0) KeyboardType.Password else KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { err ->
                    Surface(color = CcstColors.DangerSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(err, color = CcstColors.Danger, fontSize = 11.5.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                when (roleMode) {
                    1 -> {
                        val s = CcstAuthManager.authenticateAdmin(ctx, nameOrPhone, secret)
                        if (s != null) onAdminSuccess(s) else errorMsg = "Wrong office phone or Head Sir PIN."
                    }
                    2 -> {
                        val d = CcstRemoteConfig.loadDrivers(ctx).firstOrNull {
                            it.name.trim().equals(nameOrPhone.trim(), ignoreCase = true) && it.pin.trim() == secret.trim()
                        }
                        if (d != null) onDriverSuccess(d) else errorMsg = "Driver name or 4-digit PIN did not match."
                    }
                    else -> {
                        when (val res = CcstAuthManager.authenticateTeacher(ctx, nameOrPhone, secret, snapshot)) {
                            is TeacherAuthResult.Success -> onTeacherSuccess(res.session, res.updatedSnapshot, res.boundNow)
                            is TeacherAuthResult.Error -> errorMsg = res.message
                        }
                    }
                }
            }) { Text("Login") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
