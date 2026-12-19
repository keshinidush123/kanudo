package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AlarmEntity
import com.example.ui.ChronoViewModel
import com.example.ui.LocalChronoStrings
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.BedsideClockOverlay
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.ClockStudioScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.stringsFor
import com.example.ui.theme.ChronoTheme
import kotlinx.coroutines.launch

enum class ChronoTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CLOCK(Icons.Filled.Schedule, Icons.Outlined.Schedule),
    FACES(Icons.Filled.Palette, Icons.Outlined.Palette),
    ALARM(Icons.Filled.Alarm, Icons.Outlined.Alarm),
    TIMER(Icons.Filled.HourglassBottom, Icons.Outlined.HourglassEmpty),
    STOPWATCH(Icons.Filled.Timer, Icons.Outlined.Timer)
}

class MainActivity : ComponentActivity() {
    private val viewModel: ChronoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTab = intent?.getIntExtra("open_tab", 0)?.let { idx ->
            ChronoTab.entries.getOrNull(idx)
        } ?: ChronoTab.CLOCK

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val strings = remember(settings.language) { stringsFor(settings.language) }

            ChronoTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(LocalChronoStrings provides strings) {
                    ChronoRootApp(
                        viewModel = viewModel,
                        initialTab = initialTab,
                        onKeepScreenOnChanged = { keepOn ->
                            if (keepOn) {
                                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            } else {
                                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChronoRootApp(
    viewModel: ChronoViewModel,
    initialTab: ChronoTab,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalChronoStrings.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val worldCities by viewModel.worldCities.collectAsStateWithLifecycle()
    val presets by viewModel.timerPresets.collectAsStateWithLifecycle()
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val stopwatch by viewModel.stopwatch.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(initialTab) }
    var showSettings by remember { mutableStateOf(false) }
    var showBedside by rememberSaveable { mutableStateOf(false) }
    var showAddCitySheet by remember { mutableStateOf(false) }
    var showAlarmEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showNewTimerSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Keep screen awake during bedside night mode
    DisposableEffect(showBedside) {
        onKeepScreenOnChanged(showBedside)
        onDispose { if (showBedside) onKeepScreenOnChanged(false) }
    }

    // Android 13+ notification runtime permission flow
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val nextAlarmMillis = remember(alarms, nowMillis) {
        alarms
            .filter { it.isEnabled }
            .minOfOrNull { viewModel.alarmScheduler.computeNextTriggerMillis(it.hour, it.minute, it.repeatDaysMask, nowMillis) }
    }

    val tabLabel: (ChronoTab) -> String = { tab ->
        when (tab) {
            ChronoTab.CLOCK -> strings.tabClock
            ChronoTab.FACES -> strings.tabFaces
            ChronoTab.ALARM -> strings.tabAlarm
            ChronoTab.TIMER -> strings.tabTimer
            ChronoTab.STOPWATCH -> strings.tabStopwatch
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudOff,
                                    contentDescription = strings.offlineBadge,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.offlineBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    title = {
                        Text(
                            text = tabLabel(currentTab),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.settings,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        ChronoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (currentTab) {
                    ChronoTab.ALARM -> {
                        FloatingActionButton(
                            onClick = {
                                editingAlarm = null
                                showAlarmEditor = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_alarm")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.newAlarm)
                        }
                    }
                    ChronoTab.TIMER -> {
                        FloatingActionButton(
                            onClick = { showNewTimerSheet = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_timer")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.addTimer)
                        }
                    }
                    ChronoTab.CLOCK, ChronoTab.FACES, ChronoTab.STOPWATCH -> Unit
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        ChronoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = { Text(tabLabel(tab), maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val contentPadding = if (useRail) {
                        PaddingValues(
                            top = innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding()
                        )
                    } else {
                        innerPadding
                    }

                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "tab_transition"
                    ) { tab ->
                        when (tab) {
                            ChronoTab.CLOCK -> ClockScreen(
                                nowMillis = nowMillis,
                                settings = settings,
                                worldCities = worldCities,
                                onStyleChange = viewModel::setClockStyle,
                                onAddCity = viewModel::addWorldCity,
                                onDeleteCity = viewModel::deleteWorldCity,
                                onOpenBedside = { showBedside = true },
                                onOpenStudio = { currentTab = ChronoTab.FACES },
                                contentPadding = contentPadding,
                                showAddCitySheet = showAddCitySheet,
                                onOpenAddCitySheet = { showAddCitySheet = true },
                                onDismissAddCitySheet = { showAddCitySheet = false }
                            )

                            ChronoTab.FACES -> ClockStudioScreen(
                                savedConfig = settings.clockFaceConfig,
                                is24Hour = settings.is24Hour,
                                language = settings.language,
                                nowMillis = nowMillis,
                                onApplyConfig = viewModel::updateClockFaceConfig,
                                onShowMessage = { msg ->
                                    scope.launch {
                                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                    }
                                },
                                contentPadding = contentPadding
                            )

                            ChronoTab.ALARM -> AlarmScreen(
                                alarms = alarms,
                                nowMillis = nowMillis,
                                settings = settings,
                                nextAlarmMillis = nextAlarmMillis,
                                needsNotificationPermission = !hasNotificationPermission &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onToggleAlarm = viewModel::toggleAlarm,
                                onSaveAlarm = viewModel::saveAlarm,
                                onDeleteAlarm = { alarm ->
                                    viewModel.deleteAlarm(alarm)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = strings.alarmDeleted,
                                            actionLabel = strings.undo,
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.undoDeleteAlarm()
                                        }
                                    }
                                },
                                editingAlarm = editingAlarm,
                                showEditorSheet = showAlarmEditor,
                                onOpenEditor = {
                                    editingAlarm = it
                                    showAlarmEditor = true
                                },
                                onDismissEditor = {
                                    showAlarmEditor = false
                                    editingAlarm = null
                                },
                                contentPadding = contentPadding
                            )

                            ChronoTab.TIMER -> TimerScreen(
                                timers = timers,
                                presets = presets,
                                onStartTimer = viewModel::startNewTimer,
                                onToggleTimer = viewModel::toggleTimer,
                                onAddMinute = viewModel::addMinuteToTimer,
                                onResetTimer = viewModel::resetTimer,
                                onRemoveTimer = viewModel::removeTimer,
                                onDeletePreset = viewModel::deleteTimerPreset,
                                showNewTimerSheet = showNewTimerSheet,
                                onDismissNewTimerSheet = { showNewTimerSheet = false },
                                contentPadding = contentPadding
                            )

                            ChronoTab.STOPWATCH -> StopwatchScreen(
                                state = stopwatch,
                                onToggle = viewModel::toggleStopwatch,
                                onLap = viewModel::recordLap,
                                onReset = viewModel::resetStopwatch,
                                contentPadding = contentPadding
                            )
                        }
                    }
                }
            }
        }

        if (showBedside) {
            BedsideClockOverlay(
                nowMillis = nowMillis,
                settings = settings,
                onBrightnessChange = viewModel::setBedsideBrightness,
                onExit = { showBedside = false }
            )
        }

        if (showSettings) {
            SettingsBottomSheet(
                settings = settings,
                on24HourChange = viewModel::set24Hour,
                onShowSecondsChange = viewModel::setShowSeconds,
                onClockStyleChange = viewModel::setClockStyle,
                onThemeModeChange = viewModel::setThemeMode,
                onLanguageChange = viewModel::setLanguage,
                onDismiss = { showSettings = false }
            )
        }
    }
}
