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
import com.malayalam.launcher.model.CityCoord
import com.malayalam.launcher.model.CreatorInfo
import com.malayalam.launcher.model.KnownAppName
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
        WorldClockCity("paris", "Paris", "Europe/Paris"),
        WorldClockCity("dublin", "Dublin", "Europe/Dublin")
    )

    private val cityCoordinates: List<CityCoord> = listOf(
        CityCoord("al jubail", 27.0046, 49.6583),
        CityCoord("kerala", 10.1632, 76.6413),
        CityCoord("kochi", 9.9312, 76.2673),
        CityCoord("riyadh", 24.7136, 46.6753),
        CityCoord("dubai", 25.2048, 55.2708),
        CityCoord("doha", 25.2854, 51.5310),
        CityCoord("london", 51.5072, -0.1276),
        CityCoord("houston", 29.7604, -95.3698),
        CityCoord("new york", 40.7128, -74.0060),
        CityCoord("milan", 45.4642, 9.1900),
        CityCoord("qidong", 31.8082, 121.6574),
        CityCoord("maputo", -25.9692, 32.5732),
        CityCoord("dublin", 53.3498, -6.2603)
    )

    private val knownMalayalamAppNames: List<KnownAppName> = listOf(
        KnownAppName("reelshort", "റീൽഷോർട്ട്"),
        KnownAppName("reel", "റീൽ"),
        KnownAppName("short", "ഷോർട്ട്"),
        KnownAppName("whatsapp business", "WA ബിസിനസ്"),
        KnownAppName("wa business", "WA ബിസിനസ്"),
        KnownAppName("whatsapp", "വാട്ട്‌സ്ആപ്പ്"),
        KnownAppName("wa", "WA"),
        KnownAppName("business", "ബിസിനസ്"),
        KnownAppName("phone", "ഫോൺ"),
        KnownAppName("contacts", "കോൺടാക്റ്റുകൾ"),
        KnownAppName("messages", "മെസേജുകൾ"),
        KnownAppName("gmail", "ജിമെയിൽ"),
        KnownAppName("google chrome", "ക്രോം"),
        KnownAppName("chrome", "ക്രോം"),
        KnownAppName("youtube music", "യൂട്യൂബ് മ്യൂസിക്"),
        KnownAppName("youtube", "യൂട്യൂബ്"),
        KnownAppName("camera", "ക്യാമറ"),
        KnownAppName("gallery", "ഗാലറി"),
        KnownAppName("google photos", "ഗൂഗിൾ ഫോട്ടോസ്"),
        KnownAppName("photos", "ഫോട്ടോസ്"),
        KnownAppName("google maps", "ഗൂഗിൾ മാപ്സ്"),
        KnownAppName("maps", "മാപ്സ്"),
        KnownAppName("settings", "സെറ്റിംഗ്സ്"),
        KnownAppName("calculator", "കാൽക്കുലേറ്റർ"),
        KnownAppName("calendar", "കലണ്ടർ"),
        KnownAppName("clock", "ക്ലോക്ക്"),
        KnownAppName("my files", "മൈ ഫയൽസ്"),
        KnownAppName("files", "ഫയലുകൾ"),
        KnownAppName("google play store", "പ്ലേ സ്റ്റോർ"),
        KnownAppName("play store", "പ്ലേ സ്റ്റോർ"),
        KnownAppName("google", "ഗൂഗിൾ"),
        KnownAppName("instagram", "ഇൻസ്റ്റാഗ്രാം"),
        KnownAppName("facebook", "ഫേസ്ബുക്ക്"),
        KnownAppName("messenger", "മെസഞ്ചർ"),
        KnownAppName("telegram", "ടെലിഗ്രാം"),
        KnownAppName("spotify", "സ്പോട്ടിഫൈ"),
        KnownAppName("weather", "കാലാവസ്ഥ"),
        KnownAppName("google drive", "ഗൂഗിൾ ഡ്രൈവ്"),
        KnownAppName("drive", "ഡ്രൈവ്"),
        KnownAppName("google meet", "ഗൂഗിൾ മീറ്റ്"),
        KnownAppName("meet", "മീറ്റ്"),
        KnownAppName("radio", "റേഡിയോ"),
        KnownAppName("music", "മ്യൂസിക്"),
        KnownAppName("samsung internet", "സാംസങ് ഇന്റർനെറ്റ്"),
        KnownAppName("internet", "ഇന്റർനെറ്റ്"),
        KnownAppName("galaxy store", "ഗാലക്സി സ്റ്റോർ"),
        KnownAppName("samsung health", "സാംസങ് ഹെൽത്ത്"),
        KnownAppName("samsung notes", "സാംസങ് നോട്സ്"),
        KnownAppName("smartthings", "സ്മാർട്ട് തിംഗ്സ്"),
        KnownAppName("voice recorder", "വോയ്‌സ് റെക്കോർഡർ"),
        KnownAppName("recorder", "റെക്കോർഡർ"),
        KnownAppName("amazon", "ആമസോൺ"),
        KnownAppName("flipkart", "ഫ്ലിപ്കാർട്ട്"),
        KnownAppName("netflix", "നെറ്റ്ഫ്ലിക്സ്"),
        KnownAppName("prime video", "പ്രൈം വീഡിയോ"),
        KnownAppName("hotstar", "ഹോട്ട്സ്റ്റാർ"),
        KnownAppName("jiohotstar", "ജിയോ ഹോട്ട്സ്റ്റാർ"),
        KnownAppName("google pay", "ഗൂഗിൾ പേ"),
        KnownAppName("gpay", "ഗൂഗിൾ പേ"),
        KnownAppName("phonepe", "ഫോൺപേ"),
        KnownAppName("paytm", "പേടിഎം"),
        KnownAppName("truecaller", "ട്രൂകോളർ"),
        KnownAppName("snapchat", "സ്നാപ്ചാറ്റ്"),
        KnownAppName("linkedin", "ലിങ്ക്ഡ്ഇൻ"),
        KnownAppName("twitter", "ട്വിറ്റർ"),
        KnownAppName("x", "എക്സ്"),
        KnownAppName("zoom", "സൂം"),
        KnownAppName("teams", "ടീംസ്"),
        KnownAppName("outlook", "ഔട്ട്ലുക്ക്"),
        KnownAppName("onedrive", "വൺഡ്രൈവ്"),
        KnownAppName("word", "വേർഡ്"),
        KnownAppName("excel", "എക്സൽ"),
        KnownAppName("powerpoint", "പവർപോയിന്റ്"),
        KnownAppName("termux", "ടെർമക്സ്"),
        KnownAppName("github", "ഗിറ്റ്ഹബ്"),
        KnownAppName("chatgpt", "ചാറ്റ്ജിപിടി"),
        KnownAppName("gemini", "ജെമിനി"),
        KnownAppName("aadhaar", "ആധാർ"),
        KnownAppName("maadhaar", "എം-ആധാർ"),
        KnownAppName("digilocker", "ഡിജിലോക്കർ"),
        KnownAppName("absher", "അബ്ഷർ"),
        KnownAppName("tawakkalna", "തവക്കൽന"),
        KnownAppName("nafath", "നഫാത്ത്"),
        KnownAppName("alrajhi bank", "അൽ രാജ്ഹി ബാങ്ക്"),
        KnownAppName("alrajhi capital", "അൽ രാജ്ഹി ക്യാപിറ്റൽ"),
        KnownAppName("stc", "എസ്ടിസി"),
        KnownAppName("mobily", "മൊബൈലി"),
        KnownAppName("zain", "സെയ്ൻ"),
        KnownAppName("noon", "നൂൺ"),
        KnownAppName("hungerstation", "ഹംഗർസ്റ്റേഷൻ"),
        KnownAppName("jahez", "ജാഹെസ്"),
        KnownAppName("lulu", "ലുലു"),
        KnownAppName("aptoide", "ആപ്റ്റോയിഡ്"),
        KnownAppName("arattai", "അരട്ടൈ")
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
            val lower = cityName.lowercase(Locale.ROOT)
            val found = cityCoordinates.firstOrNull { it.cityKey == lower }
            val lat = found?.lat ?: 27.0046
            val lon = found?.lon ?: 49.6583
            val urlStr =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current_weather=true"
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

    fun getShortcutMode(): com.malayalam.launcher.model.ShortcutMode {
        val id = prefs.getString("shortcut_mode_id", com.malayalam.launcher.model.ShortcutMode.MINIMAL.id)
        return com.malayalam.launcher.model.ShortcutMode.entries.firstOrNull { it.id == id }
            ?: com.malayalam.launcher.model.ShortcutMode.MINIMAL
    }

    fun saveShortcutMode(mode: com.malayalam.launcher.model.ShortcutMode) {
        prefs.edit().putString("shortcut_mode_id", mode.id).commit()
    }

    fun saveShortcutPackage(mode: com.malayalam.launcher.model.ShortcutMode, slotId: String, packageName: String) {
        prefs.edit().putString("shortcut_${mode.id}_$slotId", packageName).commit()
    }

    fun clearShortcutPackage(mode: com.malayalam.launcher.model.ShortcutMode, slotId: String) {
        prefs.edit().remove("shortcut_${mode.id}_$slotId").commit()
    }

    private fun firstInstalled(packages: List<String>): String? {
        val pm = context.packageManager
        for (pkg in packages) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        return null
    }

    private fun resolveDefaultDialer(): String? {
        try {
            val tm = context.getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager
            val def = tm?.defaultDialerPackage
            if (!def.isNullOrBlank() && context.packageManager.getLaunchIntentForPackage(def) != null) return def
        } catch (_: Exception) {}
        val dialIntent = Intent(Intent.ACTION_DIAL)
        val res = context.packageManager.resolveActivity(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        if (!res.isNullOrBlank() && res != "android" && context.packageManager.getLaunchIntentForPackage(res) != null) return res
        return firstInstalled(listOf("com.samsung.android.dialer", "com.google.android.dialer", "com.android.dialer"))
    }

    private fun resolveDefaultSms(): String? {
        try {
            val def = android.provider.Telephony.Sms.getDefaultSmsPackage(context)
            if (!def.isNullOrBlank() && context.packageManager.getLaunchIntentForPackage(def) != null) return def
        } catch (_: Exception) {}
        return firstInstalled(listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms"))
    }

    private fun resolveDefaultBrowser(): String? {
        val pm = context.packageManager
        val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))
        val res = pm.resolveActivity(browserIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        if (!res.isNullOrBlank() && res != "android" && res != context.packageName && pm.getLaunchIntentForPackage(res) != null) {
            return res
        }
        val candidates = pm.queryIntentActivities(browserIntent, PackageManager.MATCH_ALL)
        for (ri in candidates) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg != "android" && pkg != context.packageName && pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        return firstInstalled(listOf("com.android.chrome", "com.sec.android.app.sbrowser", "org.mozilla.firefox", "com.brave.browser", "com.microsoft.emmx"))
    }

    private fun resolveDefaultCamera(): String? {
        val pm = context.packageManager
        val camIntent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        val res = pm.resolveActivity(camIntent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        if (!res.isNullOrBlank() && res != "android" && pm.getLaunchIntentForPackage(res) != null) return res
        val list = pm.queryIntentActivities(camIntent, 0)
        for (ri in list) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg != "android" && pm.getLaunchIntentForPackage(pkg) != null) return pkg
        }
        return firstInstalled(listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera", "com.android.camera", "com.oneplus.camera", "com.oplus.camera"))
    }

    private fun resolvePaymentApp(isEnglish: Boolean = false): Pair<String, String>? {
        val payApps = listOf(
            Triple("com.google.android.apps.nbu.paisa.user", "ഗൂഗിൾ പേ", "Google Pay"),
            Triple("com.phonepe.app", "ഫോൺപേ", "PhonePe"),
            Triple("com.dreamplug.androidapp", "ക്രെഡ്", "CRED"),
            Triple("net.one97.paytm", "പേടിഎം", "Paytm")
        )
        val pm = context.packageManager
        for ((pkg, mlTitle, enTitle) in payApps) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return pkg to (if (isEnglish) enTitle else mlTitle)
        }
        return null
    }

    private fun resolveNotepadPackage(installedApps: List<AppInfo>): String? {
        val direct = firstInstalled(listOf(
            "com.samsung.android.app.notes",
            "com.google.android.keep",
            "com.miui.notes",
            "com.oneplus.note",
            "com.coloros.note",
            "com.microsoft.office.onenote"
        ))
        if (direct != null) return direct
        return installedApps.firstOrNull {
            val l = it.label.lowercase(Locale.ROOT)
            l.contains("note") || l.contains("memo")
        }?.packageName
    }

    private fun resolveIconKeyForApp(packageName: String, label: String): String {
        val p = packageName.lowercase(Locale.ROOT)
        val l = label.lowercase(Locale.ROOT)
        return when {
            p == "com.whatsapp.w4b" || l.contains("whatsapp business") || l.contains("wa business") -> "whatsapp_business"
            p.contains("whatsapp") || l.contains("whatsapp") || l.startsWith("wa ") -> "whatsapp"
            p.contains("dialer") || p.contains("telecom") || p.contains("contacts") || p.contains("truecaller") || l.contains("phone") || l.contains("call") -> "phone"
            p.contains("messaging") || p.contains("mms") || p.contains("telegram") || p.contains("orca") || p.contains("signal") || l.contains("message") || l.contains("sms") -> "messages"
            p.contains("chrome") || p.contains("browser") || p.contains("firefox") || p.contains("brave") || p.contains("emmx") || p.contains("opera") || l.contains("browser") || l.contains("internet") -> "browser"
            p.contains("camera") || l.contains("camera") -> "camera"
            p.contains("gallery") || p.contains("photos") || l.contains("gallery") || l.contains("photo") -> "gallery"
            p.contains(".gm") || p.contains("mail") || p.contains("outlook") || l.contains("mail") -> "gmail"
            p.contains("note") || p.contains("keep") || p.contains("docs") || p.contains("word") || p.contains("pdf") || l.contains("note") || l.contains("memo") -> "notepad"
            p.contains("bank") || p.contains("alrajhi") || p.contains("alinma") || p.contains("alahli") || p.contains("riyad") || l.contains("bank") || l.contains("rajhi") -> "bank"
            p.contains("paisa") || p.contains("phonepe") || p.contains("paytm") || p.contains("dreamplug") || p.contains("stcpay") || p.contains("urpay") || l.contains("pay") || l.contains("wallet") -> "payment"
            p.contains("amazon") || p.contains("flipkart") || p.contains("noon") || p.contains("lulu") || p.contains("jarir") || p.contains("myntra") || l.contains("amazon") || l.contains("shop") || l.contains("store") -> "shopping"
            p.contains("hungerstation") || p.contains("jahez") || p.contains("toyou") || p.contains("zomato") || p.contains("swiggy") || p.contains("talabat") || l.contains("food") -> "food"
            p.contains("youtube") || p.contains("netflix") || p.contains("hotstar") || p.contains("video") || l.contains("youtube") || l.contains("video") -> "youtube"
            p.contains("music") || p.contains("spotify") || p.contains("radio") || p.contains("anghami") || l.contains("music") || l.contains("radio") -> "music"
            p.contains("instagram") || l.contains("instagram") -> "instagram"
            p.contains("facebook") || p.contains("linkedin") || p.contains("twitter") || l.contains("facebook") -> "facebook"
            p.contains("maps") || p.contains("waze") || p.contains("uber") || p.contains("careem") || l.contains("map") -> "maps"
            p.contains("calc") || l.contains("calculator") -> "calculator"
            p.contains("calendar") || l.contains("calendar") -> "calendar"
            p.contains("clock") || p.contains("alarm") || l.contains("clock") -> "clock"
            p.contains("settings") || l.contains("settings") -> "settings"
            p.contains("files") || p.contains("myfiles") || p.contains("drive") || p.contains("onedrive") || l.contains("file") -> "files"
            else -> "custom_app"
        }
    }

    fun getResolvedShortcuts(
        mode: com.malayalam.launcher.model.ShortcutMode,
        installedApps: List<AppInfo>,
        isEnglish: Boolean = isAppEnglish()
    ): List<com.malayalam.launcher.model.ResolvedShortcut> {
        val pm = context.packageManager
        fun makeSlot(id: String, title: String, iconKey: String, autoPkg: String?): com.malayalam.launcher.model.ResolvedShortcut {
            val slot = ShortcutSlot(id, title, iconKey, prefs.getString("shortcut_${mode.id}_$id", null), emptyList())
            val customPkg = slot.assignedPackage
            if (!customPkg.isNullOrBlank() && pm.getLaunchIntentForPackage(customPkg) != null) {
                val app = installedApps.firstOrNull { it.packageName == customPkg }
                val rawLabel = app?.label ?: try {
                    pm.getApplicationLabel(pm.getApplicationInfo(customPkg, 0)).toString()
                } catch (_: Exception) { title }
                val customMl = prefs.getString("custom_ml_$customPkg", null)
                val resolvedTitle = if (isEnglish) rawLabel else (app?.malayalamLabel ?: if (!customMl.isNullOrBlank()) customMl else toMalayalamLabel(rawLabel))
                val resolvedKey = resolveIconKeyForApp(customPkg, rawLabel)
                val drawable = app?.icon ?: try { pm.getApplicationIcon(customPkg) } catch (_: Exception) { null }
                return com.malayalam.launcher.model.ResolvedShortcut(slot, resolvedTitle, resolvedKey, customPkg, false, drawable)
            }
            if (!autoPkg.isNullOrBlank() && pm.getLaunchIntentForPackage(autoPkg) != null) {
                val app = installedApps.firstOrNull { it.packageName == autoPkg }
                return com.malayalam.launcher.model.ResolvedShortcut(slot, title, iconKey, autoPkg, false, app?.icon)
            }
            return com.malayalam.launcher.model.ResolvedShortcut(slot, if (isEnglish) "Add" else "ചേർക്കുക", "add", null, true, null)
        }
        return when (mode) {
            com.malayalam.launcher.model.ShortcutMode.MINIMAL -> {
                val pay = resolvePaymentApp(isEnglish)
                listOf(
                    makeSlot("min_phone", if (isEnglish) "Phone" else "ഫോൺ", "phone", resolveDefaultDialer()),
                    makeSlot("min_msg", if (isEnglish) "Messages" else "മെസേജുകൾ", "messages", resolveDefaultSms()),
                    makeSlot("min_browser", if (isEnglish) "Browser" else "ബ്രൗസർ", "browser", resolveDefaultBrowser()),
                    makeSlot("min_camera", if (isEnglish) "Camera" else "ക്യാമറ", "camera", resolveDefaultCamera()),
                    makeSlot("min_pay", pay?.second ?: (if (isEnglish) "Add" else "ചേർക്കുക"), if (pay != null) "payment" else "add", pay?.first),
                    makeSlot("min_extra", if (isEnglish) "Add" else "ചേർക്കുക", "add", null)
                )
            }
            com.malayalam.launcher.model.ShortcutMode.BUSINESS -> listOf(
                makeSlot("biz_phone", if (isEnglish) "Phone" else "ഫോൺ", "phone", resolveDefaultDialer()),
                makeSlot("biz_msg", if (isEnglish) "Messages" else "മെസേജുകൾ", "messages", resolveDefaultSms()),
                makeSlot("biz_notes", if (isEnglish) "Notes" else "നോട്ട്പാഡ്", "notepad", resolveNotepadPackage(installedApps)),
                makeSlot("biz_camera", if (isEnglish) "Camera" else "ക്യാമറ", "camera", resolveDefaultCamera()),
                makeSlot("biz_w4b", if (isEnglish) "WA Business" else "WA ബിസിനസ്", "whatsapp", "com.whatsapp.w4b"),
                makeSlot("biz_gmail", if (isEnglish) "Gmail" else "ജിമെയിൽ", "gmail", "com.google.android.gm")
            )
            com.malayalam.launcher.model.ShortcutMode.SOCIAL -> listOf(
                makeSlot("soc_phone", if (isEnglish) "Phone" else "ഫോൺ", "phone", resolveDefaultDialer()),
                makeSlot("soc_camera", if (isEnglish) "Camera" else "ക്യാമറ", "camera", resolveDefaultCamera()),
                makeSlot("soc_wa", if (isEnglish) "WhatsApp" else "വാട്ട്‌സ്ആപ്പ്", "whatsapp", "com.whatsapp"),
                makeSlot("soc_fb", if (isEnglish) "Facebook" else "ഫേസ്ബുക്ക്", "facebook", firstInstalled(listOf("com.facebook.katana", "com.facebook.lite"))),
                makeSlot("soc_yt", if (isEnglish) "YouTube" else "യൂട്യൂബ്", "youtube", "com.google.android.youtube"),
                makeSlot("soc_ig", if (isEnglish) "Instagram" else "ഇൻസ്റ്റാഗ്രാം", "instagram", "com.instagram.android")
            )
        }
    }

    fun getSelectedTheme(): LauncherThemeOption {
        val id = prefs.getString("selected_theme_id", LauncherThemeOption.WARM_CREAM.id)
        return LauncherThemeOption.entries.firstOrNull { it.id == id } ?: LauncherThemeOption.WARM_CREAM
    }

    fun saveSelectedTheme(theme: LauncherThemeOption) {
        prefs.edit().putString("selected_theme_id", theme.id).commit()
    }

    fun isAppEnglish(): Boolean {
        return prefs.getBoolean("app_language_english", false)
    }

    fun setAppEnglish(isEnglish: Boolean) {
        prefs.edit()
            .putBoolean("app_language_english", isEnglish)
            .putBoolean("drawer_language_malayalam", !isEnglish)
            .commit()
    }

    fun isLanguagePromptShown(): Boolean {
        return prefs.getBoolean("language_prompt_shown", false)
    }

    fun markLanguagePromptShown() {
        prefs.edit().putBoolean("language_prompt_shown", true).commit()
    }

    fun isDrawerMalayalam(): Boolean {
        return prefs.getBoolean("drawer_language_malayalam", true)
    }

    fun setDrawerMalayalam(isMalayalam: Boolean) {
        prefs.edit().putBoolean("drawer_language_malayalam", isMalayalam).apply()
    }

    fun recordRecentApp(packageName: String) {
        val current = getRecentAppPackages().toMutableList()
        current.remove(packageName)
        current.add(0, packageName)
        prefs.edit().putString("recent_apps_csv", current.joinToString(",")).commit()
    }

    fun getEnabledQuickPanels(): List<String> {
        val raw = prefs.getString("quick_panel_enabled_csv", null)
        if (raw.isNullOrBlank()) return listOf("apps")
        val valid = setOf("apps", "people", "tasks", "weather", "tools", "clipboard", "reminders")
        val parsed = raw.split(",").map { it.trim() }.filter { it in valid }.distinct()
        return if (parsed.isEmpty()) listOf("apps") else parsed
    }

    fun saveEnabledQuickPanels(panelIds: List<String>) {
        val clean = panelIds.distinct().ifEmpty { listOf("apps") }
        prefs.edit().putString("quick_panel_enabled_csv", clean.joinToString(",")).commit()
    }

    fun getQuickPanelPeople(): List<QuickPanelPerson> {
        val raw = prefs.getString("quick_panel_people_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(QuickPanelPerson(o.getString("id"), o.getString("name"), o.getString("phone")))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveQuickPanelPeople(people: List<QuickPanelPerson>) {
        val arr = JSONArray()
        people.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("phone", it.phone)
            })
        }
        prefs.edit().putString("quick_panel_people_json", arr.toString()).commit()
    }

    fun getQuickPanelReminders(): List<QuickPanelReminder> {
        val raw = prefs.getString("quick_panel_reminders_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(QuickPanelReminder(o.getString("id"), o.getString("text"), o.optString("due", "Today"), o.optBoolean("done", false)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveQuickPanelReminders(items: List<QuickPanelReminder>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("text", it.text)
                put("due", it.dueLabel)
                put("done", it.isDone)
            })
        }
        prefs.edit().putString("quick_panel_reminders_json", arr.toString()).commit()
    }

    fun getQuickPanelClipboard(): List<String> {
        val raw = prefs.getString("quick_panel_clipboard_json", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optString(i, "").trim()
                    if (t.isNotEmpty()) add(t)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveQuickPanelClipboard(items: List<String>) {
        val arr = JSONArray()
        items.distinct().take(12).forEach { arr.put(it) }
        prefs.edit().putString("quick_panel_clipboard_json", arr.toString()).commit()
    }

    fun getQuickPanelPackages(installedApps: List<AppInfo>): List<String> {
        val initialized = prefs.getBoolean("quick_panel_initialized", false)
        if (!initialized && installedApps.isNotEmpty()) {
            val preferred = listOf(
                "com.samsung.android.app.notes",
                "com.google.android.keep",
                "com.sec.android.app.popupcalculator",
                "com.google.android.calculator",
                "com.samsung.android.calendar",
                "com.google.android.calendar",
                "com.sec.android.gallery3d",
                "com.google.android.apps.photos",
                "com.sec.android.app.myfiles",
                "com.google.android.documentsui"
            )
            val defaults = preferred.filter { pkg -> installedApps.any { it.packageName == pkg } }.toMutableList()
            for (app in installedApps) {
                if (defaults.size >= 5) break
                if (app.packageName !in defaults) defaults.add(app.packageName)
            }
            saveQuickPanelPackages(defaults)
            return defaults
        }
        val raw = prefs.getString("quick_panel_packages_csv", "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun saveQuickPanelPackages(packages: List<String>) {
        prefs.edit()
            .putBoolean("quick_panel_initialized", true)
            .putString("quick_panel_packages_csv", packages.distinct().joinToString(","))
            .commit()
    }

    fun getRecentAppPackages(): List<String> {
        val raw = prefs.getString("recent_apps_csv", "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun saveCustomMalayalamName(packageName: String, customName: String) {
        val clean = customName.trim()
        if (clean.isEmpty()) {
            prefs.edit().remove("custom_ml_$packageName").apply()
        } else {
            prefs.edit().putString("custom_ml_$packageName", clean).apply()
        }
    }

    fun getCreatorInfo(): CreatorInfo {
        return CreatorInfo(
            name = "Dony Joseph Joy",
            role = "Creator & Designer · DJ's Malayalam Minimalistic Launcher",
            bio = "മലയാളികൾക്കായി ലളിതവും മനോഹരവുമായ ഹോം സ്ക്രീൻ അനുഭവം.",
            contact = ""
        )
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
            val customMl = prefs.getString("custom_ml_$pkg", null)
            val mlLabel = if (!customMl.isNullOrBlank()) customMl else toMalayalamLabel(label)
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
        val trimmed = english.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        for (item in knownMalayalamAppNames) {
            if (lower == item.en) return item.ml
        }
        for (item in knownMalayalamAppNames) {
            if (item.en.length >= 4) {
                if (lower.startsWith(item.en + " ")) return item.ml
                if (lower.endsWith(" " + item.en)) return item.ml
            }
        }
        val camelSplit = trimmed.replace(Regex("([a-z0-9])([A-Z])"), "$1 $2")
        val words = camelSplit.lowercase(Locale.ROOT).split(" ").filter { it.isNotBlank() }
        return words.joinToString(" ") { w ->
            knownMalayalamAppNames.firstOrNull { it.en == w }?.ml ?: transliterateWord(w)
        }.ifBlank { trimmed }
    }
    private fun transliterateWord(word: String): String {
        for (item in knownMalayalamAppNames) {
            if (word == item.en) return item.ml
        }
        var w = word
        if (w.endsWith("tion")) w = w.dropLast(4) + "shan"
        if (w.endsWith("sion")) w = w.dropLast(4) + "shan"
        if (w.length > 3 && w.endsWith("e") && !w.endsWith("ee") && !w.endsWith("le")) {
            w = w.dropLast(1)
        }

        val sb = StringBuilder()
        var i = 0
        while (i < w.length) {
            val c = w[i]
            val next = if (i + 1 < w.length) w[i + 1] else ' '
            val third = if (i + 2 < w.length) w[i + 2] else ' '

            if (!c.isLetter()) {
                sb.append(c)
                i++
                continue
            }

            if (i == 0 && c in listOf('a', 'e', 'i', 'o', 'u')) {
                when {
                    c == 'a' && next == 'a' -> { sb.append('ആ'); i += 2 }
                    c == 'a' && next == 'i' -> { sb.append('ഐ'); i += 2 }
                    c == 'a' && next == 'u' -> { sb.append('ഓ'); i += 2 }
                    c == 'a' -> { sb.append('അ'); i++ }
                    c == 'e' && next == 'e' -> { sb.append('ഈ'); i += 2 }
                    c == 'e' -> { sb.append('എ'); i++ }
                    c == 'i' -> { sb.append('ഇ'); i++ }
                    c == 'o' && next == 'o' -> { sb.append('ഊ'); i += 2 }
                    c == 'o' && next == 'u' -> { sb.append('ഔ'); i += 2 }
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
                "ck" -> { i += 2; "ക്ക്" }
                "ng" -> { i += 2; "ങ്" }
                "tt" -> { i += 2; "ട്ട്" }
                "pp" -> { i += 2; "പ്പ്" }
                "ll" -> { i += 2; "ല്ല്" }
                "ss" -> { i += 2; "സ്സ്" }
                "mm" -> { i += 2; "മ്മ്" }
                "nn" -> { i += 2; "ന്ന്" }
                "kk" -> { i += 2; "ക്ക്" }
                "dd" -> { i += 2; "ഡ്ഡ്" }
                else -> null
            }

            val baseCons = cons ?: run {
                i++
                when (c) {
                    'b' -> "ബ"
                    'c' -> if (next in listOf('e', 'i', 'y')) "സ" else "ക"
                    'd' -> "ഡ"
                    'f' -> "ഫ"
                    'g' -> if (next in listOf('e', 'i', 'y') && third != ' ') "ജ" else "ഗ"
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
                    'x' -> "ക്സ്"
                    'y' -> "യ"
                    'z' -> "സ"
                    else -> ""
                }
            }

            if (baseCons.isEmpty()) continue
            val cleanBase = baseCons.removeSuffix("്")
            sb.append(cleanBase)

            if (i < w.length && w[i] in listOf('a', 'e', 'i', 'o', 'u', 'y')) {
                val v = w[i]
                val v2 = if (i + 1 < w.length) w[i + 1] else ' '
                when {
                    v == 'a' && v2 == 'a' -> { sb.append('ാ'); i += 2 }
                    v == 'a' && (v2 == 'i' || v2 == 'y') -> { sb.append('ൈ'); i += 2 }
                    v == 'a' && (v2 == 'u' || v2 == 'w') -> { sb.append('ൗ'); i += 2 }
                    v == 'a' -> { i++ }
                    v == 'e' && (v2 == 'e' || v2 == 'a') -> { sb.append('ീ'); i += 2 }
                    v == 'e' -> { sb.append('െ'); i++ }
                    v == 'i' -> { sb.append('ി'); i++ }
                    v == 'o' && v2 == 'o' -> { sb.append('ൂ'); i += 2 }
                    v == 'o' && (v2 == 'u' || v2 == 'w') -> { sb.append('ൗ'); i += 2 }
                    v == 'o' && v2 == 'r' && (i + 2 >= w.length || w[i + 2] !in listOf('a', 'e', 'i', 'o', 'u', 'y')) -> { sb.append("ോർ"); i += 2 }
                    v == 'o' -> { sb.append('ൊ'); i++ }
                    v == 'u' -> { sb.append('ു'); i++ }
                    v == 'y' -> { sb.append('ി'); i++ }
                }
            } else if (i >= w.length) {
                when (cleanBase) {
                    "ന" -> { sb.deleteCharAt(sb.length - 1); sb.append('ൻ') }
                    "ര" -> { sb.deleteCharAt(sb.length - 1); sb.append('ർ') }
                    "ല" -> { sb.deleteCharAt(sb.length - 1); sb.append('ൽ') }
                    else -> sb.append('്')
                }
            } else {
                sb.append('്')
            }
        }
        return sb.toString()
    }
}


data class QuickPanelPerson(
    val id: String,
    val name: String,
    val phone: String
)

data class QuickPanelReminder(
    val id: String,
    val text: String,
    val dueLabel: String,
    val isDone: Boolean = false
)
