package me.m4sak1.m4na

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val vm by viewModels<StudyViewModel>()

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()

        setContent {
            M4naTheme(accent = vm.accent, themeMode = vm.themeMode) {
                M4naRoot(vm = vm)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

private fun tabDepth(tab: MainTab): Int = when (tab) {
    MainTab.Home -> 0
    MainTab.Analytics -> 1
    MainTab.Settings -> 2
}

@Composable
private fun M4naRoot(vm: StudyViewModel) {
    val context = LocalContext.current
    val timer by vm.timerState.collectAsStateWithLifecycle()

    LaunchedEffect(vm.statusBanner) {
        val msg = vm.statusBanner ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        vm.consumeStatusBanner()
    }

    BackHandler(enabled = vm.pendingSubjectForModeSelect != null) {
        vm.dismissModeSelector()
    }

    BackHandler(enabled = vm.pendingSubjectForModeSelect == null && !timer.active && vm.currentTab == MainTab.Settings && vm.settingsPage != SettingsPage.Root) {
        vm.backFromSettingsPage()
    }

    val navEase = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val slideTween = tween<IntOffset>(durationMillis = 260, easing = navEase)
    val scaleTween = tween<Float>(durationMillis = 250, easing = navEase)

    Box(modifier = Modifier.fillMaxSize()) {
        // Main 3-tab content with m4mo-compliant transitions
        AnimatedContent(
            targetState = vm.currentTab,
            transitionSpec = {
                val forward = tabDepth(targetState) >= tabDepth(initialState)
                if (forward) {
                    (slideInHorizontally(slideTween) { (it * 0.16f).toInt() } +
                        scaleIn(scaleTween, initialScale = 0.97f) +
                        fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(slideTween) { -(it * 0.08f).toInt() } +
                            scaleOut(scaleTween, targetScale = 0.98f) +
                            fadeOut(tween(120)))
                } else {
                    (slideInHorizontally(slideTween) { -(it * 0.16f).toInt() } +
                        scaleIn(scaleTween, initialScale = 0.97f) +
                        fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(slideTween) { (it * 0.18f).toInt() } +
                            scaleOut(scaleTween, targetScale = 0.97f) +
                            fadeOut(tween(120)))
                }
            },
            label = "mainTabContent"
        ) { tab ->
            when (tab) {
                MainTab.Home -> StudyHomeScreen(vm = vm)
                MainTab.Analytics -> StudyAnalyticsScreen(vm = vm)
                MainTab.Settings -> StudySettingsScreen(vm = vm)
            }
        }

        // Floating Pill Bottom Navigation (hidden in settings subpages & active overlays)
        val showBottomBar = !timer.active &&
            vm.pendingSubjectForModeSelect == null &&
            !(vm.currentTab == MainTab.Settings && vm.settingsPage != SettingsPage.Root)

        AnimatedVisibility(
            visible = showBottomBar,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            StudyBottomBar(
                currentTab = vm.currentTab,
                onSelectTab = vm::selectTab
            )
        }

        // Mode Selection Overlay (Clock Loader 20 / Timer 3 Alt 1)
        AnimatedVisibility(
            visible = vm.pendingSubjectForModeSelect != null && !timer.active,
            enter = fadeIn(tween(200)) + scaleIn(scaleTween, initialScale = 0.96f),
            exit = fadeOut(tween(150)) + scaleOut(scaleTween, targetScale = 0.96f)
        ) {
            vm.pendingSubjectForModeSelect?.let { subject ->
                StudyModeSelectorOverlay(
                    subject = subject,
                    backgroundPreset = vm.sessionBackgroundPreset,
                    pomodoroConfig = vm.pomodoroConfig,
                    onSelectMode = { mode -> vm.startStudy(subject, mode) },
                    onDismiss = vm::dismissModeSelector
                )
            }
        }

        // Active Study Session Overlay
        AnimatedVisibility(
            visible = timer.active,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            ActiveStudyScreen(
                timer = timer,
                backgroundPreset = vm.currentStudyBackground(timer),
                onTogglePause = vm::togglePauseStudy,
                onFinish = vm::finishStudy
            )
        }
    }
}
