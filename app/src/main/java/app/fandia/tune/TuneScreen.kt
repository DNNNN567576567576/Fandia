package app.fandia.tune

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.fandia.R
import app.fandia.audio.Instrument
import app.fandia.audio.Player
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.AccentSoft
import app.fandia.ui.theme.Card
import app.fandia.ui.theme.FandiaColors
import app.fandia.ui.theme.Gold
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.LocalFandiaColors
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val IN_TUNE_CENTS = 5f

@Composable
fun TuneScreen() {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    fun hasMic() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(hasMic()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var pitch by remember { mutableStateOf<Pitch?>(null) }
    // The player always picks the string: guessing it from pitch fails on an untuned instrument.
    var selected by rememberSaveable { mutableStateOf(0) }
    val muteUntil = remember { longArrayOf(0) } // ignore the mic while our own reference tone plays
    val prefs = remember { context.getSharedPreferences("fandia", Context.MODE_PRIVATE) }
    var tuningIdx by remember { mutableStateOf(prefs.getInt("tuning", 0).coerceIn(Instrument.tunings.indices)) }
    val midis = Instrument.tunings[tuningIdx].midis
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.RECORD_AUDIO) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { granted = hasMic() } // e.g. back from system settings
    LaunchedEffect(granted) {
        if (!granted) return@LaunchedEffect
        // Collecting only while STARTED and while this screen is composed: the mic is released otherwise.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                Tuner.readings().collect {
                    if (SystemClock.elapsedRealtime() < muteUntil[0]) {
                        pitch = null
                        return@collect
                    }
                    pitch = it
                    // shortcut: pitch numbers only (no audio) go to logcat so Claude can read them over adb when the user asks; drop before a store release
                    if (it != null) Log.d("FandiaTuner", "tuning $tuningIdx string ${selected + 1} ${"%.1f".format(java.util.Locale.ROOT, it.hz)} Hz")
                }
            } finally {
                pitch = null
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text(stringResource(R.string.tab_tune), style = MaterialTheme.typography.displayLarge)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Instrument.tunings.forEachIndexed { i, t ->
                TuningChip(stringResource(t.label), i == tuningIdx, Modifier.weight(1f)) {
                    tuningIdx = i
                    prefs.edit().putInt("tuning", i).apply()
                }
            }
        }
        if (granted) {
            Reading(pitch, pitch?.let { offsetCents(it.hz, midis[selected]) })
        } else {
            Column(Modifier.weight(1f).fillMaxWidth(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(
                    stringResource(R.string.tune_mic_needed),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
                Button(
                    {
                        val permanentlyDenied = denied && activity != null &&
                            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)
                        if (permanentlyDenied) {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                            )
                        } else {
                            launcher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    Modifier.padding(top = 16.dp),
                ) { Text(stringResource(R.string.tune_allow)) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            midis.forEachIndexed { s, midi ->
                StringButton(s, midi, s == selected, Modifier.weight(1f)) {
                    selected = s
                    muteUntil[0] = SystemClock.elapsedRealtime() + 2500
                    Player.playMidis(listOf(midi), 0)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Rosette(granted)
            if (granted) {
                Text(
                    stringResource(R.string.tune_listening),
                    Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Muted,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Reading(pitch: Pitch?, offset: Double?) {
    val inTune = offset != null && abs(offset) <= IN_TUNE_CENTS
    val needle by animateFloatAsState(offset?.toFloat() ?: 0f, tween(200), label = "needle")
    val needleColor = if (pitch == null) Line else Accent
    val colors = LocalFandiaColors.current
    Canvas(Modifier.padding(top = 24.dp).fillMaxWidth().height(150.dp)) { drawGauge(needle, needleColor, colors) }
    Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            pitch?.let { Instrument.noteName(it.midi) } ?: "—",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, lineHeight = 76.sp),
        )
        if (pitch != null && offset != null) {
            val amount = if (abs(offset) >= 100) {
                stringResource(R.string.tune_semitones, String.format(Locale.ROOT, "%.1f", abs(offset) / 100))
            } else {
                stringResource(R.string.tune_cents, abs(offset).roundToInt())
            }
            Text(
                if (inTune) stringResource(R.string.tune_in_tune)
                else stringResource(if (offset < 0) R.string.tune_raise else R.string.tune_lower, amount),
                style = MaterialTheme.typography.titleMedium,
                color = if (inTune) Accent else Muted,
            )
            Text(
                "${Instrument.noteName(pitch.midi)}${pitch.midi / 12 - 1} · ${String.format(Locale.ROOT, "%.1f", pitch.hz)} Hz",
                style = MaterialTheme.typography.labelLarge,
                color = Muted,
            )
        }
    }
}

private fun DrawScope.drawGauge(cents: Float, needleColor: Color, colors: FandiaColors) {
    val center = Offset(size.width / 2, size.height - 8.dp.toPx())
    val radius = minOf(size.width / 2, center.y) - 4.dp.toPx()
    // -50..+50 cents spans the upper half circle, left to right.
    fun dir(c: Float): Offset {
        val a = Math.toRadians(180.0 + (c + 50) * 1.8)
        return Offset(cos(a).toFloat(), sin(a).toFloat())
    }
    val zone = IN_TUNE_CENTS * 1.8f
    drawArc(
        colors.accent, 270f - zone, 2 * zone, false,
        topLeft = Offset(center.x - radius, center.y - radius), size = Size(2 * radius, 2 * radius),
        style = Stroke(6.dp.toPx(), cap = StrokeCap.Butt),
    )
    val inner = radius - 12.dp.toPx()
    for (c in -50..50 step 5) {
        val major = c % 25 == 0
        val d = dir(c.toFloat())
        drawLine(
            if (c == 0) colors.gold else if (major) colors.muted else colors.line,
            center + d * (inner - (if (major) 16.dp else 8.dp).toPx()), center + d * inner,
            strokeWidth = (if (major) 2.dp else 1.dp).toPx(),
        )
    }
    drawLine(needleColor, center, center + dir(cents.coerceIn(-50f, 50f)) * (radius - 8.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
    drawCircle(needleColor, 6.dp.toPx(), center)
}

@Composable
internal fun TuningChip(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .background(if (active) AccentSoft else Card, shape)
            .border(BorderStroke(1.dp, if (active) Accent else Line), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) Accent else TextColor)
    }
}

@Composable
private fun StringButton(index: Int, midi: Int, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .background(if (active) AccentSoft else Card, shape)
            .border(BorderStroke(1.dp, if (active) Accent else Line), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.tune_string, index + 1), style = MaterialTheme.typography.labelLarge, color = Muted)
        Text(
            Instrument.noteName(midi),
            style = MaterialTheme.typography.headlineMedium,
            color = if (active) Accent else TextColor,
        )
    }
}

/** The panduri soundhole: a centre dot ringed by 12; the ring lights up one dot at a time while listening. */
@Composable
private fun Rosette(listening: Boolean) {
    val lit = if (listening) {
        rememberInfiniteTransition(label = "rosette").animateFloat(
            0f, 12f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "lit",
        ).value.toInt() % 12
    } else {
        -1
    }
    val line = Line
    val accent = Accent
    Canvas(Modifier.size(36.dp)) {
        val ring = size.width / 2 - 3.dp.toPx()
        drawCircle(line, 3.dp.toPx(), center)
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90)
            drawCircle(if (i == lit) accent else line, 2.dp.toPx(), center + Offset(cos(a).toFloat(), sin(a).toFloat()) * ring)
        }
    }
}
