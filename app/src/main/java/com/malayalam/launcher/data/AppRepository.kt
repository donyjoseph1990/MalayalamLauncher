package com.malayalam.launcher.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.malayalam.launcher.model.AppGroup
import com.malayalam.launcher.model.InstalledApp
import com.malayalam.launcher.model.WorldCityClock
import java.time.ZoneId

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("malayalam_launcher_prefs", Context.MODE_PRIVATE)

    private val malayalamAppNames = mapOf(
        "alipay" to "അലി പേ",
        "antennapod" to "ആന്റിന പോഡ്",
        "amazon" to "ആമസോൺ",
        "amazon shopping" to "ആമസോൺ",
        "prime video" to "ആമസോൺ ഫയർ ടിവി",
        "fire tv" to "ആമസോൺ ഫയർ ടിവി",
        "aster" to "ആസ്റ്റർ മെയിൽ",
        "indic keyboard" to "ഇൻഡിക് കീബോർഡ്",
        "gboard" to "ഇൻഡിക് കീബോർഡ്",
        "uber" to "ഊബർ",
        "a maps" to "എ മാപ്പ്",
        "maps" to "എ മാപ്പ്",
        "google maps" to "എ മാപ്പ്",
        "hdfc bank" to "എച്ച്ഡിഎഫ്സി ബാങ്ക്",
        "ethiopian" to "എത്യോപ്യൻ എയർലൈൻസ്",
        "anytime fitness" to "എനിടൈം ഫിറ്റ്നസ്",
        "photos" to "എന്റെ ഫോട്ടോസ്",
        "google photos" to "എന്റെ ഫോട്ടോസ്",
        "gallery" to "എന്റെ ഫോട്ടോസ്",
        "f-droid" to "എഫ് ഡ്രോയ്ഡ്",
        "airtel" to "എയർടെൽ താങ്ക്സ്",
        "airtel thanks" to "എയർടെൽ താങ്ക്സ്",
        "whatsapp" to "വാട്ട്സാപ്പ്",
        "chrome" to "ക്രോം ബ്രൗസർ",
        "gmail" to "ജീ മെയിൽ",
        "phone" to "ഫോൺ വിളിക്കാം",
        "contacts" to "കോൺടാക്ട്സ്",
        "messages" to "മെസേജ് നോക്കൂ",
        "youtube" to "യൂട്യൂബ്",
        "camera" to "ക്യാമറ",
        "settings" to "സെറ്റിംഗ്സ്",
        "calculator" to "കാൽക്കുലേറ്റർ",
        "calendar" to "കലണ്ടർ",
        "clock" to "ക്ലോക്ക്",
        "play store" to "പ്ലേ സ്റ്റോർ",
        "google play store" to "പ്ലേ സ്റ്റോർ",
        "files" to "ഫയലുകൾ",
        "drive" to "ഗൂഗിൾ ഡ്രൈവ്",
        "spotify" to "സ്പോട്ടിഫൈ",
        "telegram" to "ടെലിഗ്രാം",
        "instagram" to "ഇൻസ്റ്റാഗ്രാം",
        "facebook" to "ഫേസ്ബുക്ക്",
        "buddha" to "Buddha"
    )

    val indexOrder = listOf(
        "A", "B", "C", "D", "E", "F", "G", "H", "I", "J", "K", "L", "M",
        "N", "O", "P", "Q", "R", "S", "T", "U", "V", "W", "X", "Y", "Z",
        "അ", "ആ", "ഇ", "ഈ", "ഉ", "ഊ", "എ", "ഏ", "ഐ", "ഒ", "ഓ",
        "ക", "ഖ", "ഗ", "ഘ", "ച", "ഛ", "ജ", "ഝ", "ട", "ഠ", "ഡ", "ഢ", "ണ",
        "ത", "ഥ", "ദ", "ധ", "ന", "പ", "ഫ", "ബ", "ഭ", "മ",
        "യ", "ര", "ല", "വ", "ശ", "ഷ", "സ", "ഹ", "ള", "ഴ", "റ", "#"
    )

    // Curated popular world cities + every Android IANA ZoneId so user can choose ANY city
    val popularWorldCities: List<WorldCityClock> by lazy {
        val curated = listOf(
            WorldCityClock("Kerala", "Asia/Kolkata"),
            WorldCityClock("Kochi", "Asia/Kolkata"),
            WorldCityClock("Thiruvananthapuram", "Asia/Kolkata"),
            WorldCityClock("Kozhikode", "Asia/Kolkata"),
            WorldCityClock("Bengaluru", "Asia/Kolkata"),
            WorldCityClock("Mumbai", "Asia/Kolkata"),
            WorldCityClock("New Delhi", "Asia/Kolkata"),
            WorldCityClock("Al Jubail", "Asia/Riyadh"),
            WorldCityClock("Riyadh", "Asia/Riyadh"),
            WorldCityClock("Jeddah", "Asia/Riyadh"),
            WorldCityClock("Dammam", "Asia/Riyadh"),
            WorldCityClock("Dubai", "Asia/Dubai"),
            WorldCityClock("Abu Dhabi", "Asia/Dubai"),
            WorldCityClock("Sharjah", "Asia/Dubai"),
            WorldCityClock("Doha", "Asia/Qatar"),
            WorldCityClock("Muscat", "Asia/Muscat"),
            WorldCityClock("Kuwait City", "Asia/Kuwait"),
            WorldCityClock("Manama", "Asia/Bahrain"),
            WorldCityClock("Houston", "America/Chicago"),
            WorldCityClock("New York", "America/New_York"),
            WorldCityClock("Los Angeles", "America/Los_Angeles"),
            WorldCityClock("Chicago", "America/Chicago"),
            WorldCityClock("Toronto", "America/Toronto"),
            WorldCityClock("Vancouver", "America/Vancouver"),
            WorldCityClock("London", "Europe/London"),
            WorldCityClock("Milan", "Europe/Rome"),
            WorldCityClock("Rome", "Europe/Rome"),
            WorldCityClock("Paris", "Europe/Paris"),
            WorldCityClock("Berlin", "Europe/Berlin"),
            WorldCityClock("Frankfurt", "Europe/Berlin"),
            WorldCityClock("Dublin", "Europe/Dublin"),
            WorldCityClock("Zurich", "Europe/Zurich"),
            WorldCityClock("Qidong", "Asia/Shanghai"),
            WorldCityClock("Shanghai", "Asia/Shanghai"),
            WorldCityClock("Beijing", "Asia/Shanghai"),
            WorldCityClock("Singapore", "Asia/Singapore"),
            WorldCityClock("Kuala Lumpur", "Asia/Kuala_Lumpur"),
            WorldCityClock("Hong Kong", "Asia/Hong_Kong"),
            WorldCityClock("Tokyo", "Asia/Tokyo"),
            WorldCityClock("Seoul", "Asia/Seoul"),
            WorldCityClock("Sydney", "Australia/Sydney"),
            WorldCityClock("Melbourne", "Australia/Melbourne"),
            WorldCityClock("Perth", "Australia/Perth"),
            WorldCityClock("Auckland", "Pacific/Auckland"),
            WorldCityClock("Maputo", "Africa/Maputo"),
            WorldCityClock("Johannesburg", "Africa/Johannesburg"),
            WorldCityClock("Nairobi", "Africa/Nairobi"),
            WorldCityClock("Cairo", "Africa/Cairo")
        )
        val curatedNames = curated.map { it.cityName.lowercase() }.toSet()
        val allZones = ZoneId.getAvailableZoneIds()
            .filter { it.contains("/") && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
            .sorted()
            .mapNotNull { zone ->
                val cityPart = zone.substringAfterLast("/").replace("_", " ")
                if (cityPart.lowercase() in curatedNames) null
                else WorldCityClock(cityPart, zone)
            }
        curated + allZones
    }

    fun getSavedWorldCities(): List<WorldCityClock> {
        val raw = prefs.getString("world_cities_v1", null)
        if (raw.isNullOrBlank()) {
            return listOf(
                WorldCityClock("Kerala", "Asia/Kolkata"),
                WorldCityClock("Houston", "America/Chicago"),
                WorldCityClock("Qidong", "Asia/Shanghai"),
                WorldCityClock("Milan", "Europe/Rome"),
                WorldCityClock("Maputo", "Africa/Maputo")
            )
        }
        return raw.split(";;").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                try {
                    ZoneId.of(parts[1])
                    WorldCityClock(parts[0], parts[1])
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    fun saveWorldCities(cities: List<WorldCityClock>) {
        val encoded = cities.joinToString(";;") { "${it.cityName}|${it.zoneId}" }
        prefs.edit().putString("world_cities_v1", encoded).apply()
    }

    fun loadInstalledApps(useMalayalamNames: Boolean = true): List<InstalledApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val seenPackages = HashSet<String>()
        val result = ArrayList<InstalledApp>()

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            if (!seenPackages.add(pkg)) continue

            val rawLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (rawLabel.isEmpty()) continue

            val displayLabel = if (useMalayalamNames) {
                malayalamAppNames[rawLabel.lowercase()] ?: rawLabel
            } else {
                rawLabel
            }

            val groupLetter = extractGroupLetter(displayLabel)
            result.add(
                InstalledApp(
                    packageName = pkg,
                    englishName = rawLabel,
                    displayName = displayLabel,
                    groupLetter = groupLetter
                )
            )
        }

        return result.sortedWith(
            compareBy<InstalledApp> {
                val idx = indexOrder.indexOf(it.groupLetter)
                if (idx == -1) 999 else idx
            }.thenBy { it.displayName.lowercase() }
        )
    }

    fun groupApps(apps: List<InstalledApp>): List<AppGroup> {
        return apps
            .groupBy { it.groupLetter }
            .map { (letter, list) -> AppGroup(letter, list) }
            .sortedBy {
                val idx = indexOrder.indexOf(it.letter)
                if (idx == -1) 999 else idx
            }
    }

    private fun extractGroupLetter(label: String): String {
        val firstChar = label.trim().firstOrNull() ?: return "#"
        return when {
            firstChar in '\u0D00'..'\u0D7F' -> firstChar.toString()
            firstChar.isLetter() -> firstChar.uppercaseChar().toString()
            else -> "#"
        }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun launchShortcut(shortcutId: String, preferredPackages: List<String>, fallbackAction: String) {
        val savedPkg = prefs.getString("shortcut_$shortcutId", null)
        if (!savedPkg.isNullOrEmpty() && launchApp(savedPkg)) {
            return
        }

        for (pkg in preferredPackages) {
            if (launchApp(pkg)) return
        }

        try {
            val intent = when (fallbackAction) {
                "DIAL" -> Intent(Intent.ACTION_DIAL)
                "SMS" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) }
                "BROWSER" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                "EMAIL" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_EMAIL) }
                "MUSIC" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MUSIC) }
                else -> null
            }
            intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                context.startActivity(intent)
            }
        } catch (_: Exception) {
        }
    }

    fun saveCustomShortcut(shortcutId: String, packageName: String) {
        prefs.edit().putString("shortcut_$shortcutId", packageName).apply()
    }

    fun openAppInfo(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
