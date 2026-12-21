package com.malayalam.launcher.data

import com.malayalam.launcher.model.HolidayCountry
import com.malayalam.launcher.model.HolidayItem
import com.malayalam.launcher.model.UpcomingHoliday
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.temporal.ChronoUnit
import kotlin.math.floor

object MalayalamCalendarHelper {

    private val malayalamMonths = listOf(
        "ചിങ്ങം", "കന്നി", "തുലാം", "വൃശ്ചികം", "ധനു", "മകരം",
        "കുംഭം", "മീനം", "മേടം", "ഇടവം", "മിഥുനം", "കർക്കടകം"
    )

    private val gregorianMalayalamMonths = listOf(
        "ജനുവരി", "ഫെബ്രുവരി", "മാർച്ച്", "ഏപ്രിൽ", "മേയ്", "ജൂൺ",
        "ജൂലൈ", "ഓഗസ്റ്റ്", "സെപ്റ്റംബർ", "ഒക്ടോബർ", "നവംബർ", "ഡിസംബർ"
    )

    private val nakshatras = listOf(
        "അശ്വതി", "ഭരണി", "കാർത്തിക", "രോഹിണി", "മകയിരം", "തിരുവാതിര",
        "പുണർതം", "പൂയം", "ആയില്യം", "മകം", "പൂരം", "ഉത്രം",
        "അത്തം", "ചിത്തിര", "ചോതി", "വിശാഖം", "അനിഴം", "തൃക്കേട്ട",
        "മൂലം", "പൂരാടം", "ഉത്രാടം", "തിരുവോണം", "അവിട്ടം", "ചതയം",
        "പൂരുരുട്ടാതി", "ഉത്രട്ടാതി", "രേവതി"
    )

    fun formatGregorianMalayalam(date: LocalDate): String {
        val weekday = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "തിങ്കൾ"
            DayOfWeek.TUESDAY -> "ചൊവ്വ"
            DayOfWeek.WEDNESDAY -> "ബുധൻ"
            DayOfWeek.THURSDAY -> "വ്യാഴം"
            DayOfWeek.FRIDAY -> "വെള്ളി"
            DayOfWeek.SATURDAY -> "ശനി"
            DayOfWeek.SUNDAY -> "ഞായർ"
        }
        val monthName = gregorianMalayalamMonths[date.monthValue - 1]
        return "$weekday, ${date.dayOfMonth}$monthName"
    }

    fun getKollavarshamString(date: LocalDate): String {
        val anchor = LocalDate.of(2026, 8, 17)
        val daysFromAnchor = ChronoUnit.DAYS.between(anchor, date).toInt()
        val yearOffset = floor(daysFromAnchor / 365.25).toInt()
        val kollamYear = 1202 + yearOffset
        val yearStart = anchor.plusDays((yearOffset * 365.25).toLong())
        var dayInYear = ChronoUnit.DAYS.between(yearStart, date).toInt()
        if (dayInYear < 0) dayInYear += 365

        val monthLengths = listOf(31, 31, 30, 30, 29, 30, 30, 31, 31, 32, 31, 30)
        var mIdx = 0
        var rem = dayInYear
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val malDay = rem + 1
        val malMonth = malayalamMonths[mIdx]

        val refDate = LocalDate.of(2026, 12, 15)
        val diffDays = ChronoUnit.DAYS.between(refDate, date).toDouble()
        val rawIdx = ((12.0 + diffDays * (27.0 / 27.321661)).toInt() % 27 + 27) % 27
        val nakshatra = nakshatras[rawIdx]

        return "$malMonth$malDay, $kollamYear · $nakshatra"
    }

    fun getUpcomingHolidays(today: LocalDate): List<UpcomingHoliday> {
        val all = listOf(
            HolidayItem(
                id = "new_year",
                title = "New Year's Day",
                malayalamTitle = "പുതുവത്സര ദിനം",
                month = 1,
                day = 1,
                flags = listOf("🇮🇳", "🇸🇦", "🇦🇪", "🇬🇧", "🇺🇸"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "India (ഇന്ത്യ)", "Kochi, Thiruvananthapuram, Bengaluru, Mumbai"),
                    HolidayCountry("🇦🇪", "UAE (യു.എ.ഇ)", "Dubai, Abu Dhabi, Sharjah"),
                    HolidayCountry("🇬🇧", "United Kingdom", "London, Edinburgh, Manchester"),
                    HolidayCountry("🇺🇸", "United States", "New York, Houston, Los Angeles")
                ),
                description = "ഗ്രിഗോറിയൻ കലണ്ടറിലെ പുതിയ വർഷത്തിന്റെ ആദ്യ ദിനം. ലോകമെമ്പാടുമുള്ള പ്രധാന നഗരങ്ങളിൽ ആഘോഷങ്ങളും ഒത്തുചേരലുകളും നടക്കുന്നു."
            ),
            HolidayItem(
                id = "republic_day",
                title = "Republic Day",
                malayalamTitle = "റിപ്പബ്ലിക് ദിനം",
                month = 1,
                day = 26,
                flags = listOf("🇮🇳"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "India (ഇന്ത്യ)", "New Delhi, Thiruvananthapuram, Kochi, Kozhikode")
                ),
                description = "1950 ജനുവരി 26-ന് ഇന്ത്യൻ ഭരണഘടന നിലവിൽ വന്നതിന്റെ സ്മരണയ്ക്കായി രാജ്യത്തുടനീളം പതാക ഉയർത്തലും പരേഡുകളും നടക്കുന്നു."
            ),
            HolidayItem(
                id = "vishu",
                title = "Vishu",
                malayalamTitle = "വിഷു",
                month = 4,
                day = 14,
                flags = listOf("🇮🇳", "🇸🇦", "🇦🇪", "🇶🇦"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "Kerala, India (കേരളം)", "Thrissur, Guruvayur, Kochi, Palakkad, Kannur"),
                    HolidayCountry("🇸🇦", "Saudi Arabia (സൗദി അറേബ്യ)", "Al Jubail, Riyadh, Dammam, Jeddah"),
                    HolidayCountry("🇦🇪", "UAE (യു.എ.ഇ)", "Dubai, Abu Dhabi, Sharjah")
                ),
                description = "മലയാളികളുടെ കാർഷിക പുതുവത്സരവും സമൃദ്ധിയുടെ ഉത്സവവുമാണ് വിഷു. വിഷുക്കണി, വിഷുക്കൈനീട്ടം, വിഷുസദ്യ എന്നിവയാണ് പ്രധാന ആഘോഷങ്ങൾ."
            ),
            HolidayItem(
                id = "independence_day",
                title = "Independence Day",
                malayalamTitle = "സ്വാതന്ത്ര്യ ദിനം",
                month = 8,
                day = 15,
                flags = listOf("🇮🇳"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "India (ഇന്ത്യ)", "New Delhi, Thiruvananthapuram, Kochi, Chennai")
                ),
                description = "1947 ഓഗസ്റ്റ് 15-ന് ഇന്ത്യ സ്വാതന്ത്ര്യം നേടിയതിന്റെ ഓർമ്മയ്ക്കായി രാജ്യമെമ്പാടും ദേശീയ ആഘോഷങ്ങൾ നടക്കുന്നു."
            ),
            HolidayItem(
                id = "onam",
                title = "Thiruvonam",
                malayalamTitle = "തിരുവോണം",
                month = 8,
                day = 26,
                flags = listOf("🇮🇳", "🇸🇦", "🇦🇪", "🇬🇧", "🇺🇸"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "Kerala, India (കേരളം)", "Thiruvananthapuram, Thrippunithura, Thrissur, Kozhikode"),
                    HolidayCountry("🇸🇦", "Saudi Arabia", "Al Jubail, Riyadh, Dammam"),
                    HolidayCountry("🇦🇪", "UAE", "Dubai, Abu Dhabi"),
                    HolidayCountry("🇬🇧", "UK & USA", "London, Houston, New York")
                ),
                description = "കേരളത്തിന്റെ ദേശീയ ഉത്സവമായ ഓണത്തിലെ ഏറ്റവും പ്രധാന ദിനം. അത്തപ്പൂക്കളം, ഓണക്കോടി, വിഭവസമൃദ്ധമായ ഓണസദ്യ എന്നിവയോടെ ലോകമെമ്പാടുമുള്ള മലയാളികൾ ആഘോഷിക്കുന്നു."
            ),
            HolidayItem(
                id = "saudi_national_day",
                title = "Saudi National Day",
                malayalamTitle = "സൗദി ദേശീയ ദിനം",
                month = 9,
                day = 23,
                flags = listOf("🇸🇦"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇸🇦", "Saudi Arabia (സൗദി അറേബ്യ)", "Al Jubail, Riyadh, Dammam, Khobar, Jeddah")
                ),
                description = "സൗദി അറേബ്യയുടെ ഏകീകരണത്തിന്റെ സ്മരണയ്ക്കായി രാജ്യത്തുടനീളം പൊതുഅവധിയും ആഘോഷങ്ങളും നടക്കുന്നു."
            ),
            HolidayItem(
                id = "gandhi_jayanti",
                title = "Gandhi Jayanti",
                malayalamTitle = "ഗാന്ധി ജയന്തി",
                month = 10,
                day = 2,
                flags = listOf("🇮🇳"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "India (ഇന്ത്യ)", "New Delhi, Porbandar, Thiruvananthapuram, Kochi")
                ),
                description = "രാഷ്ട്രപിതാവ് മഹാത്മാഗാന്ധിയുടെ ജന്മദിനം. രാജ്യമെമ്പാടും സേവന പ്രവർത്തനങ്ങളും അനുസ്മരണങ്ങളും നടക്കുന്നു."
            ),
            HolidayItem(
                id = "christmas",
                title = "Christmas",
                malayalamTitle = "ക്രിസ്മസ്",
                month = 12,
                day = 25,
                flags = listOf("🇮🇳", "🎄", "🇮🇹", "🇬🇧", "🇺🇸", "🇨🇦"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇳", "India (ഇന്ത്യ)", "Kochi, Kottayam, Thrissur, Goa, Mumbai"),
                    HolidayCountry("🇮🇹", "Italy (ഇറ്റലി)", "Rome, Vatican City, Milan, Florence"),
                    HolidayCountry("🇬🇧", "United Kingdom (യു.കെ)", "London, Edinburgh, Birmingham"),
                    HolidayCountry("🇺🇸", "United States (അമേരിക്ക)", "New York, Houston, Chicago"),
                    HolidayCountry("🇨🇦", "Canada (കാനഡ)", "Toronto, Vancouver, Ottawa")
                ),
                description = "യേശുക്രിസ്തുവിന്റെ ജനനത്തിരുനാൾ. ക്രിസ്മസ് ട്രീ, നക്ഷത്രവിളക്കുകൾ, പാതിരാ കുർബാന, കേക്ക്, സ്നേഹവിരുന്നുകൾ എന്നിവയോടെ ലോകമെമ്പാടും ആഘോഷിക്കുന്നു."
            ),
            HolidayItem(
                id = "st_stephens_day",
                title = "St. Stephen's Day",
                malayalamTitle = "സെന്റ് സ്റ്റീഫൻസ് ദിനം",
                month = 12,
                day = 26,
                flags = listOf("🇮🇹", "🇮🇪", "🇬🇧", "🇦🇹", "🇩🇪"),
                celebratingPlaces = listOf(
                    HolidayCountry("🇮🇹", "Italy (ഇറ്റലി)", "Milan, Rome, Venice, Naples"),
                    HolidayCountry("🇮🇪", "Ireland (അയർലൻഡ്)", "Dublin, Cork, Galway"),
                    HolidayCountry("🇬🇧", "United Kingdom (Boxing Day)", "London, Manchester, Glasgow"),
                    HolidayCountry("🇦🇹", "Austria & Germany", "Vienna, Munich, Berlin")
                ),
                description = "ക്രിസ്മസിന് തൊട്ടടുത്ത ദിവസമായ ഡിസംബർ 26-ന് വിശുദ്ധ സ്റ്റീഫന്റെ സ്മരണയ്ക്കായി ഇറ്റലി, അയർലൻഡ് തുടങ്ങിയ യൂറോപ്യൻ രാജ്യങ്ങളിൽ പൊതുഅവധിയായി ആഘോഷിക്കുന്നു."
            )
        )

        return all.map { item ->
            var target = LocalDate.of(today.year, item.month, item.day)
            if (target.isBefore(today)) {
                target = target.plusYears(1)
            }
            val daysUntil = ChronoUnit.DAYS.between(today, target)
            UpcomingHoliday(item, daysUntil)
        }.sortedBy { it.daysLeft }.take(2)
    }

    private val malayalamMonthsEn = listOf(
        "Chingam", "Kanni", "Thulam", "Vrishchikam", "Dhanu", "Makaram",
        "Kumbham", "Meenam", "Medam", "Idavam", "Mithunam", "Karkidakam"
    )

    private val nakshatrasEn = listOf(
        "Ashwathi", "Bharani", "Karthika", "Rohini", "Makayiram", "Thiruvathira",
        "Punartham", "Pooyam", "Ayilyam", "Makam", "Pooram", "Uthram",
        "Atham", "Chithira", "Chothi", "Vishakham", "Anizham", "Thrikketta",
        "Moolam", "Pooradam", "Uthradam", "Thiruvonam", "Avittam", "Chathayam",
        "Pooruruttathi", "Uthrattathi", "Revathi"
    )

    fun formatGregorianEnglish(date: LocalDate): String {
        return date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))
    }

    fun getKollavarshamEnglishString(date: LocalDate): String {
        val anchor = LocalDate.of(2026, 8, 17)
        val daysFromAnchor = ChronoUnit.DAYS.between(anchor, date).toInt()
        val yearOffset = floor(daysFromAnchor / 365.25).toInt()
        val kollamYear = 1202 + yearOffset
        val yearStart = anchor.plusDays((yearOffset * 365.25).toLong())
        var dayInYear = ChronoUnit.DAYS.between(yearStart, date).toInt()
        if (dayInYear < 0) dayInYear += 365

        val monthLengths = listOf(31, 31, 30, 30, 29, 30, 30, 31, 31, 32, 31, 30)
        var mIdx = 0
        var rem = dayInYear
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val malDay = rem + 1
        val malMonth = malayalamMonthsEn[mIdx]

        val refDate = LocalDate.of(2026, 12, 15)
        val diffDays = ChronoUnit.DAYS.between(refDate, date).toDouble()
        val rawIdx = ((12.0 + diffDays * (27.0 / 27.321661)).toInt() % 27 + 27) % 27
        val nakshatra = nakshatrasEn[rawIdx]

        return "$malMonth $malDay, $kollamYear · $nakshatra"
    }

    fun getHolidayEnglishDescription(holidayId: String, fallback: String): String = when (holidayId) {
        "new_year" -> "The first day of the Gregorian calendar year, celebrated worldwide with gatherings and festivities."
        "republic_day" -> "Commemorates the day the Constitution of India came into effect on 26 January 1950, marked by flag hoisting and parades."
        "vishu" -> "Kerala's traditional agricultural new year and festival of prosperity, celebrated with Vishukkani, Vishukkaineettam, and Vishusadya."
        "independence_day" -> "Marks India's independence on 15 August 1947 with national celebrations across the country."
        "onam" -> "The most important day of Onam, Kerala's national festival, celebrated globally with Athappookkalam, Onakkodi, and Onasadya."
        "saudi_national_day" -> "Marks the unification of Saudi Arabia with a public holiday and celebrations across the Kingdom."
        "gandhi_jayanti" -> "Birthday of Mahatma Gandhi, observed across India with remembrance events and community service."
        "christmas" -> "Celebrates the birth of Jesus Christ with Christmas trees, star lanterns, midnight mass, cake, and family feasts worldwide."
        "st_stephens_day" -> "Observed on December 26, the day after Christmas, as a public holiday in Italy, Ireland, and several European countries (Boxing Day in the UK)."
        else -> fallback
    }

    fun cleanCountryNameEnglish(raw: String): String {
        return raw.replace(Regex("\\s*\\([^\\)]*[\\u0D00-\\u0D7F][^\\)]*\\)"), "").trim()
    }
}
