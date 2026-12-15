package com.malayalam.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.model.CreatorInfo
import com.malayalam.launcher.model.LauncherThemeOption
import com.malayalam.launcher.model.ShortcutSlot
import com.malayalam.launcher.model.WeatherState
import com.malayalam.launcher.model.WorldClockCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.TimeZone

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("malayalam_launcher_prefs", Context.MODE_PRIVATE)

    val allAvailableCities: List<WorldClockCity> = listOf(
        WorldClockCity("jubail", "Al Jubail", "Asia/Riyadh"),
        WorldClockCity("kerala", "Kerala", "Asia/Kolkata"),
        WorldClockCity("riyadh", "Riyadh", "Asia/Riyadh"),
        WorldClockCity("dubai", "Dubai", "Asia/Dubai"),
        WorldClockCity("doha", "Doha", "Asia/Qatar"),
        WorldClockCity("london", "London", "Europe/London"),
        WorldClockCity("houston", "Houston", "America/Chicago"),
        WorldClockCity("newyork", "New York", "America/New_York"),
        WorldClockCity("milan", "Milan", "Europe/Rome"),
        WorldClockCity("qidong", "Qidong", "Asia/Shanghai"),
        WorldClockCity("maputo", "Maputo", "Africa/Maputo"),
        WorldClockCity("singapore", "Singapore", "Asia/Singapore"),
        WorldClockCity("tokyo", "Tokyo", "Asia/Tokyo"),
        WorldClockCity("sydney", "Sydney", "Australia/Sydney"),
        WorldClockCity("toronto", "Toronto", "America/Toronto"),
        WorldClockCity("muscat", "Muscat", "Asia/Muscat"),
        WorldClockCity("kuwait", "Kuwait City", "Asia/Kuwait"),
        WorldClockCity("bahrain", "Manama", "Asia/Bahrain"),
        WorldClockCity("berlin", "Berlin", "Europe/Berlin"),
        WorldClockCity("paris", "Paris", "Europe/Paris")
    )

    private val cityCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "al jubail" to (27.0046 to 49.6583),
        "kerala" to (10.1632 to 76.6413),
        "kochi" to (9.9312 to 76.2673),
        "riyadh" to (24.7136 to 46.6753),
        "dubai" to (25.2048 to 55.2708),
        "doha" to (25.2854 to 51.5310),
        "london" to (51.5072 to -0.1276),
        "houston" to (29.7604 to -95.3698),
        "new york" to (40.7128 to -74.0060),
        "milan" to (45.4642 to 9.1900),
        "qidong" to (31.8082 to 121.6574),
        "maputo" to (-25.9692 to 32.5732)
    )

    private val knownMalayalamAppNames: Map<String, String> = mapOf(
        "whatsapp" to "വാട്ട്സാപ്പ്",
        "phone" to "ഫോൺ",
        "contacts" to "കോൺടാക്റ്റുകൾ",
        "messages" to "മെസേജ്",
        "gmail" to "ജീ മെയിൽ",
        "chrome" to "ക്രോം",
        "youtube" to "യൂട്യൂബ്",
        "camera" to "ക്യാമറ",
        "gallery" to "ഗാലറി",
        "photos" to "ഫോട്ടോസ്",
        "maps" to "മാപ്സ്",
        "settings" to "സെറ്റിംഗ്സ്",
        "calculator" to "കാൽക്കുലേറ്റർ",
        "calendar" to "കലണ്ടർ",
        "clock" to "ക്ലോക്ക്",
        "files" to "ഫയലുകൾ",
        "play store" to "പ്ലേ സ്റ്റോർ",
        "google" to "ഗൂഗിൾ",
        "instagram" to "ഇൻസ്റ്റാഗ്രാം",
        "facebook" to "ഫേസ്ബുക്ക്",
        "telegram" to "ടെലിഗ്രാം",
        "spotify" to "സ്പോട്ടിഫൈ",
        "weather" to "കാലാവസ്ഥ",
        "drive" to "ഡ്രൈവ്",
        "meet" to "മീറ്റ്",
        "radio" to "റേഡിയോ",
        "music" to "മ്യൂസിക്"
    )

    @SuppressLint("MissingPermission")
    fun getCurrentCity(): String {
        val manualCity = prefs.getString("current_city_manual", null)
        if (!manualCity.isNullOrBlank()) return manualCity

        try {
            val hasLoc = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) {
                val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                if (loc != null && Geocoder.isPresent()) {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(context, Locale.ENGLISH).getFromLocation(loc.latitude, loc.longitude, 1)
                    val city = list?.firstOrNull()?.locality ?: list?.firstOrNull()?.subAdminArea
                    if (!city.isNullOrBlank()) {
                        prefs.edit().putString("detected_city_cache", city).apply()
                        return city
                    }
                }
            }
        } catch (_: Exception) {
        }

        val cached = prefs.getString("detected_city_cache", null)
        if (!cached.isNullOrBlank()) return cached

        val tz = TimeZone.getDefault().id
        return when {
            tz.contains("Riyadh", ignoreCase = true) -> "Al Jubail"
            tz.contains("Kolkata", ignoreCase = true) -> "Kerala"
            tz.contains("Dubai", ignoreCase = true) -> "Dubai"
            tz.contains("Qatar", ignoreCase = true) -> "Doha"
            tz.contains("London", ignoreCase = true) -> "London"
            tz.contains("Chicago", ignoreCase = true) -> "Houston"
            tz.contains("Rome", ignoreCase = true) -> "Milan"
            tz.contains("Shanghai", ignoreCase = true) -> "Qidong"
            tz.contains("Maputo", ignoreCase = true) -> "Maputo"
            else -> tz.substringAfterLast('/').replace('_', ' ').ifBlank { "Al Jubail" }
        }
    }

    fun setCurrentCity(cityName: String) {
        prefs.edit().putString("current_city_manual", cityName.trim()).apply()
    }

    suspend fun fetchLiveWeather(cityName: String): WeatherState = withContext(Dispatchers.IO) {
        try {
            val coords = cityCoordinates[cityName.lowercase(Locale.ROOT)] ?: (27.0046 to 49.6583)
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=${coords.first}&longitude=${coords.second}&current_weather=true"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val cw = json.getJSONObject("current_weather")
            val temp = cw.getDouble("temperature").toInt()
            val code = cw.getInt("weathercode")
            val cond = when (code) {
                0 -> "Clear"
                1, 2 -> "Partly Cloudy"
                3 -> "Cloudy"
                45, 48 -> "Foggy"
                51, 53, 55, 61, 63, 65 -> "Rain"
                71, 73, 75 -> "Snow"
                else -> "Clear"
            }
            WeatherState(tempC = "${temp}°", condition = cond, cityName = cityName)
        } catch (_: Exception) {
            WeatherState(tempC = "24°", condition = "Clear", cityName = cityName)
        }
    }

    fun getWorldClockCities(): List<WorldClockCity> {
        val raw = prefs.getString("world_clock_cities_json", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                WorldClockCity("kerala", "Kerala", "Asia/Kolkata"),
                WorldClockCity("london", "London", "Europe/London"),
                WorldClockCity("houston", "Houston", "America/Chicago"),
                WorldClockCity("milan", "Milan", "Europe/Rome")
            )
        }
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<WorldClockCity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                out.add(
                    WorldClockCity(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        zoneId = obj.getString("zoneId")
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveWorldClockCities(cities: List<WorldClockCity>) {
        val arr = JSONArray()
        cities.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("zoneId", it.zoneId)
            })
        }
        prefs.edit().putString("world_clock_cities_json", arr.toString()).apply()
    }

    fun getShortcutSlots(): List<ShortcutSlot> {
        return listOf(
            ShortcutSlot(
                id = "phone",
                defaultTitle = "ഫോൺ\nവിളിക്കാം",
                iconKey = "phone",
                assignedPackage = prefs.getString("shortcut_phone", null),
                fallbackPackages = listOf("com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer")
            ),
            ShortcutSlot(
                id = "whatsapp",
                defaultTitle = "വാട്ട്സാപ്പ്",
                iconKey = "whatsapp",
                assignedPackage = prefs.getString("shortcut_whatsapp", null),
                fallbackPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            ),
            ShortcutSlot(
                id = "gmail",
                defaultTitle = "ജീ മെയിൽ",
                iconKey = "gmail",
                assignedPackage = prefs.getString("shortcut_gmail", null),
                fallbackPackages = listOf("com.google.android.gm")
            ),
            ShortcutSlot(
                id = "messages",
                defaultTitle = "മെസേജ്\nനോക്കൂ",
                iconKey = "messages",
                assignedPackage = prefs.getString("shortcut_messages", null),
                fallbackPackages = listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms")
            ),
            ShortcutSlot(
                id = "chrome",
                defaultTitle = "ക്രോം\nബ്രൗസർ",
                iconKey = "chrome",
                assignedPackage = prefs.getString("shortcut_chrome", null),
                fallbackPackages = listOf("com.android.chrome")
            ),
            ShortcutSlot(
                id = "radio",
                defaultTitle = "റേഡിയോ\nവെൽവെറ്റ്",
                iconKey = "radio",
                assignedPackage = prefs.getString("shortcut_radio", null),
                fallbackPackages = listOf("com.google.android.apps.youtube.music", "com.spotify.music")
            )
        )
    }

    fun saveShortcutPackage(slotId: String, packageName: String) {
        prefs.edit().putString("shortcut_$slotId", packageName).apply()
    }

    fun resolvePackageForShortcut(slot: ShortcutSlot): String? {
        val pm = context.packageManager
        if (!slot.assignedPackage.isNullOrBlank()) {
            if (pm.getLaunchIntentForPackage(slot.assignedPackage) != null) {
                return slot.assignedPackage
            }
        }
        for (pkg in slot.fallbackPackages) {
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                return pkg
            }
        }
        return null
    }

    fun getSelectedTheme(): LauncherThemeOption {
        val id = prefs.getString("selected_theme_id", LauncherThemeOption.WARM_CREAM.id)
        return LauncherThemeOption.entries.firstOrNull { it.id == id } ?: LauncherThemeOption.WARM_CREAM
    }

    fun saveSelectedTheme(theme: LauncherThemeOption) {
        prefs.edit().putString("selected_theme_id", theme.id).apply()
    }

    fun isDrawerMalayalam(): Boolean {
        return prefs.getBoolean("drawer_language_malayalam", true)
    }

    fun setDrawerMalayalam(isMalayalam: Boolean) {
        prefs.edit().putBoolean("drawer_language_malayalam", isMalayalam).apply()
    }

    fun getCreatorInfo(): CreatorInfo {
        return CreatorInfo(
            name = prefs.getString("creator_name", "Dony Joseph") ?: "Dony Joseph",
            role = prefs.getString("creator_role", "Creator & Designer · Malayalam Material You Launcher")
                ?: "Creator & Designer · Malayalam Material You Launcher",
            bio = prefs.getString(
                "creator_bio",
                "മലയാളികൾക്കായി ലളിതവും മനോഹരവുമായ Material You ഹോം സ്ക്രീൻ അനുഭവം."
            ) ?: "",
            contact = prefs.getString("creator_contact", "github.com/donyjoseph1990")
                ?: "github.com/donyjoseph1990"
        )
    }

    fun saveCreatorInfo(info: CreatorInfo) {
        prefs.edit()
            .putString("creator_name", info.name.trim())
            .putString("creator_role", info.role.trim())
            .putString("creator_bio", info.bio.trim())
            .putString("creator_contact", info.contact.trim())
            .apply()
    }

    fun isDefaultHomeLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return res?.activityInfo?.packageName == context.packageName
    }

    fun buildDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val seen = HashSet<String>()
        val list = mutableListOf<AppInfo>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
            val icon = try {
                ri.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            val mlLabel = toMalayalamLabel(label)
            val firstEn = label.firstOrNull()?.uppercaseChar()?.let {
                if (it in 'A'..'Z') it.toString() else "#"
            } ?: "#"
            val firstMl = mlLabel.firstOrNull()?.let { ch ->
                if (ch.code in 0x0D00..0x0D7F) ch.toString() else firstEn
            } ?: firstEn

            list.add(
                AppInfo(
                    label = label,
                    malayalamLabel = mlLabel,
                    packageName = pkg,
                    icon = icon,
                    englishGroup = firstEn,
                    malayalamGroup = firstMl
                )
            )
        }
        list.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    private fun toMalayalamLabel(english: String): String {
        val lower = english.lowercase(Locale.ROOT)
        for ((k, v) in knownMalayalamAppNames) {
            if (lower == k || lower.startsWith("$k ") || lower.endsWith(" $k")) {
                return v
            }
        }
        val sb = StringBuilder()
        var i = 0
        val s = english.trim()
        while (i < s.length) {
            val c = s[i].lowercaseChar()
            val next = if (i + 1 < s.length) s[i + 1].lowercaseChar() else ' '
            val atWordStart = (i == 0 || !s[i - 1].isLetter())

            if (!c.isLetter()) {
                sb.append(s[i])
                i++
                continue
            }

            if (atWordStart && c in listOf('a', 'e', 'i', 'o', 'u')) {
                when {
                    c == 'a' && next == 'a' -> { sb.append('ആ'); i += 2 }
                    c == 'a' -> { sb.append('അ'); i++ }
                    c == 'e' && next == 'e' -> { sb.append('ഈ'); i += 2 }
                    c == 'e' -> { sb.append('എ'); i++ }
                    c == 'i' -> { sb.append('ഇ'); i++ }
                    c == 'o' -> { sb.append('ഒ'); i++ }
                    c == 'u' -> { sb.append('ഉ'); i++ }
                }
                continue
            }

            val two = "$c$next"
            val cons: String? = when (two) {
                "sh" -> { i += 2; "ഷ" }
                "ch" -> { i += 2; "ച" }
                "th" -> { i += 2; "ത" }
                "ph" -> { i += 2; "ഫ" }
                "bh" -> { i += 2; "ഭ" }
                "kh" -> { i += 2; "ഖ" }
                "gh" -> { i += 2; "ഘ" }
                else -> null
            }
            val baseCons = cons ?: run {
                i++
                when (c) {
                    'b' -> "ബ"
                    'c' -> if (next in listOf('e', 'i', 'y')) "സ" else "ക"
                    'd' -> "ഡ"
                    'f' -> "ഫ"
                    'g' -> "ഗ"
                    'h' -> "ഹ"
                    'j' -> "ജ"
                    'k' -> "ക"
                    'l' -> "ല"
                    'm' -> "മ"
                    'n' -> "ന"
                    'p' -> "പ"
                    'q' -> "ക്വ"
                    'r' -> "ര"
                    's' -> "സ"
                    't' -> "ട"
                    'v', 'w' -> "വ"
                    'x' -> "ക്സ"
                    'y' -> "യ"
                    'z' -> "സ"
                    else -> ""
                }
            }

            if (baseCons.isEmpty()) continue
            sb.append(baseCons)

            if (i < s.length && s[i].lowercaseChar() in listOf('a', 'e', 'i', 'o', 'u')) {
                val v = s[i].lowercaseChar()
                val v2 = if (i + 1 < s.length) s[i + 1].lowercaseChar() else ' '
                when {
                    v == 'a' && v2 == 'a' -> { sb.append('ാ'); i += 2 }
                    v == 'a' -> { i++ }
                    v == 'e' && v2 == 'e' -> { sb.append('ീ'); i += 2 }
                    v == 'e' -> { sb.append('െ'); i++ }
                    v == 'i' -> { sb.append('ി'); i++ }
                    v == 'o' && v2 == 'o' -> { sb.append('ൂ'); i += 2 }
                    v == 'o' -> { sb.append('ൊ'); i++ }
                    v == 'u' -> { sb.append('ു'); i++ }
                }
            } else if (i >= s.length || !s[i].isLetter()) {
                when (baseCons) {
                    "ന" -> { sb.deleteCharAt(sb.length - 1); sb.append('ൻ') }
                    "ര" -> { sb.deleteCharAt(sb.length - 1); sb.append('ർ') }
                    "ല" -> { sb.deleteCharAt(sb.length - 1); sb.append('ൽ') }
                    else -> sb.append('്')
                }
            }
        }
        return sb.toString().ifBlank { english }
    }
}
