package com.example.coursework.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Структура навігації мобільного додатка (5 основних вкладок).
 */
sealed class Screen(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    data object Dashboard : Screen("dashboard", "Головна", Icons.Default.Dashboard)
    data object Appliances : Screen("appliances", "Прилади", Icons.Default.ElectricalServices)
    data object Analytics : Screen("analytics", "Аналітика", Icons.Default.Analytics)
    data object Tools : Screen("tools", "Інструменти", Icons.Default.Build)
    data object Settings : Screen("settings", "Налаштування", Icons.Default.Settings)

    companion object {
        val bottomNavItems = listOf(Dashboard, Appliances, Analytics, Tools, Settings)
    }
}
