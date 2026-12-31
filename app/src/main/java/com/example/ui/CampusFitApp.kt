package com.example.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CampusDate
import com.example.ui.components.ClearAllConfirmDialog
import com.example.ui.components.EditGoalDialog
import com.example.ui.components.LogActivitySheet
import com.example.ui.screens.TodayScreen
import com.example.ui.screens.WeekScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private enum class CampusTab {
    TODAY,
    WEEK
}

@Composable
fun CampusFitApp(
    viewModel: CampusFitViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentTab by rememberSaveable { mutableStateOf(CampusTab.TODAY) }
    var showLogSheet by rememberSaveable { mutableStateOf(false) }
    var showEditGoalDialog by rememberSaveable { mutableStateOf(false) }
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Navigate back to Today tab before exiting from Week tab.
    BackHandler(enabled = currentTab != CampusTab.TODAY) {
        currentTab = CampusTab.TODAY
    }

    // Refresh local calendar date whenever the app returns to foreground.
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Refresh immediately on system date or timezone changes (requires no manifest permissions).
    DisposableEffect(context, viewModel) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                viewModel.refreshDate()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
        }
    }

    // Automatically refresh just after local midnight while the app stays open.
    LaunchedEffect(viewModel) {
        while (isActive) {
            delay(CampusDate.millisUntilNextMidnight())
            viewModel.refreshDate()
        }
    }

    // Present snackbar feedback including Undo for deleted activity entries.
    val snackbarEvent = state.snackbar
    LaunchedEffect(snackbarEvent) {
        if (snackbarEvent == null) return@LaunchedEffect
        val message: String
        val actionLabel: String?
        val duration: SnackbarDuration
        when (snackbarEvent) {
            is CampusFitSnackbar.ActivityDeleted -> {
                val typeLabel = context.getString(snackbarEvent.entry.type.labelRes)
                message = context.getString(
                    R.string.today_entry_deleted_format,
                    typeLabel,
                    snackbarEvent.entry.minutes
                )
                actionLabel = context.getString(R.string.action_undo)
                duration = SnackbarDuration.Long
            }
            is CampusFitSnackbar.WaterLogged -> {
                message = context.getString(R.string.today_water_logged_message)
                actionLabel = null
                duration = SnackbarDuration.Short
            }
            is CampusFitSnackbar.WaterUndone -> {
                message = context.getString(R.string.today_water_undone_message)
                actionLabel = null
                duration = SnackbarDuration.Short
            }
            is CampusFitSnackbar.GoalUpdated -> {
                message = context.getString(
                    R.string.dialog_goal_updated_format,
                    snackbarEvent.goalMinutes
                )
                actionLabel = null
                duration = SnackbarDuration.Short
            }
            is CampusFitSnackbar.DataCleared -> {
                message = context.getString(R.string.clear_all_done_message)
                actionLabel = null
                duration = SnackbarDuration.Short
            }
        }

        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            withDismissAction = true,
            duration = duration
        )
        if (result == SnackbarResult.ActionPerformed && snackbarEvent is CampusFitSnackbar.ActivityDeleted) {
            viewModel.undoLastDeletedActivity()
        }
        viewModel.dismissSnackbar()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = { showClearAllDialog = true },
                        modifier = Modifier.testTag("clear_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = stringResource(R.string.clear_all_cd),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.dp
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    thickness = 1.dp
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    NavigationBarItem(
                        selected = currentTab == CampusTab.TODAY,
                        onClick = { currentTab = CampusTab.TODAY },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == CampusTab.TODAY) {
                                    Icons.Filled.Today
                                } else {
                                    Icons.Outlined.Today
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_today)) },
                        colors = itemColors,
                        modifier = Modifier.testTag("tab_today")
                    )

                    NavigationBarItem(
                        selected = currentTab == CampusTab.WEEK,
                        onClick = { currentTab = CampusTab.WEEK },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == CampusTab.WEEK) {
                                    Icons.Filled.BarChart
                                } else {
                                    Icons.Outlined.BarChart
                                },
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(R.string.nav_week)) },
                        colors = itemColors,
                        modifier = Modifier.testTag("tab_week")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                CampusTab.TODAY -> TodayScreen(
                    state = state,
                    onOpenLogActivity = { showLogSheet = true },
                    onOpenEditGoal = { showEditGoalDialog = true },
                    onAddWater = viewModel::addWater250Ml,
                    onUndoWater = viewModel::undoLastWaterToday,
                    onDeleteActivity = viewModel::deleteActivity
                )

                CampusTab.WEEK -> WeekScreen(
                    state = state,
                    onSelectDay = viewModel::selectWeekDay,
                    onDeleteActivity = viewModel::deleteActivity
                )
            }
        }
    }

    if (showLogSheet) {
        LogActivitySheet(
            onDismiss = { showLogSheet = false },
            onSaveActivity = { type, rawMinutes ->
                viewModel.addActivity(type, rawMinutes)
            }
        )
    }

    if (showEditGoalDialog) {
        EditGoalDialog(
            currentGoalMinutes = state.dailyGoalMinutes,
            onDismiss = { showEditGoalDialog = false },
            onSaveGoal = { rawMinutes ->
                viewModel.updateDailyGoal(rawMinutes)
            }
        )
    }

    if (showClearAllDialog) {
        ClearAllConfirmDialog(
            onDismiss = { showClearAllDialog = false },
            onConfirmClear = viewModel::clearAllData
        )
    }
}
