package com.malayalam.launcher.model

import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val malayalamLabel: String,
    val packageName: String,
    val icon: Drawable?,
    val englishGroup: String,
    val malayalamGroup: String
)

data class AppBadgeCount(
    val packageName: String,
    val count: Int
)

enum class ShortcutMode(
    val id: String,
    val label: String,
    val malayalamLabel: String
) {
    MINIMAL("minimal", "Minimal", "മിനിമൽ"),
    BUSINESS("business", "Business", "ബിസിനസ്"),
    SOCIAL("social", "Social", "സോഷ്യൽ")
}

data class ShortcutSlot(
    val id: String,
    val defaultTitle: String,
    val iconKey: String,
    val assignedPackage: String?,
    val fallbackPackages: List<String>
)

data class ResolvedShortcut(
    val slot: ShortcutSlot,
    val title: String,
    val iconKey: String,
    val packageName: String?,
    val isAddSlot: Boolean,
    val appIcon: Drawable? = null
)

data class WorldClockCity(
    val id: String,
    val name: String,
    val zoneId: String
)

data class WeatherState(
    val tempC: String = "--°",
    val condition: String = "Clear",
    val cityName: String = "Al Jubail"
)

data class HolidayCountry(
    val flag: String,
    val countryName: String,
    val cities: String
)

data class HolidayItem(
    val id: String,
    val title: String,
    val malayalamTitle: String,
    val month: Int,
    val day: Int,
    val flags: List<String>,
    val celebratingPlaces: List<HolidayCountry>,
    val description: String
)

data class UpcomingHoliday(
    val item: HolidayItem,
    val daysLeft: Long
)

data class CityCoord(
    val cityKey: String,
    val lat: Double,
    val lon: Double
)

data class KnownAppName(
    val en: String,
    val ml: String
)

data class CreatorInfo(
    val name: String,
    val role: String,
    val bio: String,
    val contact: String
)

enum class LauncherThemeOption(
    val id: String,
    val displayName: String,
    val malayalamName: String
) {
    WARM_CREAM("warm_cream", "Warm Cream", "വാം ക്രീം (Default)"),
    SAGE_MIST("sage_mist", "Sage Mist", "സേജ് ഗ്രീൻ"),
    OCEAN_BREEZE("ocean_breeze", "Ocean Breeze", "ഓഷ്യൻ ബ്ലൂ"),
    LAVENDER_DUSK("lavender_dusk", "Lavender Dusk", "ലാവെൻഡർ"),
    MIDNIGHT_DARK("midnight_dark", "Midnight Dark", "മിഡ്‌നൈറ്റ് ഡാർക്ക്")
}
