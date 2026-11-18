package app.fandia.learn

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fandia.R
import app.fandia.content.Content
import app.fandia.content.Step
import app.fandia.content.Title
import app.fandia.ui.theme.Accent
import app.fandia.ui.theme.AccentSoft
import app.fandia.ui.theme.Bg
import app.fandia.ui.theme.Card
import app.fandia.ui.theme.Gold
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun Title.text(): String = if (LocalConfiguration.current.locales[0].language == "en") en else ka

/** Display title of a step: chord name, "Am ⇄ G", the pattern's meter and strokes, the song's title. */
@Composable
internal fun Step.title(): String {
    val context = LocalContext.current
    return when (type) {
        "chord" -> Content.chords(context).first { it.id == chord }.name
        "change" -> chords.joinToString(" ⇄ ") { c -> Content.chords(context).first { it.id == c }.name }
        "pattern" -> stringResource(
            R.string.learn_pattern_title,
            meter.orEmpty(),
            pattern.orEmpty().map { if (it == 'D') "↓" else if (it == 'U') "↑" else "·" }.joinToString(" "),
        )
        "song" -> Content.songs(context).first { it.id == song }.title.text()
        else -> stringResource(R.string.learn_tune_title)
    }
}

@Composable
fun LearnScreen(onUnit: (String) -> Unit, onStep: (StepRef) -> Unit, onSongs: () -> Unit) {
    val context = LocalContext.current
    val units = remember { Content.lessons(context) }
    val progress = rememberProgress()
    val next = nextStep(units, progress.done)
    val cardShape = RoundedCornerShape(16.dp)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Header()
        Column(Modifier.padding(top = 20.dp).fillMaxWidth().background(Card, cardShape).border(BorderStroke(1.dp, Accent), cardShape).padding(16.dp)) {
            if (next == null) {
                Text(stringResource(R.string.learn_all_done), style = MaterialTheme.typography.titleLarge, color = TextColor)
                Button(onSongs, Modifier.padding(top = 16.dp), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                    Text(stringResource(R.string.tab_songs))
                }
            } else {
                Text(
                    stringResource(R.string.learn_next, units.indexOf(next.unit) + 1, units.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = Muted,
                )
                Text(next.step.title(), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleLarge, color = TextColor)
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button({ onStep(next) }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                        Text(stringResource(R.string.learn_start))
                    }
                    OutlinedButton(
                        { progress.mark(next.id) },
                        border = BorderStroke(1.dp, Line),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextColor),
                    ) { Text(stringResource(R.string.learn_remember)) }
                }
            }
        }
        Column(Modifier.padding(top = 20.dp)) {
            units.forEachIndexed { i, unit ->
                val count = unit.steps.indices.count { "${unit.id}/$it" in progress.done }
                val state = if (count == unit.steps.size) Circle.Done else if (unit == next?.unit) Circle.Current else Circle.Todo
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                Row(Modifier.fillMaxWidth().clickable { onUnit(unit.id) }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusCircle(state, (i + 1).toString())
                    Text(unit.title.text(), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge, color = TextColor)
                    Text("$count/${unit.steps.size}", style = MaterialTheme.typography.bodyLarge, color = Muted)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        }
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Fandia", style = MaterialTheme.typography.displayLarge.copy(fontSize = 26.sp), color = TextColor)
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(60, 45, 30).forEach { Box(Modifier.width(it.dp).height(1.dp).background(Gold)) }
            }
        }
        val line = Line
        val switchCd = stringResource(R.string.lang_switch)
        val toTag = if (LocalConfiguration.current.locales[0].language == "en") "ka" else "en"
        Box(
            Modifier.size(44.dp).semantics { contentDescription = switchCd }
                .clickable { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(toTag)) },
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.lang_other), style = MaterialTheme.typography.labelLarge, color = Accent) }
        Canvas(Modifier.size(26.dp)) {
            val ring = size.minDimension * 0.38f
            repeat(12) {
                val a = Math.toRadians(it * 30.0)
                drawCircle(line, 1.5.dp.toPx(), Offset(center.x + ring * cos(a).toFloat(), center.y + ring * sin(a).toFloat()))
            }
            drawCircle(line, 1.5.dp.toPx(), center)
        }
    }
}

internal enum class Circle { Done, Current, Todo }

@Composable
internal fun StatusCircle(state: Circle, number: String) {
    val base = Modifier.size(22.dp)
    val modifier = when (state) {
        Circle.Done -> base.background(AccentSoft, CircleShape)
        Circle.Current -> base.border(BorderStroke(1.dp, Accent), CircleShape)
        Circle.Todo -> base.border(BorderStroke(1.dp, Line), CircleShape)
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (state == Circle.Done) CheckMark() else Text(number, style = MaterialTheme.typography.labelLarge, color = if (state == Circle.Current) Accent else Muted)
    }
}

@Composable
private fun CheckMark() {
    val accent = Accent
    Canvas(Modifier.size(12.dp)) {
        val w = 1.5.dp.toPx()
        drawLine(accent, Offset(size.width * 0.1f, size.height * 0.55f), Offset(size.width * 0.4f, size.height * 0.85f), w, StrokeCap.Round)
        drawLine(accent, Offset(size.width * 0.4f, size.height * 0.85f), Offset(size.width * 0.92f, size.height * 0.2f), w, StrokeCap.Round)
    }
}

@Composable
fun UnitScreen(unitId: String, onBack: () -> Unit, onStep: (StepRef) -> Unit) {
    val context = LocalContext.current
    val unit = remember(unitId) { Content.lessons(context).firstOrNull { it.id == unitId } }
    val progress = rememberProgress()
    if (unit == null) return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
        Text(unit.title.text(), style = MaterialTheme.typography.displayLarge)
        Spacer(Modifier.height(12.dp))
        unit.steps.indices.forEach { i ->
            val ref = StepRef(unit, i)
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            Row(Modifier.fillMaxWidth().clickable { onStep(ref) }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusCircle(if (ref.id in progress.done) Circle.Done else Circle.Todo, "")
                Text(ref.step.title(), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge, color = TextColor)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
    }
}
