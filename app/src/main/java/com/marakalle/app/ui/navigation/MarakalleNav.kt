package com.marakalle.app.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.marakalle.app.AppContainer
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.domain.TaskFilter
import com.marakalle.app.ui.home.HomeScreen
import com.marakalle.app.ui.home.HomeViewModel
import com.marakalle.app.ui.reminders.ReminderEditorScreen
import com.marakalle.app.ui.reminders.ReminderEditorViewModel
import com.marakalle.app.ui.reminders.RemindersScreen
import com.marakalle.app.ui.reminders.RemindersViewModel
import com.marakalle.app.ui.settings.SettingsScreen
import com.marakalle.app.ui.settings.SettingsViewModel
import com.marakalle.app.ui.tasks.TasksScreen
import com.marakalle.app.ui.tasks.TasksViewModel

private sealed class TabRoute(
    val route: String,
    val label: String,
    @param:DrawableRes val icon: Int,
) {
    data object Home : TabRoute("home", "Home", MarakalleIcons.Home)
    data object Reminders : TabRoute("reminders", "Reminders", MarakalleIcons.Bell)
    data object Tasks : TabRoute("tasks", "Tasks", MarakalleIcons.Tasks)
    data object Settings : TabRoute("settings", "Settings", MarakalleIcons.Settings)
}

private const val EDITOR_ROUTE = "reminder_editor/{reminderId}"
private fun editorRoute(reminderId: Long) = "reminder_editor/$reminderId"

@Composable
fun MarakalleAppRoot(container: AppContainer) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = MarakalleTheme.colors
    val context = LocalContext.current

    val tabs = remember {
        listOf(TabRoute.Home, TabRoute.Reminders, TabRoute.Tasks, TabRoute.Settings)
    }
    val showBottomBar = currentRoute in tabs.map { it.route }

    val homeVm: HomeViewModel = viewModel(
        factory = simpleFactory { HomeViewModel(container.repository, container.settingsRepository) },
    )
    val remindersVm: RemindersViewModel = viewModel(
        factory = simpleFactory { RemindersViewModel(container.repository, container.settingsRepository) },
    )
    val tasksVm: TasksViewModel = viewModel(
        factory = simpleFactory { TasksViewModel(container.repository, container.settingsRepository) },
    )
    val settingsVm: SettingsViewModel = viewModel(
        factory = simpleFactory {
            SettingsViewModel(context.applicationContext, container.settingsRepository, container.repository)
        },
    )

    var openTaskSheetSignal by remember { mutableIntStateOf(0) }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        NavHost(
            navController = navController,
            startDestination = TabRoute.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .then(if (showBottomBar) Modifier.statusBarsPadding() else Modifier),
        ) {
            composable(TabRoute.Home.route) {
                HomeScreen(
                    viewModel = homeVm,
                    onCreateReminder = { navController.navigate(editorRoute(0L)) },
                    onEditReminder = { id -> navController.navigate(editorRoute(id)) },
                    onOpenReminders = { navigateToTab(TabRoute.Reminders.route) },
                    onOpenTasks = { filter ->
                        tasksVm.setFilter(filter)
                        navigateToTab(TabRoute.Tasks.route)
                    },
                    onQuickAddTask = {
                        tasksVm.setFilter(TaskFilter.TODAY)
                        openTaskSheetSignal++
                        navigateToTab(TabRoute.Tasks.route)
                    },
                    onOpenSettings = { navigateToTab(TabRoute.Settings.route) },
                )
            }

            composable(TabRoute.Reminders.route) {
                RemindersScreen(
                    viewModel = remindersVm,
                    snackbarHostState = snackbarHostState,
                    onCreateReminder = { navController.navigate(editorRoute(0L)) },
                    onEditReminder = { id -> navController.navigate(editorRoute(id)) },
                )
            }

            composable(TabRoute.Tasks.route) {
                TasksScreen(
                    viewModel = tasksVm,
                    snackbarHostState = snackbarHostState,
                    openCreateSheetSignal = openTaskSheetSignal,
                    onConsumedCreateSignal = { openTaskSheetSignal = 0 },
                )
            }

            composable(TabRoute.Settings.route) {
                SettingsScreen(
                    viewModel = settingsVm,
                    snackbarHostState = snackbarHostState,
                )
            }

            composable(
                route = EDITOR_ROUTE,
                arguments = listOf(navArgument("reminderId") { type = NavType.LongType }),
            ) { entry ->
                val reminderId = entry.arguments?.getLong("reminderId") ?: 0L
                val editorVm: ReminderEditorViewModel = viewModel(
                    key = "editor_$reminderId",
                    factory = simpleFactory {
                        ReminderEditorViewModel(reminderId, container.repository, container.settingsRepository)
                    },
                )
                ReminderEditorScreen(
                    viewModel = editorVm,
                    onNavigateBack = { navController.popBackStack() },
                )
            }
        }

        // Snackbar positioned neatly above the bottom nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = if (showBottomBar) 90.dp else 18.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = colors.ctaDark,
                contentColor = colors.onCtaDark,
                actionColor = colors.marigold,
                shape = RoundedCornerShape(14.dp),
            )
        }

        // Floating Neo-Brutalist Bottom Navigation Bar
        if (showBottomBar) {
            MarakalleBottomBar(
                tabs = tabs,
                currentRoute = currentRoute,
                onSelect = { navigateToTab(it.route) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun MarakalleBottomBar(
    tabs: List<TabRoute>,
    currentRoute: String?,
    onSelect: (TabRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MarakalleTheme.colors
    val shadowPx = 3.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = shadowPx, bottom = shadowPx)
            .drawBehind {
                val px = shadowPx.toPx()
                val cr = 24.dp.toPx()
                drawRoundRect(
                    color = colors.shadow,
                    topLeft = Offset(px, px),
                    size = size,
                    cornerRadius = CornerRadius(cr, cr),
                )
            },
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.8.dp, colors.borderStrong),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val pillColor = if (selected) colors.marigold else Color.Transparent
                    val itemInk = if (selected) Color(0xFF18171B) else colors.inkMuted

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable(role = Role.Tab) { onSelect(tab) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = tab.label,
                                tint = itemInk,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.1.sp),
                                color = itemInk,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private inline fun <reified VM : ViewModel> simpleFactory(
    crossinline creator: () -> VM,
): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}
