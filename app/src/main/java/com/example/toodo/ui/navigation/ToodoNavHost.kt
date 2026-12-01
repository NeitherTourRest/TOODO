package com.example.toodo.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.toodo.ui.background.AppBackground
import com.example.toodo.ui.background.BackgroundMode
import com.example.toodo.ui.background.BackgroundViewModel
import com.example.toodo.ui.screen.addtask.AddTaskScreen
import com.example.toodo.ui.screen.managelists.ManageListsScreen
import com.example.toodo.ui.screen.plan.PlanScreen
import com.example.toodo.ui.screen.settings.BackgroundSettingsScreen
import com.example.toodo.ui.screen.settings.SettingsScreen
import com.example.toodo.ui.screen.stats.StatsScreen
import com.example.toodo.ui.screen.taskdetail.TaskDetailScreen
import com.example.toodo.ui.screen.tasklist.TaskListScreen
import com.example.toodo.ui.screen.today.TodayScreen

data class BottomNavItem(
    val route: Any,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(TodayRoute, "今日", Icons.Default.CalendarToday),
    BottomNavItem(PlanRoute, "计划", Icons.Default.ViewAgenda),
    BottomNavItem(StatsRoute, "统计", Icons.Default.BarChart),
    BottomNavItem(SettingsRoute, "设置", Icons.Default.Settings)
)

@Composable
fun ToodoNavHost(backgroundViewModel: BackgroundViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val backgroundState by backgroundViewModel.uiState.collectAsState()

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.route == item.route::class.qualifiedName } == true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackground(state = backgroundState)

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 0.dp
                    ) {
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route == item.route::class.qualifiedName
                            } == true
                            NavigationBarItem(
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                selected = selected,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TodayRoute,
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }
                },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = {
                    fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 14 }
                },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                composable<TodayRoute> {
                    TodayScreen(
                        onAddTask = { navController.navigate(AddTaskRoute()) },
                        onTaskClick = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
                        onEditTask = { taskId -> navController.navigate(AddTaskRoute(taskId)) },
                        onSettingsClick = { navController.navigate(SettingsRoute) }
                    )
                }
                composable<PlanRoute> {
                    PlanScreen(
                        onTaskClick = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
                        onAddTask = { navController.navigate(AddTaskRoute()) }
                    )
                }
                composable<StatsRoute> { StatsScreen() }
                composable<SettingsRoute> {
                    SettingsScreen(
                        onManageLists = { navController.navigate(ManageListsRoute) },
                        onBackground = { navController.navigate(BackgroundRoute) },
                        backgroundLabel = when {
                            backgroundState.mode == BackgroundMode.CUSTOM && backgroundState.hasCustomImage -> "自定义图片"
                            backgroundState.mode == BackgroundMode.PLAIN -> "纯色"
                            else -> "默认水彩"
                        }
                    )
                }
                composable<AddTaskRoute> {
                    AddTaskScreen(onNavigateBack = { navController.popBackStack() })
                }
                composable<TaskDetailRoute> {
                    TaskDetailScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onEditTask = { taskId -> navController.navigate(AddTaskRoute(taskId)) }
                    )
                }
                composable<ManageListsRoute> {
                    ManageListsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onListClick = { listId -> navController.navigate(TaskListRoute(listId)) }
                    )
                }
                composable<TaskListRoute> {
                    TaskListScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onTaskClick = { taskId -> navController.navigate(TaskDetailRoute(taskId)) }
                    )
                }
                composable<BackgroundRoute> {
                    BackgroundSettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        viewModel = backgroundViewModel
                    )
                }
            }
        }
    }
}
