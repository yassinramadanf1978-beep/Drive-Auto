package com.driveos.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val bg = Color(0xFF08111F)
private val panel = Color(0xFF142238)
private val panel2 = Color(0xFF20344D)
private val cyan = Color(0xFF55D6E8)
private val muted = Color(0xFF9FB0C4)
private val white = Color(0xFFF4F8FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8,17,31)
        window.navigationBarColor = android.graphics.Color.rgb(8,17,31)
        setContent { DriveOSApp() }
    }
}

@Composable
private fun DriveOSApp() {
    val context = LocalContext.current
    var speed by remember { mutableStateOf<Float?>(null) }
    var coords by remember { mutableStateOf("لم يتم تحديد الموقع بعد") }
    var gpsOn by remember { mutableStateOf(false) }
    var song by remember { mutableStateOf("لم يتم اختيار مقطع") }
    var playing by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("الرئيسية") }
    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    val gpsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true || grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            listenForLocation(context) { loc ->
                speed = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
                coords = String.format(Locale.US, "%.5f, %.5f", loc.latitude, loc.longitude)
                gpsOn = true
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            player.setMediaItem(MediaItem.fromUri(uri)); player.prepare(); player.play()
            song = uri.lastPathSegment?.substringAfterLast('/') ?: "مقطع صوتي"
            playing = true
        }
    }
    var clock by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { clock = Date(); kotlinx.coroutines.delay(30000) } }
    val time = SimpleDateFormat("h:mm", Locale("ar")).format(clock)
    val date = SimpleDateFormat("EEEE، d MMMM", Locale("ar")).format(clock)

    MaterialTheme(colorScheme = darkColorScheme(background = bg, surface = panel, primary = cyan, onPrimary = bg, onBackground = white, onSurface = white)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(Modifier.fillMaxSize().background(bg).padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("DriveOS", color = white, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("رفيقك على الطريق", color = muted, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(time, color = white, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Text(date, color = muted, fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(42.dp).background(panel2, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.DirectionsCar, null, tint = cyan)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PanelCard(Modifier.weight(1.1f)) {
                        Text("السرعة الحالية", color = muted, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(speed?.toInt()?.toString() ?: "--", color = white, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            Text(" كم/س", color = cyan, fontSize = 13.sp, modifier = Modifier.padding(bottom = 9.dp))
                        }
                        Text(if (gpsOn) "بيانات الموقع مستلمة" else "فعّل GPS لعرض السرعة", color = muted, fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (fine || coarse) listenForLocation(context) { loc ->
                                speed = if (loc.hasSpeed()) loc.speed * 3.6f else 0f
                                coords = String.format(Locale.US, "%.5f, %.5f", loc.latitude, loc.longitude); gpsOn = true
                            } else gpsPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }, colors = ButtonDefaults.buttonColors(containerColor = cyan), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                            Text("تفعيل GPS", color = bg, fontSize = 12.sp)
                        }
                    }
                    PanelCard(Modifier.weight(1f)) {
                        Text("حالة الرحلة", color = muted, fontSize = 13.sp)
                        Spacer(Modifier.height(13.dp))
                        StatusRow(Icons.Default.MyLocation, "الموقع", if (gpsOn) "متصل" else "غير مفعّل", gpsOn)
                        Spacer(Modifier.height(12.dp))
                        StatusRow(Icons.Default.Wifi, "الاتصال", "جاهز", true)
                        Spacer(Modifier.height(12.dp))
                        StatusRow(Icons.Default.BatteryFull, "النظام", "يعمل", true)
                    }
                }
                Spacer(Modifier.height(12.dp))
                PanelCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Explore, null, tint = cyan, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("معلومات الموقع", color = white, fontWeight = FontWeight.SemiBold)
                            Text(coords, color = muted, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.GpsFixed, null, tint = if (gpsOn) cyan else muted)
                    }
                }
                Spacer(Modifier.height(12.dp))
                PanelCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الموسيقى", color = white, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.GraphicEq, null, tint = cyan)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(panel2, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = cyan, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(song, color = white, fontSize = 12.sp, maxLines = 1)
                            Text(if (playing) "يتم التشغيل" else "اختر ملفًا صوتيًا", color = muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = { if (player.isPlaying) { player.pause(); playing = false } else if (player.mediaItemCount > 0) { player.play(); playing = true } }) {
                            Icon(if (playing) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled, null, tint = cyan, modifier = Modifier.size(34.dp))
                        }
                        IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Default.FolderOpen, null, tint = white)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("الوصول السريع", color = white, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    item { QuickButton(Icons.Default.Phone, "الهاتف") { tab = "الهاتف" } }
                    item { QuickButton(Icons.Default.Navigation, "الملاحة") { tab = "الملاحة" } }
                    item { QuickButton(Icons.Default.MusicNote, "الصوت") { audioPicker.launch(arrayOf("audio/*")) } }
                    item { QuickButton(Icons.Default.Settings, "الإعدادات") { tab = "الإعدادات" } }
                }
                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth().background(panel, RoundedCornerShape(18.dp)).padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceAround) {
                    NavItem(Icons.Default.Home, "الرئيسية", tab == "الرئيسية") { tab = "الرئيسية" }
                    NavItem(Icons.Default.Phone, "الهاتف", tab == "الهاتف") { tab = "الهاتف" }
                    NavItem(Icons.Default.Navigation, "الملاحة", tab == "الملاحة") { tab = "الملاحة" }
                    NavItem(Icons.Default.Settings, "الإعدادات", tab == "الإعدادات") { tab = "الإعدادات" }
                }
            }
        }
    }
}

@Composable
private fun PanelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(panel, RoundedCornerShape(21.dp)).padding(15.dp), content = content)
}
@Composable
private fun StatusRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) cyan else muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = if (active) cyan else muted, fontSize = 11.sp)
    }
}
@Composable
private fun QuickButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(82.dp).background(panel, RoundedCornerShape(16.dp)).clickable { onClick() }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = cyan, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = white, fontSize = 11.sp)
    }
}
@Composable
private fun NavItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable { onClick() }.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = if (active) cyan else muted, modifier = Modifier.size(21.dp))
        Text(label, color = if (active) cyan else muted, fontSize = 10.sp)
    }
}
private fun listenForLocation(context: Context, onLocation: (Location) -> Unit) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) = onLocation(location)
        @Deprecated("Deprecated in Java") override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }
    try {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, listener)
                manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let(onLocation)
            }
        }
    } catch (_: SecurityException) {}
}
