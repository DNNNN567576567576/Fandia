package app.fandia.learn

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import app.fandia.content.LearnUnit
import app.fandia.content.Step

data class StepRef(val unit: LearnUnit, val index: Int) {
    val id get() = "${unit.id}/$index"
    val step: Step get() = unit.steps[index]
}

fun allSteps(units: List<LearnUnit>) = units.flatMap { u -> u.steps.indices.map { StepRef(u, it) } }

/** The first step, in path order, that is not done; null when everything is. */
fun nextStep(units: List<LearnUnit>, done: Set<String>): StepRef? = allSteps(units).firstOrNull { it.id !in done }

/** The step after [ref] in path order; null after the last one. */
fun stepAfter(units: List<LearnUnit>, ref: StepRef): StepRef? = allSteps(units).let { all -> all.getOrNull(all.indexOfFirst { it.id == ref.id } + 1) }

class Progress(private val prefs: SharedPreferences) {
    var done by mutableStateOf(prefs.getStringSet(KEY, null).orEmpty().toSet())
        private set

    fun mark(id: String) {
        done = done + id
        prefs.edit().putStringSet(KEY, done).apply()
    }

    private companion object {
        const val KEY = "learn_done"
    }
}

@Composable
fun rememberProgress(): Progress {
    val context = LocalContext.current
    return remember { Progress(context.getSharedPreferences("fandia", Context.MODE_PRIVATE)) }
}
