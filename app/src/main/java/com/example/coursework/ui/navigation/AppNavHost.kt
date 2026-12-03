package com.example.coursework.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.coursework.ui.screens.AnalyticsScreen
import com.example.coursework.ui.screens.AppliancesScreen
import com.example.coursework.ui.screens.DashboardScreen
import com.example.coursework.ui.screens.SettingsScreen
import com.example.coursework.ui.screens.ToolsScreen
import com.example.coursework.ui.viewmodel.EnergyViewModel

@Composable
fun AppNavHost(viewModel: EnergyViewModel) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                Screen.bottomNavItems.forEach { screen ->
                    NavigationBarItem(
                        selected = currentRoute == screen.route,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                        label = {
                            Text(
                                text = screen.title,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    state = state,
                    onToggleTimer = viewModel::toggleTimer,
                    onAddManualLog = viewModel::addManualLog,
                    onRefreshWeather = viewModel::refreshWeather
                )
            }
            composable(Screen.Appliances.route) {
                AppliancesScreen(
                    state = state,
                    onAddOrUpdate = viewModel::addOrUpdateAppliance,
                    onDelete = viewModel::deleteAppliance,
                    onToggleTimer = viewModel::toggleTimer
                )
            }
            composable(Screen.Analytics.route) {
                AnalyticsScreen(
                    state = state,
                    onPeriodSelected = viewModel::setAnalyticsPeriod
                )
            }
            composable(Screen.Tools.route) {
                ToolsScreen(
                    state = state,
                    onAddMeterReading = viewModel::addMeterReading
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    state = state,
                    onSaveSettings = viewModel::updateTariff,
                    onSyncToServer = viewModel::syncToServer,
                    onRestoreFromServer = viewModel::restoreFromServer,
                    onBuildCsv = viewModel::buildCsvExport
                )
            }
        }
    }
}
