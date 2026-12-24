package com.easyvolume.app

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import com.easyvolume.app.ui.softDrop
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.easyvolume.app.ui.DarkPalette
import com.easyvolume.app.ui.LightPalette
import com.easyvolume.app.ui.Palette
import com.easyvolume.app.ui.neuInset
import com.easyvolume.app.ui.neuRaised
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { EasyVolumeApp() }
    }

    override fun onResume() {
        super.onResume()
        VolumeWidget.refreshAll(this) // opening the app always repairs the widget
    }
}

@Composable
fun EasyVolumeApp() {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val p = if (dark) DarkPalette else LightPalette
    val prefs = remember { Prefs(context) }
    var mediaOnly by remember { mutableStateOf(prefs.mediaOnly) }

    // status bar icons + window background follow the theme
    val view = LocalView.current
    val window = (view.context as? android.app.Activity)?.window
    SideEffect {
        if (window != null) {
            val c = WindowCompat.getInsetsController(window, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
            window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(p.bg.toArgb()))
        }
    }

    // re-read volumes whenever they change anywhere (hardware keys, widget, other apps)
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { tick++ }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.bg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("EasyVolume", color = p.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
            Text("Volume control without the side buttons", color = p.sub, fontSize = 15.sp)
        }

        // Big + / − (hold to keep changing)
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            BigKey(p, up = false, Modifier.weight(1f)) { Volume.adjust(context, up = false) }
            BigKey(p, up = true, Modifier.weight(1f)) { Volume.adjust(context, up = true) }
        }

        // What the buttons change
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Buttons change", p)
            Row(
                Modifier.fillMaxWidth().neuInset(p, 16.dp, 3.dp).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Segment("Auto", !mediaOnly, p, Modifier.weight(1f)) { mediaOnly = false; prefs.mediaOnly = false }
                Segment("Media only", mediaOnly, p, Modifier.weight(1f)) { mediaOnly = true; prefs.mediaOnly = true }
            }
            Text(
                if (mediaOnly) "Always changes music & video volume."
                else "Like the phone's own buttons: media while something plays, otherwise the ringer.",
                color = p.sub, fontSize = 13.sp, lineHeight = 18.sp,
            )
        }

        // Sliders
        Column(
            Modifier.fillMaxWidth().neuRaised(p, 24.dp, 5.dp).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StreamSlider("Media", AudioManager.STREAM_MUSIC, tick, p)
            StreamSlider("Ring", AudioManager.STREAM_RING, tick, p)
            StreamSlider("Notifications", AudioManager.STREAM_NOTIFICATION, tick, p)
            StreamSlider("Alarm", AudioManager.STREAM_ALARM, tick, p)
        }

        // Shortcuts
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle("Shortcuts", p)
            WideButton("Add widget to home screen", p) { pinWidget(context) }
            if (Build.VERSION.SDK_INT >= 33) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WideButton("Add  Volume +  tile", p, Modifier.weight(1f)) { addTile(context, true) }
                    WideButton("Add  Volume −  tile", p, Modifier.weight(1f)) { addTile(context, false) }
                }
            }
            Text(
                "Widget: long-press the home screen → Widgets → EasyVolume.\n" +
                    "Tiles: pull down the notification panel → edit (✎) → drag “Volume +” and “Volume −” in. " +
                    "Tiles work inside any app, even while watching a video.",
                color = p.sub, fontSize = 13.sp, lineHeight = 19.sp,
            )
        }
        // About
        val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
        Column(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text("EasyVolume $version", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text("Developed by Mostakim Alam", color = p.sub, fontSize = 13.sp)
        }
    }
    FirstRunAbout(p)
}

/** Shown once, the first time the app opens: what it is, its version and who made it. */
@Composable
private fun FirstRunAbout(p: Palette) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("about", Context.MODE_PRIVATE) }
    var show by remember { mutableStateOf(!prefs.getBoolean("shown", false)) }
    if (!show) return
    val close = { prefs.edit().putBoolean("shown", true).apply(); show = false }
    val icon = remember {
        val d = context.packageManager.getApplicationIcon(context.packageName)
        val b = android.graphics.Bitmap.createBitmap(192, 192, android.graphics.Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, 192, 192); d.draw(android.graphics.Canvas(b))
        b.asImageBitmap()
    }
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    androidx.compose.ui.window.Dialog(onDismissRequest = close) {
        Column(
            Modifier
                .padding(16.dp)
                .softDrop(28.dp, p.bg)
                .padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            androidx.compose.foundation.Image(icon, null, Modifier.size(72.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)))
            Text("EasyVolume", color = p.text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp))
            Text("Version $version", color = p.sub, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            Text(
                "Change the volume from the screen, a widget or a quick-settings tile. Handy when the volume buttons are broken.",
                color = p.text, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text("Developed by Mostakim Alam", color = p.sub, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp))
            WideButton("Get started", p, Modifier.padding(top = 20.dp).fillMaxWidth(), close)
        }
    }
}

@Composable
private fun SectionTitle(text: String, p: Palette) {
    Text(text.uppercase(), color = p.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
}

/** Big raised key. Tap = one step; hold = keeps going (after 0.5s, then every 0.2s). */
@Composable
private fun BigKey(p: Palette, up: Boolean, modifier: Modifier, onStep: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val step by rememberUpdatedState(onStep)
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            repeated = false
            delay(500)
            while (isActive) {
                repeated = true
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                step()
                delay(200)
            }
        }
    }
    Box(
        modifier
            .height(110.dp)
            .then(if (pressed) Modifier.neuInset(p, 30.dp, 5.dp) else Modifier.neuRaised(p, 30.dp, 7.dp))
            .clickable(interactionSource = source, indication = null) {
                if (repeated) repeated = false
                else { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); step() }
            }
            .semantics {
                contentDescription = if (up) "Volume up" else "Volume down"
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PlusMinus(up, p.op, 34.dp)
            Text(if (up) "Volume up" else "Volume down", color = p.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PlusMinus(plus: Boolean, color: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val sw = w * 0.12f
        drawLine(color, Offset(w * 0.15f, w / 2), Offset(w * 0.85f, w / 2), sw, StrokeCap.Round)
        if (plus) drawLine(color, Offset(w / 2, w * 0.15f), Offset(w / 2, w * 0.85f), sw, StrokeCap.Round)
    }
}

@Composable
private fun SpeakerIcon(color: Color, level: Float, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val body = Path().apply {
            moveTo(3 * u, 9 * u); lineTo(7 * u, 9 * u); lineTo(12 * u, 4 * u); lineTo(12 * u, 20 * u)
            lineTo(7 * u, 15 * u); lineTo(3 * u, 15 * u); close()
        }
        drawPath(body, color)
        val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round)
        if (level > 0f) drawArc(color, -45f, 90f, false, Offset(10.5f * u, 8.5f * u), androidx.compose.ui.geometry.Size(7 * u, 7 * u), style = stroke)
        if (level > 0.5f) drawArc(color, -50f, 100f, false, Offset(8 * u, 4.5f * u), androidx.compose.ui.geometry.Size(14 * u, 15 * u), style = stroke)
        if (level == 0f) {
            drawLine(color, Offset(15 * u, 9 * u), Offset(21 * u, 15 * u), 2f * u, StrokeCap.Round)
            drawLine(color, Offset(21 * u, 9 * u), Offset(15 * u, 15 * u), 2f * u, StrokeCap.Round)
        }
    }
}

@Composable
private fun StreamSlider(label: String, stream: Int, tick: Int, p: Palette) {
    val context = LocalContext.current
    val am = remember { context.getSystemService(AudioManager::class.java) }
    val max = remember(stream) { am.getStreamMaxVolume(stream) }
    val min = remember(stream) { if (Build.VERSION.SDK_INT >= 28) am.getStreamMinVolume(stream) else 0 }
    var value by remember(tick) { mutableFloatStateOf(am.getStreamVolume(stream).toFloat()) }
    val fraction = if (max > min) (value - min) / (max - min) else 0f

    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SpeakerIcon(p.text, fraction)
            Text(label, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${(fraction * 100).roundToInt()}%", color = p.sub, fontSize = 14.sp)
        }
        Slider(
            value = value,
            onValueChange = {
                value = it
                Volume.set(context, stream, it.roundToInt())
            },
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = p.op,
                activeTrackColor = p.op,
                inactiveTrackColor = p.sub.copy(alpha = 0.25f),
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.semantics { contentDescription = "$label volume" },
        )
    }
}

@Composable
private fun Segment(label: String, active: Boolean, p: Palette, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .then(if (active) Modifier.neuRaised(p, 12.dp, 3.dp) else Modifier)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (active) p.text else p.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WideButton(label: String, p: Palette, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .height(52.dp)
            .then(if (pressed) Modifier.neuInset(p, 16.dp, 3.dp) else Modifier.neuRaised(p, 16.dp, 4.dp))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = p.op, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun pinWidget(context: Context) {
    val awm = AppWidgetManager.getInstance(context)
    if (awm.isRequestPinAppWidgetSupported) {
        awm.requestPinAppWidget(ComponentName(context, VolumeWidget::class.java), null, null)
    } else {
        Toast.makeText(context, "Long-press the home screen → Widgets → EasyVolume", Toast.LENGTH_LONG).show()
    }
}

private fun addTile(context: Context, up: Boolean) {
    if (Build.VERSION.SDK_INT < 33) return
    val sbm = context.getSystemService(StatusBarManager::class.java) ?: return
    val cls = if (up) VolumeUpTile::class.java else VolumeDownTile::class.java
    sbm.requestAddTileService(
        ComponentName(context, cls),
        if (up) "Volume +" else "Volume −",
        Icon.createWithResource(context, if (up) R.drawable.ic_tile_up else R.drawable.ic_tile_down),
        context.mainExecutor,
    ) { }
}
