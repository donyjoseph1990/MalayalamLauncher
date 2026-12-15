package com.malayalam.launcher.model

import androidx.compose.ui.graphics.vector.ImageVector

data class InstalledApp(
    val packageName: String,
    val englishName: String,
    val displayName: String,
    val groupLetter: String
)

data class AppGroup(
    val letter: String,
    val apps: List<InstalledApp>
)

data class HomeShortcut(
    val id: String,
    val defaultMalayalamLabel: String,
    val preferredPackages: List<String>,
    val fallbackAction: String,
    val icon: ImageVector,
    val isLeftColumn: Boolean
)

data class WorldCityClock(
    val cityName: String,
    val zoneId: String
)

data class HolidayItem(
    val title: String,
    val month: Int,
    val dayOfMonth: Int,
    val flags: String
)
