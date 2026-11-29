package com.mono.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

enum class Screen { HOME, DRAWER, SETTINGS }

class MainActivity : ComponentActivity() {

    private val vm: AppsViewModel by viewModels()
    private val homePresses = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = MonoPrefs(this)
        setContent {
            MonoTheme(prefs) {
                LauncherRoot(vm, prefs, homePresses.intValue)
            }
        }
    }

    // Pressing the Home button while Mono is already open brings us back to the home screen.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homePresses.intValue++
        }
    }
}

@Composable
fun LauncherRoot(vm: AppsViewModel, prefs: MonoPrefs, homePress: Int) {
    val c = LocalMono.current
    val apps by vm.apps.collectAsState()
    var screen by remember { mutableStateOf(Screen.HOME) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }

    LaunchedEffect(homePress) { screen = Screen.HOME }
    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Crossfade(targetState = screen, label = "screen") { s ->
            when (s) {
                Screen.HOME -> HomeScreen(
                    apps = apps,
                    prefs = prefs,
                    onOpenDrawer = { screen = Screen.DRAWER },
                    onOpenSettings = { screen = Screen.SETTINGS },
                    onAppMenu = { menuApp = it }
                )
                Screen.DRAWER -> DrawerScreen(
                    apps = apps,
                    prefs = prefs,
                    onLaunched = { screen = Screen.HOME },
                    onAppMenu = { menuApp = it }
                )
                Screen.SETTINGS -> SettingsScreen(
                    prefs = prefs,
                    onClose = { screen = Screen.HOME }
                )
            }
        }
    }

    menuApp?.let { app ->
        AppMenuDialog(app = app, prefs = prefs, onDismiss = { menuApp = null })
    }
}
