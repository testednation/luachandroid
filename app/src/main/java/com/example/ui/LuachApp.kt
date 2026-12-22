package com.example.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.calendar.ZmanimEngine
import com.example.ui.components.CityPickerBottomSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HolidaysAndToolsScreen
import com.example.ui.screens.SyncAndSettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.ZmanimScreen
import com.example.ui.theme.LuachTheme
import kotlinx.coroutines.launch

private data class NavItemSpec(
    val tab: LuachTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(LuachTab.TODAY, R.string.nav_today, Icons.Filled.WbSunny, Icons.Outlined.WbSunny),
    NavItemSpec(LuachTab.CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItemSpec(LuachTab.ZMANIM, R.string.nav_zmanim, Icons.Filled.AccessTime, Icons.Outlined.AccessTime),
    NavItemSpec(LuachTab.HOLIDAYS, R.string.nav_holidays, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItemSpec(LuachTab.SYNC, R.string.nav_sync, Icons.Filled.Sync, Icons.Outlined.Sync)
)

@Composable
fun LuachApp(
    viewModel: LuachViewModel,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = state.activeTab != LuachTab.TODAY) {
        viewModel.selectTab(LuachTab.TODAY)
    }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.refreshPermissions()
        val granted = grants.values.all { it }
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Android Calendar connected!" else "Calendar permission denied. You can still export single events."
            )
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Notifications enabled for Shabbat, Omer & Milestones!" else "Notification permission denied."
            )
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            viewModel.detectGpsLocation()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Location permission denied. Select a city manually.")
            }
        }
    }

    fun launchSafeIntent(intent: Intent, fallbackMsg: String) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            coroutineScope.launch { snackbarHostState.showSnackbar(fallbackMsg) }
        }
    }

    fun requestCalendarPermissions() {
        calendarPermLauncher.launch(
            arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        )
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissions()
        }
    }

    fun requestGpsLocation() {
        if (state.hasLocationPermission) {
            viewModel.detectGpsLocation()
        } else {
            locationPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LuachTheme(
        themePreference = state.settings.themePreference,
        coverColorway = state.settings.coverColorway
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 2.dp
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag("nav_${item.tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            NAV_ITEMS.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    modifier = Modifier.testTag("rail_${item.tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(item.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Crossfade(
                            targetState = state.activeTab,
                            animationSpec = tween(durationMillis = 200),
                            label = "luach_tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                LuachTab.TODAY -> TodayScreen(
                                    state = state,
                                    onOpenCityPicker = { viewModel.setShowCityPicker(true) },
                                    onNavigateToTab = { viewModel.selectTab(it) },
                                    onOpenLifeSubTab = { viewModel.openLifeSubTab(it) },
                                    onOpenZmanimSubTab = { viewModel.openZmanimSubTab(it) },
                                    onSaveDailyReflection = viewModel::saveDailyReflection,
                                    onShareShabbatCard = {
                                        viewModel.buildShabbatShareCardIntent()
                                            .onSuccess { intent ->
                                                launchSafeIntent(
                                                    Intent.createChooser(intent, "Share Shabbat Card"),
                                                    "No sharing app found on this device."
                                                )
                                            }
                                            .onFailure { err ->
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("Could not render card: ${err.message}")
                                                }
                                            }
                                    },
                                    onExportShabbat = { shabbat ->
                                        launchSafeIntent(
                                            viewModel.buildExportShabbatIntent(shabbat),
                                            "No calendar app found to open event editor."
                                        )
                                    },
                                    onExportHoliday = { holiday ->
                                        launchSafeIntent(
                                            viewModel.buildExportHolidayIntent(holiday),
                                            "No calendar app found to open event editor."
                                        )
                                    },
                                    onRequestCalendarPermission = ::requestCalendarPermissions
                                )

                                LuachTab.CALENDAR -> CalendarScreen(
                                    state = state,
                                    onSetMode = viewModel::setCalendarMode,
                                    onSetLayoutMode = viewModel::setPlannerLayoutMode,
                                    onNavigateMonth = viewModel::navigateMonth,
                                    onShiftWeek = viewModel::shiftSelectedWeek,
                                    onJumpToToday = viewModel::jumpCalendarToToday,
                                    onSelectDate = viewModel::selectDate,
                                    onSaveDailyReflection = viewModel::saveDailyReflection,
                                    onExportSelectedDay = { heb, greg, label ->
                                        launchSafeIntent(
                                            viewModel.buildExportDateIntent(heb, greg, label),
                                            "No calendar app found to open event editor."
                                        )
                                    }
                                )

                                LuachTab.ZMANIM -> ZmanimScreen(
                                    state = state,
                                    onSelectSubTab = viewModel::setZmanimSubTab,
                                    onStepDate = viewModel::stepZmanimDate,
                                    onJumpToday = { viewModel.setZmanimDate(state.todayDate) },
                                    onOpenCityPicker = { viewModel.setShowCityPicker(true) },
                                    onOpenSecondaryCityPicker = { viewModel.setShowSecondaryCityPicker(true) },
                                    onClearSecondaryCity = { viewModel.selectSecondaryCity(null) },
                                    onRequestGps = ::requestGpsLocation,
                                    onSetOpinion = viewModel::setZmanimOpinion,
                                    onSetElevation = viewModel::setElevationMeters,
                                    onTogglePinZman = viewModel::togglePinnedZman
                                )

                                LuachTab.HOLIDAYS -> HolidaysAndToolsScreen(
                                    state = state,
                                    onSelectSubTab = viewModel::setHolidaysSubTab,
                                    onAddMilestone = viewModel::addMilestone,
                                    onDeleteMilestone = viewModel::deleteMilestone,
                                    onExportMilestone = { occ ->
                                        launchSafeIntent(
                                            viewModel.buildExportMilestoneIntent(occ),
                                            "No calendar app found to open event editor."
                                        )
                                    },
                                    onToggleStudyCompleted = viewModel::toggleStudyCompleted,
                                    onToggleOmerDay = viewModel::toggleOmerDay,
                                    onChangeOmerNusach = viewModel::setOmerNusach,
                                    onSelectFilter = viewModel::setHolidayFilter,
                                    onStepHolidayYear = viewModel::stepHolidayYear,
                                    onExportHoliday = { holiday ->
                                        launchSafeIntent(
                                            viewModel.buildExportHolidayIntent(holiday),
                                            "No calendar app found to open event editor."
                                        )
                                    },
                                    onChangeConverterDirection = viewModel::setConverterDirection,
                                    onUpdateConverterGreg = viewModel::updateConverterGregorian,
                                    onUpdateConverterHeb = viewModel::updateConverterHebrew,
                                    onResetConverterToToday = viewModel::resetConverterToToday,
                                    onJumpToCalendarDate = viewModel::jumpCalendarToDate,
                                    onExportDate = { heb, greg, label ->
                                        launchSafeIntent(
                                            viewModel.buildExportDateIntent(heb, greg, label),
                                            "No calendar app found to open event editor."
                                        )
                                    }
                                )

                                LuachTab.SYNC -> SyncAndSettingsScreen(
                                    state = state,
                                    userDisplayName = userDisplayName,
                                    userEmail = userEmail,
                                    onSignOut = onSignOut,
                                    onRequestCalendarPermission = ::requestCalendarPermissions,
                                    onSelectCalendar = viewModel::selectTargetCalendar,
                                    onUpdateSyncOptions = viewModel::updateSyncOptions,
                                    onSyncNow = viewModel::syncToAndroidCalendar,
                                    onClearSynced = viewModel::clearSyncedCalendarEvents,
                                    onRequestNotificationPermission = ::requestNotificationPermission,
                                    onUpdateNotificationPrefs = viewModel::updateNotificationPrefs,
                                    onRefreshNotificationSchedule = viewModel::refreshNotificationSchedule,
                                    onSendTestNotification = viewModel::sendTestNotification,
                                    onOpenCityPicker = { viewModel.setShowCityPicker(true) },
                                    onSetIsraelMode = viewModel::setIsraelMode,
                                    onSetCandleMinutes = viewModel::setCandleLightingMinutes,
                                    onSetHavdalahOpinion = viewModel::setHavdalahOpinion,
                                    onSetTheme = viewModel::setThemePreference,
                                    onSetCoverColorway = viewModel::setCoverColorway,
                                    onSetPlannerStyle = viewModel::setPlannerStyle
                                )
                            }
                        }
                    }
                }
            }

            if (state.showCityPicker) {
                CityPickerBottomSheet(
                    currentCity = state.settings.location,
                    isDetectingGps = state.isDetectingLocation,
                    onSelectCity = viewModel::selectCity,
                    onUseGps = ::requestGpsLocation,
                    onDismiss = { viewModel.setShowCityPicker(false) }
                )
            }

            if (state.showSecondaryCityPicker) {
                CityPickerBottomSheet(
                    currentCity = state.settings.secondaryCity ?: ZmanimEngine.WORLD_CITIES[0],
                    isDetectingGps = false,
                    onSelectCity = { viewModel.selectSecondaryCity(it) },
                    onUseGps = { viewModel.selectSecondaryCity(ZmanimEngine.WORLD_CITIES[0]) },
                    onDismiss = { viewModel.setShowSecondaryCityPicker(false) }
                )
            }
        }
    }
}
