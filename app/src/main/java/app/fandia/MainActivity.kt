package app.fandia

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.fandia.chords.ChordDetailScreen
import app.fandia.chords.ChordsScreen
import app.fandia.learn.LearnScreen
import app.fandia.learn.StepScreen
import app.fandia.learn.UnitScreen
import app.fandia.songs.SongScreen
import app.fandia.songs.SongsScreen
import app.fandia.tune.TuneScreen
import app.fandia.ui.theme.AccentSoft
import app.fandia.ui.theme.Bg
import app.fandia.ui.theme.FandiaColors
import app.fandia.ui.theme.FandiaTheme
import app.fandia.ui.theme.Line
import app.fandia.ui.theme.Muted
import app.fandia.ui.theme.Text as TextColor

private enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Learn("learn", R.string.tab_learn, R.drawable.ic_learn),
    Chords("chords", R.string.tab_chords, R.drawable.ic_chords),
    Songs("songs", R.string.tab_songs, R.drawable.ic_songs),
    Tune("tune", R.string.tab_tune, R.drawable.ic_tune),
}

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // auto: dark icons on the light scrim, light icons on the dark scrim.
        val light = FandiaColors.Light.bg.toArgb()
        val dark = FandiaColors.Dark.bg.toArgb()
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.auto(light, dark), navigationBarStyle = SystemBarStyle.auto(light, dark))
        super.onCreate(savedInstanceState)
        // Georgian is the app default regardless of phone language; applied once (after super: AppCompat needs a live delegate on API 33+) so later user choices in system settings stick.
        val prefs = getSharedPreferences("fandia", MODE_PRIVATE)
        if (!prefs.getBoolean("locale_default_applied", false)) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ka"))
            prefs.edit().putBoolean("locale_default_applied", true).apply()
        }
        setContent { FandiaTheme { FandiaApp() } }
    }
}

@Composable
private fun FandiaApp() {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route
    fun goTab(tab: Tab) {
        // A detail opened from another tab (e.g. a song from Learn) has no list of its own below it: fall through and navigate.
        if (current?.startsWith(tab.route) == true && nav.popBackStack(tab.route, inclusive = false)) return
        nav.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        containerColor = Bg,
        bottomBar = {
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                NavigationBar(containerColor = Bg, tonalElevation = 0.dp) {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = current?.startsWith(tab.route) == true,
                            onClick = { goTab(tab) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(stringResource(tab.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TextColor,
                                selectedTextColor = TextColor,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted,
                                indicatorColor = AccentSoft,
                            ),
                        )
                    }
                }
            }
        },
    ) { pad ->
        NavHost(nav, startDestination = Tab.Learn.route, modifier = Modifier.padding(pad)) {
            composable(Tab.Learn.route) {
                LearnScreen({ nav.navigate("learn/$it") }, { nav.navigate("learn/${it.unit.id}/${it.index}") }) { goTab(Tab.Songs) }
            }
            composable("learn/{unitId}") {
                UnitScreen(it.arguments!!.getString("unitId")!!, { nav.popBackStack() }) { ref -> nav.navigate("learn/${ref.unit.id}/${ref.index}") }
            }
            composable("learn/{unitId}/{index}") {
                StepScreen(
                    it.arguments!!.getString("unitId")!!,
                    it.arguments!!.getString("index")!!.toInt(),
                    onBack = { nav.popBackStack() },
                    onNext = { next ->
                        if (next == null) {
                            nav.popBackStack(Tab.Learn.route, inclusive = false)
                        } else {
                            nav.navigate("learn/${next.unit.id}/${next.index}") { popUpTo("learn/{unitId}/{index}") { inclusive = true } }
                        }
                    },
                    onTuner = { goTab(Tab.Tune) },
                    onChord = { id -> nav.navigate("chords/$id") },
                    onSong = { id -> nav.navigate("songs/$id") },
                )
            }
            composable(Tab.Chords.route) { ChordsScreen { nav.navigate("chords/$it") } }
            composable("chords/{id}") { ChordDetailScreen(it.arguments!!.getString("id")!!, { nav.popBackStack() }) { id -> nav.navigate("chords/$id") } }
            composable(Tab.Songs.route) { SongsScreen { nav.navigate("songs/$it") } }
            composable("songs/{id}") { SongScreen(it.arguments!!.getString("id")!!) { nav.popBackStack() } }
            composable(Tab.Tune.route) { TuneScreen() }
        }
    }
}
