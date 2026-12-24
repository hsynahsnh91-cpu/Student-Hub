package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.StudentHubTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiMessage
import com.example.ui.viewmodel.ZenOrientationMode
import com.example.util.NotificationHelper

enum class HubDestination(
    val labelAr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    TIMER("المؤقت", Icons.Rounded.Timer, Icons.Outlined.Timer, "nav_timer"),
    TASKS("المهام", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle, "nav_tasks"),
    STATS("الإحصاءات", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    SETTINGS("الإعدادات", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        handleLaunchIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val timerState by viewModel.timerState.collectAsStateWithLifecycle()

            DisposableEffect(timerState.isRunning, settings.keepScreenOn, timerState.isZenMode) {
                val shouldKeepOn = settings.keepScreenOn && (timerState.isRunning || timerState.isZenMode)
                if (shouldKeepOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Dynamic zero-flicker orientation & true immersive fullscreen bars in Zen Mode
            DisposableEffect(timerState.isZenMode, timerState.zenOrientation) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (timerState.isZenMode) {
                    requestedOrientation = when (timerState.zenOrientation) {
                        ZenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        ZenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
                onDispose {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            StudentHubTheme(themeMode = settings.themeMode) {
                StudentHubApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_QUICK_FOCUS, false) == true) {
            intent.removeExtra(EXTRA_OPEN_QUICK_FOCUS)
            viewModel.handleQuickFocusLaunch()
        }
    }

    companion object {
        const val EXTRA_OPEN_QUICK_FOCUS = "extra_open_quick_focus"
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }
}

@Composable
private fun StudentHubApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(HubDestination.TIMER) }
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (!granted) {
                viewModel.setNotificationsEnabled(false)
            }
        },
    )

    val requestNotificationIfNeeded = remember(context) {
        {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted && settings.notificationsEnabled) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            when (msg) {
                is UiMessage.Snack -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    BackHandler(enabled = timerState.isZenMode || currentDestination != HubDestination.TIMER) {
        when {
            timerState.isZenMode -> viewModel.toggleZenMode(false)
            currentDestination != HubDestination.TIMER -> currentDestination = HubDestination.TIMER
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !timerState.isZenMode) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        HubDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelAr,
                                    )
                                },
                                label = { Text(dest.labelAr) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !timerState.isZenMode) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        HubDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelAr,
                                    )
                                },
                                label = { Text(dest.labelAr) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentDestination,
                    transitionSpec = {
                        (fadeIn(tween(130, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(140, easing = FastOutSlowInEasing))) togetherWith
                            fadeOut(tween(95, easing = FastOutSlowInEasing))
                    },
                    label = "hub_screen_transition",
                    modifier = Modifier.weight(1f),
                ) { dest ->
                    when (dest) {
                        HubDestination.TIMER -> TimerScreen(
                            timerState = timerState,
                            settings = settings,
                            categories = categories,
                            presets = presets,
                            todayMinutes = (analytics.todaySeconds / 60L).toInt(),
                            onSelectMode = viewModel::selectMode,
                            onStartPause = {
                                if (!timerState.isRunning) requestNotificationIfNeeded()
                                viewModel.startOrPause()
                            },
                            onReset = viewModel::resetTimer,
                            onSkip = viewModel::skipPhase,
                            onRecordLap = viewModel::recordLap,
                            onFinishStopwatchSave = viewModel::finishStopwatchAndSave,
                            onFinishFlowStartBreak = viewModel::finishFlowAndStartBreak,
                            onAdjustMillis = viewModel::adjustCountdownMillis,
                            onSetCountdownSeconds = viewModel::setCountdownDurationSeconds,
                            onSelectCategory = viewModel::selectCategory,
                            onClearLinkedTask = { viewModel.selectTaskForFocus(null) },
                            onApplyPreset = viewModel::applyPreset,
                            onCreatePreset = viewModel::saveCustomPreset,
                            onDeletePreset = viewModel::deletePreset,
                            onSelectAmbientSound = viewModel::setAmbientSound,
                            onVolumeChange = viewModel::setAmbientVolume,
                            onUpdateIntervalConfig = viewModel::updateIntervalConfig,
                            onToggleZenMode = viewModel::toggleZenMode,
                            onToggleZenOrientation = viewModel::toggleZenOrientation,
                            onDismissStrictWarning = viewModel::dismissStrictWarning,
                            onGoToTasks = { currentDestination = HubDestination.TASKS },
                        )

                        HubDestination.TASKS -> TasksScreen(
                            tasks = tasks,
                            categories = categories,
                            activeTaskId = timerState.selectedTaskId,
                            onAddTask = viewModel::addTask,
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onDeleteTask = viewModel::deleteTask,
                            onStartTaskFocus = { task ->
                                viewModel.selectTaskForFocus(task)
                                currentDestination = HubDestination.TIMER
                            },
                        )

                        HubDestination.STATS -> StatsScreen(
                            analytics = analytics,
                            sessions = sessions,
                            categories = categories,
                            dailyGoalMinutes = settings.dailyGoalMinutes,
                            onAddManualSession = viewModel::addManualSession,
                            onDeleteSession = viewModel::deleteSession,
                            onExportCsv = viewModel::exportSessionsCsv,
                        )

                        HubDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            categories = categories,
                            onThemeModeChange = viewModel::setThemeMode,
                            onDailyGoalChange = viewModel::setDailyGoalMinutes,
                            onAutoStartBreakChange = viewModel::setAutoStartBreak,
                            onAutoStartNextFocusChange = viewModel::setAutoStartNextFocus,
                            onKeepScreenOnChange = viewModel::setKeepScreenOn,
                            onSoundChange = viewModel::setSoundEnabled,
                            onHapticChange = viewModel::setHapticEnabled,
                            onNotificationsChange = { enabled ->
                                viewModel.setNotificationsEnabled(enabled)
                                if (enabled) requestNotificationIfNeeded()
                            },
                            onStrictAlertChange = viewModel::setStrictFocusAlert,
                            onHideSecondsChange = viewModel::setHideSecondsInFocus,
                            onAutoDndChange = viewModel::setAutoDndEnabled,
                            onFlowDivisorChange = viewModel::setFlowBreakDivisor,
                            onAddCategory = viewModel::addCategory,
                            onDeleteCategory = viewModel::deleteCategory,
                            onExportCsv = viewModel::exportSessionsCsv,
                            onClearSessions = viewModel::clearAllSessions,
                            onResetAll = viewModel::resetAllData,
                        )
                    }
                }
            }
        }
    }
}
