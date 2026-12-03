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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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

    Box(modifier = Modifier.fillMaxSize()) {
        // Main 3-tab content
        AnimatedContent(
            targetState = vm.currentTab,
            transitionSpec = {
                fadeIn(M4naMotion.effectsTween(180)) togetherWith fadeOut(M4naMotion.effectsTween(120))
            },
            label = "mainTabContent"
        ) { tab ->
            when (tab) {
                MainTab.Home -> StudyHomeScreen(vm = vm)
                MainTab.Analytics -> StudyAnalyticsScreen(vm = vm)
                MainTab.Settings -> StudySettingsScreen(vm = vm)
            }
        }

        // Floating Pill Bottom Navigation
        if (!timer.active && vm.pendingSubjectForModeSelect == null) {
            StudyBottomBar(
                currentTab = vm.currentTab,
                onSelectTab = vm::selectTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Mode Selection Overlay (Clock Loader 20 / Timer 3 Alt 1)
        AnimatedVisibility(
            visible = vm.pendingSubjectForModeSelect != null && !timer.active,
            enter = fadeIn(M4naMotion.effectsTween(220)) + scaleIn(M4naMotion.expressiveSpatial(), initialScale = 0.96f),
            exit = fadeOut(M4naMotion.effectsTween(160)) + scaleOut(M4naMotion.expressiveSpring(), targetScale = 0.96f)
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
            enter = fadeIn(M4naMotion.effectsTween(220)),
            exit = fadeOut(M4naMotion.effectsTween(180))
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
