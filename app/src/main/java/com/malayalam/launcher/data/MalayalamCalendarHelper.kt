package com.malayalam.launcher.data

import java.time.LocalDate

object MalayalamCalendarHelper {

    private val malayalamMonths = listOf(
        "മകരം", "കുംഭം", "മീനം", "മേടം", "ഇടവം", "മിഥുനം",
        "കർക്കടകം", "ചിങ്ങം", "കന്നി", "തുലാം", "വൃശ്ചികം", "ധനു"
    )

    private val nakshatras = listOf(
        "അശ്വതി", "ഭരണി", "കാർത്തിക", "രോഹിണി", "മകയിരം", "തിരുവാതിര",
        "പുണർതം", "പൂയം", "ആയില്യം", "മകം", "പൂരം", "ഉത്രം",
        "അത്തം", "ചിത്തിര", "ചോതി", "വിശാഖം", "അനിഴം", "തൃക്കേട്ട",
        "മൂലം", "പൂരാടം", "ഉത്രാടം", "തിരുവോണം", "അവിട്ടം", "ചതയം",
        "പൂരുരുട്ടാതി", "ഉത്രട്ടാതി", "രേവതി"
    )

    fun formatKollavarshamDate(date: LocalDate): String {
        val monthTransitions = listOf(
            Pair(1, 15), Pair(2, 13), Pair(3, 15), Pair(4, 14),
            Pair(5, 15), Pair(6, 15), Pair(7, 17), Pair(8, 17),
            Pair(9, 17), Pair(10, 18), Pair(11, 17), Pair(12, 16)
        )

        var malMonthIndex = 11
        var startOfMalMonth = LocalDate.of(date.year - 1, 12, 16)

        for (i in monthTransitions.indices) {
            val (m, d) = monthTransitions[i]
            val transitionDate = LocalDate.of(date.year, m, d)
            if (!date.isBefore(transitionDate)) {
                malMonthIndex = i
                startOfMalMonth = transitionDate
            }
        }

        val malDay = (date.toEpochDay() - startOfMalMonth.toEpochDay()).toInt() + 1
        val kollavarshamYear = if (date.monthValue > 8 || (date.monthValue == 8 && date.dayOfMonth >= 17)) {
            date.year - 824
        } else {
            date.year - 825
        }

        val nakshatraIndex = ((date.toEpochDay() % 27).toInt() + 27) % 27
        val nakshatra = nakshatras[nakshatraIndex]

        return "${malayalamMonths[malMonthIndex]} $malDay, $kollavarshamYear · $nakshatra"
    }
}
