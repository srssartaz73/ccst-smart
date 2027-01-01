package com.srs.darkspace.ccstsmart.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.srs.darkspace.ccstsmart.data.*
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import kotlinx.coroutines.launch

private data class AiChatMsg(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val action: AiActionProposal? = null,
    val actionApplied: Boolean = false
)

@Composable
fun CcstAiScreen(
    snapshot: SchoolSnapshot,
    onBack: () -> Unit,
    onUpdateSnapshot: (SchoolSnapshot) -> Unit,
    onConfigPublished: (ParentViewConfig) -> Unit
) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showLangDialog by remember { mutableStateOf(false) }
    var hasKey by remember { mutableStateOf(CcstAiEngine.getApiKey(ctx).isNotBlank()) }
    var selectedLang by remember { mutableStateOf(CcstAiEngine.getPreferredLang(ctx)) }
    var currentConfig by remember { mutableStateOf(CcstRemoteConfig.loadParentViewConfig(ctx)) }

    fun welcomeMsg() = AiChatMsg(
        id = "welcome_${System.currentTimeMillis()}",
        fromUser = false,
        text = "Hello Head Sir! Main **SRS Darkspace AI** hoon.\n" +
            if (CcstAiEngine.getApiKey(ctx).isNotBlank())
                "Online Gemini AI Connected (${selectedLang}). Aaj kya kaam karein?"
            else
                "Aaj kya help karoon? Kisi student ka naam, class, Fee Summary, ya Audit Report poochhein — aur full conversational Gemini AI ke liye upar 🔑 key lagayein!"
    )

    var messages by remember { mutableStateOf(listOf(welcomeMsg())) }

    val quickPrompts = listOf(
        "Hello",
        "Audit Report",
        "Fee Summary",
        "Gold Theme",
        "White Theme",
        "Holiday Notice",
        "Teachers Help"
    )

    fun sendMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || loading) return
        val historyTurns = messages.filterNot { it.id.startsWith("welcome_") }.map {
            AiChatTurn(fromUser = it.fromUser, text = it.text)
        }
        val userMsg = AiChatMsg("u_${System.currentTimeMillis()}", true, clean)
        messages = messages + userMsg
        input = ""
        loading = true
        scope.launch {
            listState.animateScrollToItem(messages.size)
            val reply = CcstAiEngine.ask(ctx, clean, historyTurns, snapshot, currentConfig)
            messages = messages + AiChatMsg(
                id = "a_${System.currentTimeMillis()}",
                fromUser = false,
                text = reply.text,
                action = reply.action
            )
            loading = false
            listState.animateScrollToItem(messages.size)
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = CcstColors.NavyDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(CcstColors.NavyDeep, Color(0xFF0F254A))))
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(CcstColors.GoldBright, CcstColors.Gold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = CcstColors.NavyDeep, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SRS Darkspace AI", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.5.sp, maxLines = 1)
                        Text(
                            if (hasKey) "by srs.darkspace · $selectedLang" else "by srs.darkspace · Offline Brain",
                            color = CcstColors.GoldBright,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = { showLangDialog = true }) {
                        Icon(Icons.Rounded.Translate, "Indian Language", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        messages = listOf(welcomeMsg())
                        Toast.makeText(ctx, "Chat cleared", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Rounded.DeleteSweep, "Clear Chat", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { showKeyDialog = true }) {
                        Icon(
                            Icons.Rounded.Key,
                            "Gemini API Key",
                            tint = if (hasKey) CcstColors.Success else CcstColors.GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(shadowElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickPrompts) { qp ->
                            SuggestionChip(
                                onClick = { sendMessage(qp) },
                                label = { Text(qp, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("Ask in any Indian language...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledIconButton(
                            onClick = { sendMessage(input) },
                            enabled = !loading && input.isNotBlank(),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = CcstColors.RoyalBlue)
                        ) {
                            if (loading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            else Icon(Icons.Rounded.Send, "Send", tint = Color.White)
                        }
                    }
                    Text(
                        "Powered by srs.darkspace · CCST Smart v4.6",
                        fontSize = 9.5.sp,
                        color = CcstColors.TextSecondary,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    ) { pad ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(pad).background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                ) {
                    if (!msg.fromUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = CcstColors.Gold, modifier = Modifier.size(12.dp))
                            Text("SRS Darkspace AI", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = CcstColors.Gold)
                        }
                    }
                    Surface(
                        color = if (msg.fromUser) CcstColors.RoyalBlue else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (msg.fromUser) 16.dp else 4.dp,
                            bottomEnd = if (msg.fromUser) 4.dp else 16.dp
                        ),
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.widthIn(max = 315.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                msg.text.replace("**", ""),
                                color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                lineHeight = 18.5.sp
                            )
                            if (!msg.fromUser) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(msg.text.replace("**", "")))
                                            Toast.makeText(ctx, "Reply copied!", Toast.LENGTH_SHORT).show()
                                        },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(12.dp), tint = CcstColors.TextSecondary)
                                        Spacer(Modifier.width(3.dp))
                                        Text("Copy", fontSize = 10.sp, color = CcstColors.TextSecondary)
                                    }
                                }
                            }
                            msg.action?.let { act ->
                                Button(
                                    onClick = {
                                        if (msg.actionApplied) return@Button
                                        when (act.type) {
                                            "UPDATE_PARENT_CONFIG" -> {
                                                val updated = CcstAiEngine.applyConfigPatch(currentConfig, act.payload)
                                                currentConfig = updated
                                                scope.launch {
                                                    val res = CcstRemoteConfig.pushParentViewConfig(ctx, updated)
                                                    onConfigPublished(updated)
                                                    val note = res.fold(onSuccess = { it }, onFailure = { "Saved locally (${it.message})" })
                                                    Toast.makeText(ctx, note, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                            "PUBLISH_NOTICE" -> {
                                                val title = act.payload.optString("title", "School Notice").ifBlank { "School Notice" }
                                                val body = act.payload.optString("body", "").ifBlank { title }
                                                val cat = act.payload.optString("category", "General").ifBlank { "General" }
                                                val n = NoticeEntry(
                                                    id = "n_${System.currentTimeMillis()}",
                                                    title = title,
                                                    body = body,
                                                    date = CcstRepository.todayStr(),
                                                    category = cat
                                                )
                                                onUpdateSnapshot(snapshot.copy(notices = listOf(n) + snapshot.notices))
                                                scope.launch { CcstCloudSync.pushToFirebase(ctx) }
                                                Toast.makeText(ctx, "Notice published & synced!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        messages = messages.map { if (it.id == msg.id) it.copy(actionApplied = true) else it }
                                    },
                                    enabled = !msg.actionApplied,
                                    colors = ButtonDefaults.buttonColors(containerColor = if (msg.actionApplied) CcstColors.Success else CcstColors.Gold),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        if (msg.actionApplied) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                        null,
                                        tint = CcstColors.NavyDeep,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (msg.actionApplied) "Applied Live!" else act.label,
                                        color = CcstColors.NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (loading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = CcstColors.Gold, modifier = Modifier.size(14.dp))
                        Text("SRS Darkspace AI is thinking...", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                    }
                }
            }
        }
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { Text("AI Language (All India · 26+)") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(CcstAiEngine.INDIAN_LANGUAGES) { lang ->
                        TextButton(
                            onClick = {
                                selectedLang = lang
                                CcstAiEngine.savePreferredLang(ctx, lang)
                                showLangDialog = false
                                Toast.makeText(ctx, "Language: $lang", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    lang,
                                    color = if (selectedLang == lang) CcstColors.RoyalBlue else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (selectedLang == lang) FontWeight.ExtraBold else FontWeight.Normal
                                )
                                if (selectedLang == lang) {
                                    Icon(Icons.Rounded.Check, null, tint = CcstColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLangDialog = false }) { Text("Close") } }
        )
    }

    if (showKeyDialog) {
        var keyDraft by remember { mutableStateOf(CcstAiEngine.getApiKey(ctx)) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = { Text("Gemini API Key (Free)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Get a free API key from aistudio.google.com and paste it here. Unlocks full Gemini-grade conversation in 26+ Indian languages! Saved safely only on your phone.",
                        fontSize = 11.5.sp,
                        color = CcstColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    CcstAiEngine.saveApiKey(ctx, keyDraft)
                    hasKey = keyDraft.trim().isNotBlank()
                    showKeyDialog = false
                    Toast.makeText(ctx, if (hasKey) "SRS Darkspace AI is now ONLINE!" else "API key cleared", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text("Cancel") }
            }
        )
    }
}
