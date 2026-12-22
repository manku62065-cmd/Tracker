package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.data.Calendar2027
import com.example.data.UiState
import com.example.ui.HabitViewModel
import com.example.ui.TrackerDialogState
import com.example.ui.components.AccountDialog
import com.example.ui.components.ClearTrackerDialog
import com.example.ui.components.GoalEditorDialog
import com.example.ui.components.HabitEditorDialog
import com.example.ui.theme.LocalTrackerColors
import com.google.firebase.auth.FirebaseUser

@Composable
fun TrackerAppShell(
    viewModel: HabitViewModel,
    user: FirebaseUser,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.trackerState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val dialogState by viewModel.dialogState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back button from a month sheet returns cleanly to Overview
    BackHandler(enabled = activeTab != "Overview") {
        viewModel.selectTab("Overview")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            TrackerTopBar(
                isBusy = isBusy,
                onDemoClick = { viewModel.loadDemoData() },
                onClearClick = { viewModel.openDialog(TrackerDialogState.ClearOptions) },
                onAccountClick = { viewModel.openDialog(TrackerDialogState.AccountInfo) },
            )
        },
        bottomBar = {
            SheetBottomTabBar(
                activeTab = activeTab,
                onSelectTab = { viewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
            ) {
                when (val state = uiState) {
                    is UiState.Loading -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Loading your 2027 tracker…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalTrackerColors.current.mutedText
                            )
                        }
                    }

                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Could not load your habits",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = LocalTrackerColors.current.mutedText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = { viewModel.retrySeed() }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }

                    is UiState.Success -> {
                        val snapshot = state.data
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                            label = "sheet_transition"
                        ) { tab ->
                            if (tab == "Overview") {
                                AnnualOverviewScreen(
                                    habitsByMonth = snapshot.habitsByMonth,
                                    goalsByMonth = snapshot.goalsByMonth,
                                    onSelectMonth = { viewModel.selectTab(it) },
                                    onOpenAwards = { viewModel.selectTab("Awards") }
                                )
                            } else if (tab == "Awards") {
                                AchievementsScreen(
                                    habitsByMonth = snapshot.habitsByMonth,
                                    goalsByMonth = snapshot.goalsByMonth
                                )
                            } else {
                                val month = Calendar2027.monthByKey(tab)
                                MonthlySheetScreen(
                                    month = month,
                                    habits = snapshot.habitsByMonth[month.key].orEmpty(),
                                    goals = snapshot.goalsByMonth[month.key].orEmpty(),
                                    onToggleHabitDay = { habit, day -> viewModel.toggleHabitDay(habit, day) },
                                    onAddHabit = { viewModel.openDialog(TrackerDialogState.AddHabit(month.key)) },
                                    onEditHabit = { habit -> viewModel.openDialog(TrackerDialogState.EditHabit(habit)) },
                                    onToggleGoalDone = { goal -> viewModel.toggleGoalDone(goal) },
                                    onAddGoal = { viewModel.openDialog(TrackerDialogState.AddGoal(month.key)) },
                                    onEditGoal = { goal -> viewModel.openDialog(TrackerDialogState.EditGoal(goal)) },
                                    onDeleteGoal = { goal -> viewModel.deleteGoal(goal, deleteFromAllMonths = false) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Active Modal Dialogs
    when (val dlg = dialogState) {
        TrackerDialogState.None -> Unit
        is TrackerDialogState.AddHabit -> {
            HabitEditorDialog(
                monthKey = dlg.monthKey,
                existingHabit = null,
                isBusy = isBusy,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { name, target, allMonths ->
                    viewModel.addHabit(dlg.monthKey, name, target, allMonths)
                }
            )
        }
        is TrackerDialogState.EditHabit -> {
            HabitEditorDialog(
                monthKey = dlg.habit.monthKey,
                existingHabit = dlg.habit,
                isBusy = isBusy,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { name, target, allMonths ->
                    viewModel.updateHabit(dlg.habit, name, target, allMonths)
                },
                onDelete = { deleteAll ->
                    viewModel.deleteHabit(dlg.habit, deleteAll)
                }
            )
        }
        is TrackerDialogState.AddGoal -> {
            GoalEditorDialog(
                monthKey = dlg.monthKey,
                existingGoal = null,
                isBusy = isBusy,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { text, _, allMonths ->
                    viewModel.addGoal(dlg.monthKey, text, allMonths)
                }
            )
        }
        is TrackerDialogState.EditGoal -> {
            GoalEditorDialog(
                monthKey = dlg.goal.monthKey,
                existingGoal = dlg.goal,
                isBusy = isBusy,
                onDismiss = { viewModel.dismissDialog() },
                onSave = { text, done, allMonths ->
                    viewModel.updateGoal(dlg.goal, text, done, allMonths)
                },
                onDelete = { deleteAll ->
                    viewModel.deleteGoal(dlg.goal, deleteAll)
                }
            )
        }
        TrackerDialogState.ClearOptions -> {
            ClearTrackerDialog(
                isBusy = isBusy,
                onDismiss = { viewModel.dismissDialog() },
                onClearChecks = { viewModel.clearAllChecks() },
                onResetDefaults = { viewModel.resetToDefaults() }
            )
        }
        TrackerDialogState.AccountInfo -> {
            AccountDialog(
                displayName = user.displayName,
                email = user.email,
                onDismiss = { viewModel.dismissDialog() },
                onSignOut = {
                    viewModel.dismissDialog()
                    signOut(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun TrackerTopBar(
    isBusy: Boolean,
    onDemoClick: () -> Unit,
    onClearClick: () -> Unit,
    onAccountClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarViewMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "2027 Habit Tracker",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onDemoClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("load_demo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoGraph,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Demo", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(
                        onClick = onClearClick,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("clear_tracker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear or reset tracker",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onAccountClick,
                        modifier = Modifier.testTag("account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountCircle,
                            contentDescription = "Account and sign out",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun SheetBottomTabBar(
    activeTab: String,
    onSelectTab: (String) -> Unit,
) {
    val ext = LocalTrackerColors.current
    val scrollState = rememberScrollState()

    Surface(
        color = ext.tabStripBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SheetTabItem(
                    label = "Overview",
                    isActive = activeTab == "Overview",
                    icon = Icons.Outlined.GridView,
                    onClick = { onSelectTab("Overview") },
                    modifier = Modifier.testTag("tab_overview")
                )
                SheetTabItem(
                    label = "Awards",
                    isActive = activeTab == "Awards",
                    icon = Icons.Outlined.EmojiEvents,
                    onClick = { onSelectTab("Awards") },
                    modifier = Modifier.testTag("tab_awards")
                )
                Calendar2027.MONTHS.forEach { month ->
                    SheetTabItem(
                        label = month.key,
                        isActive = activeTab == month.key,
                        icon = null,
                        onClick = { onSelectTab(month.key) },
                        modifier = Modifier.testTag("tab_${month.key.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetTabItem(
    label: String,
    isActive: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (isActive) MaterialTheme.colorScheme.surface else Color.Transparent
    val textColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (isActive) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null

    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = border,
        shadowElevation = if (isActive) 1.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = if (icon != null) 14.dp else 13.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(if (icon != null) 32.dp else 22.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent)
            )
        }
    }
}
