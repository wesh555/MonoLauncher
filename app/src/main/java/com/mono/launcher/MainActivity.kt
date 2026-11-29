package com.mono.launcher

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size

enum class Screen { HOME, DRAWER, SETTINGS, NOTES }

/** How one screen replaces another: the drawer rises, notes slide in from the left, the rest zoom softly. */
private fun screenTransition(from: Screen, to: Screen): ContentTransform = when {
    to == Screen.DRAWER ->
        (slideInVertically(animationSpec = tween(420)) { it / 4 } +
            fadeIn(tween(320)) +
            scaleIn(tween(420), initialScale = 0.94f)) togetherWith
            (fadeOut(tween(220)) + scaleOut(tween(420), targetScale = 1.06f))
    from == Screen.DRAWER ->
        (fadeIn(tween(320)) + scaleIn(tween(420), initialScale = 1.06f)) togetherWith
            (slideOutVertically(animationSpec = tween(380)) { it / 4 } +
                fadeOut(tween(260)) +
                scaleOut(tween(380), targetScale = 0.94f))
    to == Screen.NOTES ->
        (slideInHorizontally(animationSpec = tween(420)) { -it } + fadeIn(tween(300))) togetherWith
            (slideOutHorizontally(animationSpec = tween(420)) { it / 3 } + fadeOut(tween(260)))
    from == Screen.NOTES ->
        (slideInHorizontally(animationSpec = tween(420)) { it / 3 } + fadeIn(tween(300))) togetherWith
            (slideOutHorizontally(animationSpec = tween(420)) { -it } + fadeOut(tween(260)))
    else ->
        (fadeIn(tween(320)) + scaleIn(tween(380), initialScale = 0.96f)) togetherWith
            (fadeOut(tween(220)) + scaleOut(tween(380), targetScale = 1.04f))
}

class MainActivity : ComponentActivity() {

    private val vm: AppsViewModel by viewModels()
    private val homePresses = mutableIntStateOf(0)
    private val isActive = mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Zoom animation when Mono opens/closes (for example pressing Home from an app).
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, R.anim.launcher_in, R.anim.app_out)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, R.anim.app_in, R.anim.launcher_out)
        }
        val prefs = MonoPrefs(this)
        setContent {
            MonoTheme(prefs) {
                LauncherRoot(vm, prefs, homePresses.intValue, isActive.value)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActive.value = true
    }

    override fun onPause() {
        super.onPause()
        isActive.value = false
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
fun LauncherRoot(vm: AppsViewModel, prefs: MonoPrefs, homePress: Int, active: Boolean) {
    val apps by vm.apps.collectAsState()
    var screen by remember { mutableStateOf(Screen.HOME) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var control by remember { mutableStateOf(false) }

    LaunchedEffect(homePress) {
        screen = Screen.HOME
        control = false
        menuApp = null
    }
    BackHandler(enabled = menuApp != null || control || screen != Screen.HOME) {
        when {
            menuApp != null -> menuApp = null
            control -> control = false
            else -> screen = Screen.HOME
        }
    }

    // One slow animation clock + phone tilt shared by the backdrop and every glass panel.
    val infinite = rememberInfiniteTransition(label = "backdrop")
    val moving = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(90_000, easing = LinearEasing)),
        label = "t"
    )
    val still = remember { mutableStateOf(0.12f) }
    val tilt = rememberTilt(prefs.tilt && active)
    val screenSize = remember { mutableStateOf(Size.Zero) }
    val ripples = remember { RippleState() }
    val backdrop = remember(prefs.aurora) {
        Backdrop(if (prefs.aurora) moving else still, tilt, screenSize)
    }

    CompositionLocalProvider(
        LocalBackdrop provides backdrop,
        LocalGlass provides prefs.glass
    ) {
        Box(Modifier.fillMaxSize().rippleTracker(ripples, prefs.ripples)) {
            AuroraBackground()

            AnimatedContent(
                targetState = screen,
                transitionSpec = { screenTransition(initialState, targetState) },
                label = "screen"
            ) { s ->
                when (s) {
                    Screen.HOME -> HomeScreen(
                        apps = apps,
                        prefs = prefs,
                        onOpenDrawer = { screen = Screen.DRAWER },
                        onOpenSettings = { screen = Screen.SETTINGS },
                        onOpenControl = { control = true },
                        onOpenNotes = { screen = Screen.NOTES },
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
                    Screen.NOTES -> NotesScreen(
                        prefs = prefs,
                        onClose = { screen = Screen.HOME }
                    )
                }
            }

            AnimatedVisibility(
                visible = control,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                ControlCenter(
                    prefs = prefs,
                    onClose = { control = false },
                    onOpenSettings = {
                        control = false
                        screen = Screen.SETTINGS
                    },
                    onOpenNotes = {
                        control = false
                        screen = Screen.NOTES
                    }
                )
            }

            menuApp?.let { app ->
                AppMenuOverlay(app = app, prefs = prefs, onDismiss = { menuApp = null })
            }

            TouchRipples(ripples)
        }
    }
}
