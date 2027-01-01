package com.srs.darkspace.ccstsmart.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.viewinterop.AndroidView
import com.srs.darkspace.ccstsmart.data.CcstRemoteConfig
import com.srs.darkspace.ccstsmart.data.DriverEntry
import com.srs.darkspace.ccstsmart.ui.theme.CcstColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun DriverTripScreen(
    driver: DriverEntry,
    onBackToParent: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var isTracking by remember { mutableStateOf(false) }
    var lastLat by remember { mutableDoubleStateOf(driver.lat) }
    var lastLng by remember { mutableDoubleStateOf(driver.lng) }
    var statusText by remember { mutableStateOf("Tap Start Trip to share live GPS with Head Sir.") }

    val locManager = remember { ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    val listener = remember {
        object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                lastLat = loc.latitude
                lastLng = loc.longitude
                scope.launch {
                    val updated = driver.copy(lat = loc.latitude, lng = loc.longitude, isTracking = true, lastUpdated = System.currentTimeMillis())
                    val ok = CcstRemoteConfig.pushDriverLive(ctx, updated)
                    statusText = if (ok) "Live GPS shared (${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)})" else "GPS active (add Firebase URL in Head Sir panel)"
                }
            }
            @Deprecated("Deprecated in Java") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        val granted = map[Manifest.permission.ACCESS_FINE_LOCATION] == true || map[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                locManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 8000L, 10f, listener)
                locManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 8000L, 10f, listener)
                isTracking = true
                statusText = "Starting live GPS..."
            } catch (e: Exception) {
                statusText = "GPS error: ${e.message}"
            }
        } else {
            Toast.makeText(ctx, "Location permission required for live tracking", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { locManager.removeUpdates(listener) } catch (_: Exception) {}
        }
    }

    Scaffold(
        topBar = {
            Surface(color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackToParent) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Column {
                        Text("Driver: ${driver.name}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        Text("${driver.vehicleNo} · Route: ${driver.route}", color = CcstColors.GoldBright, fontSize = 11.sp)
                    }
                }
            }
        }
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.DirectionsBus, null, tint = if (isTracking) CcstColors.Success else CcstColors.RoyalBlue, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(12.dp))
            Text(if (isTracking) "LIVE TRIP RUNNING" else "TRIP STOPPED", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = if (isTracking) CcstColors.Success else CcstColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(statusText, fontSize = 12.5.sp, color = CcstColors.TextSecondary)
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = {
                    if (!isTracking) {
                        permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    } else {
                        try { locManager.removeUpdates(listener) } catch (_: Exception) {}
                        isTracking = false
                        statusText = "Trip stopped."
                        scope.launch {
                            CcstRemoteConfig.pushDriverLive(ctx, driver.copy(lat = lastLat, lng = lastLng, isTracking = false, lastUpdated = System.currentTimeMillis()))
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (isTracking) CcstColors.Danger else CcstColors.Success),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text(if (isTracking) "Stop Trip" else "Start Live Trip (Share GPS)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HeadSirDriverMapScreen(
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var drivers by remember { mutableStateOf(CcstRemoteConfig.loadDrivers(ctx)) }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        while (true) {
            drivers = CcstRemoteConfig.fetchAllDriversLive(ctx)
            delay(10_000L)
        }
    }

    val activeWithCoords = drivers.filter { it.lat != 0.0 && it.lng != 0.0 }
    val centerLat = activeWithCoords.firstOrNull()?.lat ?: 26.2568  // Tulsia, Kishanganj default
    val centerLng = activeWithCoords.firstOrNull()?.lng ?: 87.8490
    val markersJs = activeWithCoords.joinToString("\n") { d ->
        val safeName = d.name.replace("'", "")
        val safeVeh = d.vehicleNo.replace("'", "")
        val st = if (d.isTracking) "LIVE" else "Last seen"
        "L.marker([${d.lat}, ${d.lng}]).addTo(map).bindPopup('<b>$safeName</b><br>$safeVeh ($st)');"
    }
    val htmlMap = """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>html,body,#map{height:100%;margin:0;padding:0;}</style></head>
        <body><div id="map"></div><script>
        var map = L.map('map').setView([$centerLat, $centerLng], 13);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19 }).addTo(map);
        $markersJs
        </script></body></html>
    """.trimIndent()

    Scaffold(
        topBar = {
            Surface(color = CcstColors.NavyDeep, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Driver Live Location", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text("Free OpenStreetMap · Auto-refresh 10s", color = CcstColors.GoldBright, fontSize = 10.5.sp)
                    }
                    IconButton(onClick = { scope.launch { drivers = CcstRemoteConfig.fetchAllDriversLive(ctx) } }) {
                        Icon(Icons.Rounded.Refresh, "Refresh", tint = Color.White)
                    }
                }
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        webViewClient = WebViewClient()
                        loadDataWithBaseURL("https://openstreetmap.org", htmlMap, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    webView.loadDataWithBaseURL("https://openstreetmap.org", htmlMap, "text/html", "UTF-8", null)
                },
                modifier = Modifier.fillMaxWidth().height(340.dp)
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Drivers (${drivers.size})", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
                if (drivers.isEmpty()) {
                    item {
                        Text("No drivers added yet. Add drivers from Head Sir → More → Drivers.", fontSize = 12.5.sp, color = CcstColors.TextSecondary)
                    }
                }
                items(drivers) { d ->
                    Card(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("${d.name} (${d.vehicleNo})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Route: ${d.route} · PIN: ${d.pin}", fontSize = 11.5.sp, color = CcstColors.TextSecondary)
                                val timeStr = if (d.lastUpdated > 0) timeFmt.format(Date(d.lastUpdated)) else "No GPS yet"
                                Text(if (d.isTracking) "LIVE · $timeStr" else "Offline · $timeStr", fontSize = 11.sp, color = if (d.isTracking) CcstColors.Success else CcstColors.TextSecondary, fontWeight = FontWeight.SemiBold)
                            }
                            Icon(Icons.Rounded.DirectionsBus, null, tint = if (d.isTracking) CcstColors.Success else CcstColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
