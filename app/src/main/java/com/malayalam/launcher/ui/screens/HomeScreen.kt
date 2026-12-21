package com.malayalam.launcher.ui.screens

import androidx.compose.ui.layout.onGloballyPositioned

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.data.MalayalamCalendarHelper
import com.malayalam.launcher.model.AppBadgeCount
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.model.ResolvedShortcut
import com.malayalam.launcher.model.ShortcutMode
import com.malayalam.launcher.model.UpcomingHoliday
import com.malayalam.launcher.model.WeatherState
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    repository: AppRepository,
    installedApps: List<AppInfo>,
    unreadBadges: List<AppBadgeCount>,
    shortcutMode: ShortcutMode,
    isDefaultHome: Boolean,
    onRequestSetDefaultHome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenLauncherMenu: () -> Unit,
    isAppEnglish: Boolean = false
) {
    val basePalette = LocalLauncherPalette.current
    val context = LocalContext.current

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var currentCity by remember { mutableStateOf(repository.getCurrentCity()) }
    var weather by remember { mutableStateOf(WeatherState(cityName = currentCity)) }
    var worldCities by remember { mutableStateOf(repository.getWorldClockCities()) }
    var shortcutRefreshTick by remember { mutableIntStateOf(0) }

    var showCitySelector by remember { mutableStateOf(false) }
    var showQuickPanel by remember { mutableStateOf(false) }
    var showQuickSearch by remember { mutableStateOf(false) }
    var showCurrentCityDialog by remember { mutableStateOf(false) }
    var selectedHoliday by remember { mutableStateOf<UpcomingHoliday?>(null) }
    var editingShortcut by remember { mutableStateOf<ResolvedShortcut?>(null) }

    val resolvedShortcuts = remember(shortcutMode, installedApps, shortcutRefreshTick, isAppEnglish) {
        repository.getResolvedShortcuts(shortcutMode, installedApps, isAppEnglish)
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(15_000L)
        }
    }

    LaunchedEffect(currentCity) {
        weather = repository.fetchLiveWeather(currentCity)
    }

    val timeText = remember(now) {
        now.format(DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH))
    }
    val today = remember(now) { now.toLocalDate() }
    val festivePreviewOverride = FestivePreviewState.previewOverride
    val needsFastFestiveTick = (now.monthValue == 12 && now.dayOfMonth == 31 && now.hour == 23 && now.minute >= 54) ||
        festivePreviewOverride == FestivePhase.FINAL_COUNTDOWN ||
        festivePreviewOverride == FestivePhase.WELCOME_2027
    val festiveNow by androidx.compose.runtime.produceState(initialValue = now, now, needsFastFestiveTick) {
        value = java.time.ZonedDateTime.now()
        while (needsFastFestiveTick) {
            kotlinx.coroutines.delay(1_000L)
            value = java.time.ZonedDateTime.now()
        }
    }
    val activeFestivePhase = remember(festiveNow, festivePreviewOverride) {
        festivePreviewOverride ?: resolveFestivePhase(festiveNow)
    }
    val isNewYearFireworks = activeFestivePhase == FestivePhase.NEW_YEAR_FIREWORKS
    val targetFestiveYear = remember(festiveNow) { if (festiveNow.monthValue == 12) festiveNow.year + 1 else festiveNow.year }
    val fireworksState = remember { FireworksState() }
    var midnightFinaleKey by remember { mutableStateOf("") }
    LaunchedEffect(activeFestivePhase, festiveNow.year, festiveNow.monthValue, festiveNow.dayOfMonth, festiveNow.hour, festiveNow.minute) {
        if (activeFestivePhase == FestivePhase.NEW_YEAR_FIREWORKS) {
            val isPreview = festivePreviewOverride == FestivePhase.NEW_YEAR_FIREWORKS
            val isMidnight = festiveNow.monthValue == 1 && festiveNow.dayOfMonth == 1 && festiveNow.hour == 0 && festiveNow.minute <= 1
            val key = if (isPreview) "preview" else if (isMidnight) "midnight_${festiveNow.year}" else ""
            if (key.isNotEmpty() && midnightFinaleKey != key) {
                midnightFinaleKey = key
                fireworksState.triggerFinale()
            }
        }
    }
    val palette = remember(basePalette, isNewYearFireworks) {
        if (isNewYearFireworks) {
            basePalette.copy(
                background = androidx.compose.ui.graphics.Color(0xFF0A1429),
                heroCardSurface = androidx.compose.ui.graphics.Color(0xBA12203E),
                heroWeatherSurface = androidx.compose.ui.graphics.Color(0x9E1B3058),
                cardSurface = androidx.compose.ui.graphics.Color(0xB5101E38),
                pillSurface = androidx.compose.ui.graphics.Color(0xCC21355C),
                accent = androidx.compose.ui.graphics.Color(0xFFE9C46A),
                accentSoft = androidx.compose.ui.graphics.Color(0x33E9C46A),
                textPrimary = androidx.compose.ui.graphics.Color(0xFFF6F2E9),
                textSecondary = androidx.compose.ui.graphics.Color(0xFFBBC7DC),
                divider = androidx.compose.ui.graphics.Color(0x4DE9C46A),
                badgeBg = androidx.compose.ui.graphics.Color(0xFFE9C46A),
                badgeText = androidx.compose.ui.graphics.Color(0xFF0A1429)
            )
        } else {
            basePalette
        }
    }
    NewYearSystemBarsEffect(isDarkSky = isNewYearFireworks)
    val weekNum = remember(today) { today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) }
    val dayOfYear = remember(today) { today.dayOfYear }
    val totalDaysInYear = remember(today) { today.lengthOfYear() }
    val malGregorian = remember(today, isAppEnglish) {
        if (isAppEnglish) MalayalamCalendarHelper.formatGregorianEnglish(today)
        else MalayalamCalendarHelper.formatGregorianMalayalam(today)
    }
    val kollavarshamText = remember(today, isAppEnglish) {
        if (isAppEnglish) MalayalamCalendarHelper.getKollavarshamEnglishString(today)
        else MalayalamCalendarHelper.getKollavarshamString(today)
    }
    val upcomingHolidays = remember(today) { MalayalamCalendarHelper.getUpcomingHolidays(today) }

    val filteredWorldCities = remember(worldCities, currentCity) {
        worldCities.filterNot {
            it.name.equals(currentCity, ignoreCase = true)
        }
    }

    val snowState = remember { SnowfallState() }
    val isSnowSeason = (today.monthValue == 12 && today.dayOfMonth >= 20) || (today.monthValue == 1 && today.dayOfMonth <= 5)
    androidx.compose.runtime.CompositionLocalProvider(LocalLauncherPalette provides palette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { snowState.updateRoot(it) }
    
            .pointerInput(isNewYearFireworks) {
                if (!isNewYearFireworks) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                        val ch = ev.changes.firstOrNull()
                        if (ch != null && !ch.pressed && ch.previousPressed && !ch.isConsumed) {
                            fireworksState.launchAt(ch.position.x, ch.position.y)
                        }
                    }
                }
            }) {
        if (isNewYearFireworks) {
            NewYearFireworksOverlay(state = fireworksState, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isNewYearFireworks) androidx.compose.ui.graphics.Color.Transparent else palette.background)
                .pointerInput(Unit) {
                    var totalDx = 0f
                    var totalDy = 0f
                    detectDragGestures(
                        onDragStart = {
                            totalDx = 0f
                            totalDy = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            totalDx += dragAmount.x
                            totalDy += dragAmount.y
                        },
                        onDragEnd = {
                            if (totalDy < -90f || totalDx < -90f) {
                                onOpenDrawer()
                            } else if (totalDx > 90f) {
                                showQuickPanel = true
                            }
                        }
                    )
                }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        val slop = viewConfiguration.touchSlop * 4f
                        val secondDown = withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
                            awaitFirstDown(requireUnconsumed = true)
                        }
                        if (secondDown != null) {
                            val dx = secondDown.position.x - down.position.x
                            val dy = secondDown.position.y - down.position.y
                            if (dx * dx + dy * dy <= slop * slop) {
                                val secondUp = waitForUpOrCancellation()
                                if (secondUp != null) {
                                    secondUp.consume()
                                    showQuickSearch = true
                                }
                            }
                        }
                    }
                }
            }
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isDefaultHome) {
                        Surface(
                            onClick = onRequestSetDefaultHome,
                            shape = RoundedCornerShape(20.dp),
                            color = palette.accentSoft
                        ) {
                            Text(
                                text = "Set as Default Launcher",
                                color = palette.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    IconButton(
                        onClick = onOpenLauncherMenu,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Launcher Options",
                            tint = palette.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = palette.heroCardSurface,
                        modifier = Modifier.fillMaxWidth()
                        .onGloballyPositioned { snowState.updateCard(0, it, 28f) },
                border = if (isNewYearFireworks) androidx.compose.foundation.BorderStroke(0.8.dp, androidx.compose.ui.graphics.Color(0x52E9C46A)) else null
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = timeText,
                                        modifier = Modifier.clickable {
                                            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            try {
                                                context.startActivity(alarmIntent)
                                            } catch (_: Exception) {
                                                val clockPkgs = listOf(
                                                    "com.google.android.deskclock",
                                                    "com.sec.android.app.clockpackage",
                                                    "com.android.deskclock",
                                                    "com.oneplus.deskclock",
                                                    "com.coloros.alarmclock",
                                                    "com.miui.clock"
                                                )
                                                for (pkg in clockPkgs) {
                                                    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                                                    if (launch != null) {
                                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(launch)
                                                        break
                                                    }
                                                }
                                            }
                                        },
                                        fontSize = 54.sp,
                                        fontWeight = FontWeight.Light,
                                        color = palette.textPrimary,
                                        letterSpacing = (-1.5).sp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = currentCity,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .padding(bottom = 10.dp)
                                            .clickable { showCurrentCityDialog = true }
                                    )
                                }

                                Surface(
                                    onClick = {
                                        val weatherIntent = Intent(Intent.ACTION_MAIN).apply {
                                            addCategory(Intent.CATEGORY_APP_WEATHER)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        try {
                                            context.startActivity(weatherIntent)
                                        } catch (_: Exception) {
                                            try {
                                                val webWeather = Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://www.google.com/search?q=weather+${Uri.encode(currentCity)}")
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                context.startActivity(webWeather)
                                            } catch (_: Exception) {
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.heroWeatherSurface
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.WbSunny,
                                                contentDescription = "Weather",
                                                tint = palette.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = weather.tempC,
                                                fontSize = 19.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary
                                            )
                                        }
                                        Text(
                                            text = weather.condition,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                        Text(
                                            text = currentCity,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.pillSurface
                                ) {
                                    Text(
                                        text = "W$weekNum",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.pillSurface
                                ) {
                                    Text(
                                        text = "Day $dayOfYear/$totalDaysInYear",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = malGregorian,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = kollavarshamText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.accent
                            )
                        }
                    }
                    val isChristmasSeason = (today.monthValue == 12 && today.dayOfMonth >= 20) || (today.monthValue == 1 && today.dayOfMonth <= 5)
                    if (isChristmasSeason && !isNewYearFireworks) {
                        SantaHatCardCornerOverlay(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (-22).dp, y = (-17).dp)
                .onGloballyPositioned { snowState.updateHat(it) }
                        )
                    }
                    if (activeFestivePhase != FestivePhase.NONE) { // festivePillAttached
                        val showHatNow = isChristmasSeason && !isNewYearFireworks
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(start = if (showHatNow) 92.dp else 12.dp, end = 8.dp)
                                .offset(y = (-17).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FestiveWishPill(
                                phase = activeFestivePhase,
                                now = festiveNow,
                                targetYear = targetFestiveYear,
                                isPreview = festivePreviewOverride != null,
                modifier = Modifier.onGloballyPositioned { snowState.updatePill(it) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = { showCitySelector = true },
                    shape = RoundedCornerShape(24.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                        .onGloballyPositioned { snowState.updateCard(1, it, 24f) },
                border = if (isNewYearFireworks) androidx.compose.foundation.BorderStroke(0.8.dp, androidx.compose.ui.graphics.Color(0x52E9C46A)) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val displayCities = filteredWorldCities.take(4)
                        if (displayCities.isEmpty()) {
                            Text(
                                text = if (isAppEnglish) "Add other cities" else "മറ്റ് നഗരങ്ങൾ ചേർക്കുക",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                displayCities.chunked(2).forEach { rowCities ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowCities.forEach { city ->
                                            val cityZdt = remember(now, city.zoneId) {
                                                try {
                                                    now.withZoneSameInstant(ZoneId.of(city.zoneId))
                                                } catch (_: Exception) {
                                                    now
                                                }
                                            }
                                            val isDay = cityZdt.hour in 6..18
                                            val cityTime = cityZdt.format(
                                                DateTimeFormatter.ofPattern("hh:mma", Locale.ENGLISH)
                                            ).lowercase(Locale.ENGLISH)

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isDay) palette.accent else palette.textSecondary)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = city.name,
                                                        fontSize = 11.sp,
                                                        color = palette.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = cityTime,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                        if (rowCities.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = if (isAppEnglish) "+ Cities" else "+ നഗരങ്ങൾ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.cardSurface,
                    modifier = Modifier.fillMaxWidth()
                        .onGloballyPositioned { snowState.updateCard(2, it, 24f) },
                border = if (isNewYearFireworks) androidx.compose.foundation.BorderStroke(0.8.dp, androidx.compose.ui.graphics.Color(0x52E9C46A)) else null
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        upcomingHolidays.forEach { entry ->
                            val holiday = entry.item
                            val daysLeft = entry.daysLeft
                            val dateBadge = LocalDate.of(today.year, holiday.month, holiday.day)
                                .format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
                            val countdown = when (daysLeft) {
                                0L -> "Today"
                                1L -> "Tomorrow"
                                else -> "in $daysLeft days"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedHoliday = entry }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = holiday.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "$dateBadge · $countdown",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    holiday.flags.forEach { flag ->
                                        Text(text = flag, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                val leftSlots = resolvedShortcuts.take(3)
                val rightSlots = resolvedShortcuts.drop(3).take(3)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        leftSlots.forEach { item ->
                            val unread = item.packageName?.let { pkg ->
                                unreadBadges.firstOrNull { it.packageName == pkg }?.count ?: 0
                            } ?: 0
                            ShortcutItemView(
                                item = item,
                                iconOnLeft = false,
                                unreadCount = unread,
                                onClick = {
                                    val launch = item.packageName?.let {
                                        context.packageManager.getLaunchIntentForPackage(it)
                                    }
                                    if (launch != null) {
                                        item.packageName?.let { repository.recordRecentApp(it) }
                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(launch)
                                    } else {
                                        editingShortcut = item
                                    }
                                },
                                onLongClick = { editingShortcut = item }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(palette.divider)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        rightSlots.forEach { item ->
                            val unread = item.packageName?.let { pkg ->
                                unreadBadges.firstOrNull { it.packageName == pkg }?.count ?: 0
                            } ?: 0
                            ShortcutItemView(
                                item = item,
                                iconOnLeft = true,
                                unreadCount = unread,
                                onClick = {
                                    val launch = item.packageName?.let {
                                        context.packageManager.getLaunchIntentForPackage(it)
                                    }
                                    if (launch != null) {
                                        item.packageName?.let { repository.recordRecentApp(it) }
                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(launch)
                                    } else {
                                        editingShortcut = item
                                    }
                                },
                                onLongClick = { editingShortcut = item }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDrawer() }
                        .padding(bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = "Open All Apps",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            QuickEdgePanelOverlay(
                repository = repository,
                installedApps = installedApps,
                isOpen = showQuickPanel,
                onOpen = { showQuickPanel = true },
                onClose = { showQuickPanel = false },
                onOpenAllApps = {
                    showQuickPanel = false
                    onOpenDrawer()
                },
                onOpenSearch = { showQuickPanel = false; showQuickSearch = true },
                isAppEnglish = isAppEnglish
            )
        }
        if (isSnowSeason && !showQuickPanel && !isNewYearFireworks) {
            SnowfallOverlay(
                state = snowState,
            hasSantaHat = isSnowSeason && !isNewYearFireworks,
                modifier = Modifier.fillMaxSize(),
            hasPill = activeFestivePhase != FestivePhase.NONE && !isNewYearFireworks
            )
        }
    }
    }
    if (showQuickSearch) {
        QuickSearchOverlay(
            isAppEnglish = isAppEnglish,
            onDismiss = { showQuickSearch = false }
        )
    }

    selectedHoliday?.let { entry ->
        val holiday = entry.item
        val daysLeft = entry.daysLeft
        AlertDialog(
            onDismissRequest = { selectedHoliday = null },
            containerColor = palette.cardSurface,
            title = {
                Column {
                    Text(
                        text = if (isAppEnglish) holiday.title else "${holiday.title} ·${holiday.malayalamTitle}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isAppEnglish) (when (daysLeft) { 0L -> "Today"; 1L -> "Tomorrow"; else -> "in $daysLeft days" }) else (if (daysLeft == 0L) "ഇന്ന് (Today)" else "$daysLeft ദിവസങ്ങൾക്കുള്ളിൽ"),
                        fontSize = 12.sp,
                        color = palette.accent,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = if (isAppEnglish) MalayalamCalendarHelper.getHolidayEnglishDescription(holiday.id, holiday.description) else holiday.description,
                            fontSize = 13.sp,
                            color = palette.textPrimary,
                            lineHeight = 19.sp
                        )
                    }
                    item {
                        HorizontalDivider(color = palette.divider)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAppEnglish) "Celebrating countries & cities:" else "ആഘോഷിക്കുന്ന രാജ്യങ്ങളും നഗരങ്ങളും:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent
                        )
                    }
                    items(holiday.celebratingPlaces) { place ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.background
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(
                                    text = "${place.flag} ${if (isAppEnglish) MalayalamCalendarHelper.cleanCountryNameEnglish(place.countryName) else place.countryName}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = place.cities,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedHoliday = null }) {
                    Text("Close", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
    editingShortcut?.let { item ->
        var appSearchQuery by remember { mutableStateOf("") }
        val filteredApps = remember(installedApps, appSearchQuery) {
            if (appSearchQuery.isBlank()) installedApps
            else {
                val q = appSearchQuery.trim().lowercase(Locale.ROOT)
                installedApps.filter {
                    it.label.lowercase(Locale.ROOT).contains(q) || it.malayalamLabel.contains(q)
                }
            }
        }
        AlertDialog(
            onDismissRequest = { editingShortcut = null },
            containerColor = palette.cardSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select App for Shortcut", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    OutlinedTextField(
                        value = appSearchQuery,
                        onValueChange = { appSearchQuery = it },
                        singleLine = true,
                        placeholder = { Text("Search app...", fontSize = 13.sp, color = palette.textSecondary) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search", tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (appSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { appSearchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(320.dp)) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    repository.saveShortcutPackage(shortcutMode, item.slot.id, app.packageName)
                                    shortcutRefreshTick++
                                    editingShortcut = null
                                }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (isAppEnglish) app.label else "${app.label} (${app.malayalamLabel})", fontSize = 14.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            dismissButton = {
                if (item.slot.assignedPackage != null) {
                    TextButton(onClick = {
                        repository.clearShortcutPackage(shortcutMode, item.slot.id)
                        shortcutRefreshTick++
                        editingShortcut = null
                    }) { Text("Reset", color = palette.textSecondary) }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingShortcut = null }) {
                    Text("Close", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showCitySelector) {
        var citySearch by remember { mutableStateOf("") }
        var limitNotice by remember { mutableStateOf<String?>(null) }
        val activeSelected = remember(worldCities, currentCity) {
            worldCities.filterNot { it.name.equals(currentCity, ignoreCase = true) }
        }
        val matchingCities = remember(citySearch) {
            if (citySearch.isBlank()) repository.allAvailableCities
            else repository.allAvailableCities.filter {
                it.name.contains(citySearch, ignoreCase = true) || it.zoneId.contains(citySearch, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showCitySelector = false },
            containerColor = palette.cardSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAppEnglish) "World Clock Cities (${activeSelected.size}/4)" else "ലോക സമയ നഗരങ്ങൾ (${activeSelected.size}/4)", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    OutlinedTextField(
                        value = citySearch,
                        onValueChange = { citySearch = it },
                        singleLine = true,
                        placeholder = { Text(if (isAppEnglish) "Search city..." else "നഗരം തിരയുക...", fontSize = 13.sp) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activeSelected.isNotEmpty()) {
                        activeSelected.chunked(2).forEach { chipRow ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                chipRow.forEach { c ->
                                    InputChip(
                                        selected = true,
                                        onClick = {
                                            val updated = worldCities.filterNot { it.id == c.id }
                                            worldCities = updated
                                            repository.saveWorldClockCities(updated)
                                            limitNotice = null
                                        },
                                        label = { Text("${c.name} ×", fontSize = 12.sp) }
                                    )
                                }
                            }
                        }
                    }
                    limitNotice?.let { msg ->
                        Surface(shape = RoundedCornerShape(12.dp), color = palette.heroCardSurface) {
                            Text(msg, fontSize = 12.sp, color = palette.textPrimary, lineHeight = 17.sp, modifier = Modifier.padding(10.dp))
                        }
                    }
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(matchingCities) { city ->
                            val isCurrent = city.name.equals(currentCity, ignoreCase = true)
                            val already = activeSelected.any { it.id == city.id }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isCurrent || already) return@clickable
                                        if (activeSelected.size >= 4) {
                                            limitNotice = if (isAppEnglish) "You can add up to 4 cities. Remove one above to add another." else "പരമാവധി 4 നഗരങ്ങൾ മാത്രമേ ചേർക്കാൻ കഴിയൂ. പുതിയൊരെണ്ണം ചേർക്കാൻ മുകളിലുള്ളതിൽ ഒരെണ്ണം ഒഴിവാക്കുക."
                                        } else {
                                            val updated = activeSelected + city
                                            worldCities = updated
                                            repository.saveWorldClockCities(updated)
                                            limitNotice = null
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city.name, color = palette.textPrimary, fontSize = 14.sp)
                                Text(
                                    text = when { isCurrent -> "Current City"; already -> "Added ✓"; else -> if (isAppEnglish) "+ Add" else "+ ചേർക്കുക" },
                                    color = if (isCurrent) palette.textSecondary else palette.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCitySelector = false }) {
                    Text("Done", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
    if (showCurrentCityDialog) {
        var customCityInput by remember { mutableStateOf(currentCity) }
        AlertDialog(
            onDismissRequest = { showCurrentCityDialog = false },
            containerColor = palette.cardSurface,
            title = { Text(if (isAppEnglish) "Current City" else "നിലവിലെ നഗരം (Current City)", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = customCityInput, onValueChange = { customCityInput = it }, singleLine = true, label = { Text("City Name") }, modifier = Modifier.fillMaxWidth())
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(repository.allAvailableCities.filter { val q = customCityInput.trim(); q.isBlank() || q.equals(currentCity, ignoreCase = true) || it.name.contains(q, ignoreCase = true) || it.zoneId.contains(q, ignoreCase = true) }) { c ->
                            Text(c.name, color = palette.textPrimary, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().clickable { customCityInput = c.name }.padding(vertical = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (customCityInput.isNotBlank()) {
                        repository.setCurrentCity(customCityInput)
                        currentCity = customCityInput.trim()
                    }
                    showCurrentCityDialog = false
                }) { Text("Save", color = palette.accent, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showCurrentCityDialog = false }) { Text("Cancel", color = palette.textSecondary) } }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutItemView(
    item: ResolvedShortcut,
    iconOnLeft: Boolean,
    unreadCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val textColor = if (item.isAddSlot) palette.textSecondary else palette.textPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        if (iconOnLeft) {
            ShortcutIconWithBadge(item = item, unreadCount = unreadCount)
            Spacer(modifier = Modifier.width(10.dp))
            Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Start)
        } else {
            Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = textColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End)
            Spacer(modifier = Modifier.width(10.dp))
            ShortcutIconWithBadge(item = item, unreadCount = unreadCount)
        }
    }
}

@Composable
private fun ShortcutIconWithBadge(item: ResolvedShortcut, unreadCount: Int) {
    val palette = LocalLauncherPalette.current
    val accentColor = palette.accent
    val accentArgb = accentColor.toArgb()

    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
        when (item.iconKey) {
            "phone" -> Icon(Icons.Outlined.Call, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "messages" -> Icon(Icons.Rounded.Chat, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "browser" -> Icon(Icons.Outlined.Language, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "camera" -> Icon(Icons.Outlined.PhotoCamera, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "gmail" -> Icon(Icons.Outlined.Email, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "payment" -> Icon(Icons.Outlined.AccountBalanceWallet, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "shopping", "food" -> Icon(Icons.Outlined.ShoppingCart, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "calendar" -> Icon(Icons.Outlined.DateRange, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "maps" -> Icon(Icons.Outlined.LocationOn, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "youtube" -> Icon(Icons.Outlined.PlayArrow, null, tint = accentColor, modifier = Modifier.size(24.dp))
            "settings" -> Icon(Icons.Outlined.Settings, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "notepad" -> Icon(Icons.Outlined.Edit, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "add" -> Icon(Icons.Outlined.AddCircleOutline, null, tint = accentColor, modifier = Modifier.size(23.dp))
            "clock", "calculator", "bank", "gallery", "files", "music", "whatsapp", "whatsapp_business", "instagram", "facebook" -> {
                CategoryVectorCanvas(key = item.iconKey, color = accentColor)
            }
            else -> {
                val tintedBmp = remember(item.packageName, accentArgb) {
                    item.appIcon?.let {
                        try {
                            tintDrawableToThemeColor(it, accentArgb).asImageBitmap()
                        } catch (_: Exception) { null }
                    }
                }
                if (tintedBmp != null) {
                    Image(
                        bitmap = tintedBmp,
                        contentDescription = item.title,
                        modifier = Modifier.size(23.dp)
                    )
                } else {
                    Icon(Icons.Outlined.Star, null, tint = accentColor, modifier = Modifier.size(23.dp))
                }
            }
        }

        if (unreadCount > 0) {
            Box(
                modifier = Modifier.align(Alignment.TopEnd).defaultMinSize(minWidth = 16.dp, minHeight = 16.dp).clip(CircleShape).background(palette.badgeBg).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (unreadCount > 99) "99+" else unreadCount.toString(), color = palette.badgeText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
@Composable
private fun CategoryVectorCanvas(key: String, color: androidx.compose.ui.graphics.Color) {
    androidx.compose.foundation.Canvas(modifier = Modifier.size(23.dp)) {
        val w = size.width
        val h = size.height
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.8.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )
        when (key) {
            "clock" -> {
                drawCircle(color = color, radius = w * 0.42f, style = stroke)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f), androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.26f), stroke.width, stroke.cap)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f), androidx.compose.ui.geometry.Offset(w * 0.68f, h * 0.58f), stroke.width, stroke.cap)
            }
            "calculator" -> {
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.12f), androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.76f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), stroke)
                drawRect(color, androidx.compose.ui.geometry.Offset(w * 0.3f, h * 0.23f), androidx.compose.ui.geometry.Size(w * 0.4f, h * 0.14f))
                listOf(0.37f to 0.52f, 0.63f to 0.52f, 0.37f to 0.71f, 0.63f to 0.71f).forEach { (dx, dy) ->
                    drawCircle(color, radius = 1.5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * dx, h * dy))
                }
            }
            "bank" -> {
                val roof = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.5f, h * 0.14f); lineTo(w * 0.86f, h * 0.36f); lineTo(w * 0.14f, h * 0.36f); close()
                }
                drawPath(roof, color = color, style = stroke)
                listOf(0.28f, 0.5f, 0.72f).forEach { px ->
                    drawLine(color, androidx.compose.ui.geometry.Offset(w * px, h * 0.38f), androidx.compose.ui.geometry.Offset(w * px, h * 0.74f), stroke.width, stroke.cap)
                }
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.78f), androidx.compose.ui.geometry.Offset(w * 0.86f, h * 0.78f), stroke.width, stroke.cap)
            }
            "gallery" -> {
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * 0.14f, h * 0.18f), androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.64f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), stroke)
                drawCircle(color, radius = 1.8.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.36f))
                val hill = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.22f, h * 0.72f); lineTo(w * 0.48f, h * 0.48f); lineTo(w * 0.64f, h * 0.62f); lineTo(w * 0.78f, h * 0.52f)
                }
                drawPath(hill, color = color, style = stroke)
            }
            "files" -> {
                val folder = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.14f, h * 0.24f); lineTo(w * 0.42f, h * 0.24f); lineTo(w * 0.5f, h * 0.34f)
                    lineTo(w * 0.86f, h * 0.34f); lineTo(w * 0.86f, h * 0.78f); lineTo(w * 0.14f, h * 0.78f); close()
                }
                drawPath(folder, color = color, style = stroke)
            }
            "music" -> {
                drawCircle(color, radius = 3.2.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.72f), style = stroke)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.49f, h * 0.72f), androidx.compose.ui.geometry.Offset(w * 0.49f, h * 0.22f), stroke.width, stroke.cap)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.49f, h * 0.22f), androidx.compose.ui.geometry.Offset(w * 0.74f, h * 0.3f), stroke.width, stroke.cap)
            }
            "whatsapp" -> {
                val bubble = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.22f, h * 0.74f)
                    lineTo(w * 0.14f, h * 0.86f)
                    lineTo(w * 0.28f, h * 0.81f)
                    arcTo(androidx.compose.ui.geometry.Rect(w * 0.12f, h * 0.12f, w * 0.88f, h * 0.88f), 125f, 325f, false)
                    close()
                }
                drawPath(bubble, color = color, style = stroke)
                val handset = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.37f, h * 0.34f)
                    cubicTo(w * 0.33f, h * 0.44f, w * 0.42f, h * 0.62f, w * 0.64f, h * 0.65f)
                    lineTo(w * 0.67f, h * 0.59f)
                    lineTo(w * 0.59f, h * 0.55f)
                    lineTo(w * 0.55f, h * 0.58f)
                    cubicTo(w * 0.48f, h * 0.55f, w * 0.43f, h * 0.49f, w * 0.41f, h * 0.43f)
                    lineTo(w * 0.45f, h * 0.39f)
                    lineTo(w * 0.41f, h * 0.32f)
                    close()
                }
                drawPath(handset, color = color)
            }
            "whatsapp_business" -> {
                val bubble = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.22f, h * 0.74f)
                    lineTo(w * 0.14f, h * 0.86f)
                    lineTo(w * 0.28f, h * 0.81f)
                    arcTo(androidx.compose.ui.geometry.Rect(w * 0.12f, h * 0.12f, w * 0.88f, h * 0.88f), 125f, 325f, false)
                    close()
                }
                drawPath(bubble, color = color, style = stroke)
                val bPath = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.41f, h * 0.33f)
                    lineTo(w * 0.41f, h * 0.67f)
                    lineTo(w * 0.55f, h * 0.67f)
                    cubicTo(w * 0.64f, h * 0.67f, w * 0.64f, h * 0.50f, w * 0.54f, h * 0.50f)
                    lineTo(w * 0.41f, h * 0.50f)
                    moveTo(w * 0.54f, h * 0.50f)
                    cubicTo(w * 0.63f, h * 0.50f, w * 0.63f, h * 0.33f, w * 0.54f, h * 0.33f)
                    lineTo(w * 0.41f, h * 0.33f)
                }
                drawPath(bPath, color = color, style = stroke)
            }
            "instagram" -> {
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.16f), androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.68f), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()), stroke)
                drawCircle(color, radius = w * 0.17f, style = stroke)
                drawCircle(color, radius = 1.4.dp.toPx(), center = androidx.compose.ui.geometry.Offset(w * 0.7f, h * 0.3f))
            }
            "facebook" -> {
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(w * 0.16f, h * 0.16f), androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.68f), androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()), stroke)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.55f, h * 0.82f), androidx.compose.ui.geometry.Offset(w * 0.55f, h * 0.36f), stroke.width, stroke.cap)
                drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.42f, h * 0.52f), androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.52f), stroke.width, stroke.cap)
            }
        }
    }
}

private fun renderAdaptiveLayerCropped(layer: android.graphics.drawable.Drawable, size: Int): android.graphics.Bitmap {
    val full = (size * 1.42f).toInt()
    val raw = android.graphics.Bitmap.createBitmap(full, full, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(raw)
    layer.setBounds(0, 0, full, full)
    layer.draw(c)
    val inset = (full - size) / 2
    return android.graphics.Bitmap.createBitmap(raw, inset, inset, size, size)
}

private fun tintDrawableToThemeColor(drawable: android.graphics.drawable.Drawable, accentArgb: Int): android.graphics.Bitmap {
    val size = 72
    val accentR = (accentArgb shr 16) and 0xFF
    val accentG = (accentArgb shr 8) and 0xFF
    val accentB = accentArgb and 0xFF

    var sourceBmp: android.graphics.Bitmap? = null
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && drawable is android.graphics.drawable.AdaptiveIconDrawable) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            drawable.monochrome?.let { sourceBmp = renderAdaptiveLayerCropped(it, size) }
        }
        if (sourceBmp == null && drawable.foreground != null) {
            sourceBmp = renderAdaptiveLayerCropped(drawable.foreground, size)
        }
    }

    val bmp = sourceBmp ?: drawable.toBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val pixels = IntArray(size * size)
    bmp.getPixels(pixels, 0, size, 0, 0, size, size)

    val ringCoords = listOf(12, 16, 55, 59)
    var ringLumSum = 0f
    var ringOpaque = 0
    for (y in ringCoords) {
        for (x in ringCoords) {
            val px = pixels[y * size + x]
            val a = (px ushr 24) and 0xFF
            if (a > 200) {
                ringOpaque++
                ringLumSum += (0.299f * ((px shr 16) and 0xFF) + 0.587f * ((px shr 8) and 0xFF) + 0.114f * (px and 0xFF)) / 255f
            }
        }
    }

    val hasInnerFill = ringOpaque >= 12
    val fillLum = if (ringOpaque > 0) ringLumSum / ringOpaque else 0.5f

    for (i in pixels.indices) {
        val px = pixels[i]
        val a = (px ushr 24) and 0xFF
        if (a < 24) {
            pixels[i] = 0
            continue
        }
        val lum = (0.299f * ((px shr 16) and 0xFF) + 0.587f * ((px shr 8) and 0xFF) + 0.114f * (px and 0xFF)) / 255f
        val outA = if (hasInnerFill) {
            val diff = kotlin.math.abs(lum - fillLum)
            if (diff > 0.15f) ((diff * 2.8f).coerceIn(0f, 1f) * a).toInt() else 0
        } else {
            a
        }
        pixels[i] = if (outA > 20) (outA shl 24) or (accentR shl 16) or (accentG shl 8) or accentB else 0
    }
    bmp.setPixels(pixels, 0, size, 0, 0, size, size)
    return bmp
}
@Composable
private fun SantaHatCardCornerOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "santaHatV3")

    // Non-harmonic layered breeze motion so the hat feels organically alive
    val primarySway by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2200,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hatPrimarySway"
    )
    val tipLag by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1580,
                easing = androidx.compose.animation.core.CubicBezierEasing(0.38f, 0f, 0.22f, 1f)
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hatTipLag"
    )
    val pomFlutter by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1180,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hatPomFlutter"
    )
    val gustWave by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 4100,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hatGustWave"
    )

    val softPaint = remember {
        androidx.compose.ui.graphics.Paint().apply {
            isAntiAlias = true
        }
    }

    androidx.compose.foundation.Canvas(
        modifier = modifier.size(width = 132.dp, height = 114.dp)
    ) {
        val w = size.width
        val h = size.height
        val d = density
        val canvas = drawContext.canvas

        val gustBoost = 0.78f + gustWave * 0.42f
        val sCrownPx = (primarySway * 2.9f + gustWave * 0.9f) * d
        val sMidPx = (primarySway * 4.4f + tipLag * 2.4f) * gustBoost * d
        val sTipPx = (primarySway * 4.9f + tipLag * 3.8f) * gustBoost * d
        val pomLagPx = (tipLag * 2.6f + pomFlutter * 1.6f) * d
        val pomArcLiftPx = -kotlin.math.abs(sTipPx + pomLagPx) * 0.16f + (pomFlutter * 1.1f - 0.6f * gustWave) * d
        val pomTiltRad = ((primarySway * 8f + tipLag * 7f + pomFlutter * 4f) * java.lang.Math.PI / 180.0).toFloat()

        fun pt(fx: Float, fy: Float) =
            androidx.compose.ui.geometry.Offset(w * fx, h * fy)

        fun blurFillPath(path: androidx.compose.ui.graphics.Path, argb: Int, blurDp: Float) {
            val fw = softPaint.asFrameworkPaint()
            fw.style = android.graphics.Paint.Style.FILL
            fw.color = argb
            fw.maskFilter = android.graphics.BlurMaskFilter(
                (blurDp * d).coerceAtLeast(0.5f),
                android.graphics.BlurMaskFilter.Blur.NORMAL
            )
            canvas.drawPath(path, softPaint)
            fw.maskFilter = null
        }

        fun blurStrokePath(
            path: androidx.compose.ui.graphics.Path,
            argb: Int,
            strokeDp: Float,
            blurDp: Float
        ) {
            val fw = softPaint.asFrameworkPaint()
            fw.style = android.graphics.Paint.Style.STROKE
            fw.strokeWidth = strokeDp * d
            fw.strokeCap = android.graphics.Paint.Cap.ROUND
            fw.strokeJoin = android.graphics.Paint.Join.ROUND
            fw.color = argb
            fw.maskFilter = android.graphics.BlurMaskFilter(
                (blurDp * d).coerceAtLeast(0.5f),
                android.graphics.BlurMaskFilter.Blur.NORMAL
            )
            canvas.drawPath(path, softPaint)
            fw.maskFilter = null
        }

        fun blurCircle(cx: Float, cy: Float, radiusDp: Float, argb: Int, blurDp: Float) {
            val fw = softPaint.asFrameworkPaint()
            fw.style = android.graphics.Paint.Style.FILL
            fw.color = argb
            fw.maskFilter = android.graphics.BlurMaskFilter(
                (blurDp * d).coerceAtLeast(0.5f),
                android.graphics.BlurMaskFilter.Blur.NORMAL
            )
            canvas.drawCircle(
                androidx.compose.ui.geometry.Offset(cx, cy),
                radiusDp * d,
                softPaint
            )
            fw.maskFilter = null
        }

        // Brim stays firmly anchored over the card corner and upper-left edge of digit 4
        fun brimPt(t: Float): androidx.compose.ui.geometry.Offset {
            val u = 1f - t
            val fx = u * u * 0.24f + 2f * u * t * 0.52f + t * t * 0.85f
            val fy = u * u * 0.50f + 2f * u * t * 0.34f + t * t * 0.21f
            return androidx.compose.ui.geometry.Offset(w * fx, h * fy)
        }

        fun brimNormal(t: Float): androidx.compose.ui.geometry.Offset {
            val tx = (2f * (1f - t) * (0.52f - 0.24f) + 2f * t * (0.85f - 0.52f)) * w
            val ty = (2f * (1f - t) * (0.34f - 0.50f) + 2f * t * (0.21f - 0.34f)) * h
            val len = java.lang.Math.hypot(tx.toDouble(), ty.toDouble()).toFloat().coerceAtLeast(1f)
            return androidx.compose.ui.geometry.Offset(-ty / len, tx / len)
        }

        val brimHalfH = 10.2f * d
        val tipBaseX = w * 0.19f + sTipPx
        val tipBaseY = h * 0.65f + pomArcLiftPx * 0.85f
        val pomC = androidx.compose.ui.geometry.Offset(
            tipBaseX + pomLagPx * 0.45f,
            tipBaseY + 7.4f * d
        )
        val pomR = 10.6f * d

        // 1. Two-layer contact & diffused cast shadows tracking swaying cloth
        val brimShadow = androidx.compose.ui.graphics.Path().apply {
            val steps = 16
            val p0 = brimPt(0f)
            val n0 = brimNormal(0f)
            moveTo(p0.x + n0.x * (brimHalfH * 0.15f) + 1.8f * d, p0.y + n0.y * (brimHalfH * 0.15f) + 3.2f * d)
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val p = brimPt(t)
                val n = brimNormal(t)
                lineTo(p.x + n.x * (brimHalfH * 0.15f) + 1.8f * d, p.y + n.y * (brimHalfH * 0.15f) + 3.2f * d)
            }
            for (i in steps downTo 0) {
                val t = i.toFloat() / steps
                val p = brimPt(t)
                val n = brimNormal(t)
                lineTo(p.x + n.x * (brimHalfH * 1.18f) + 2.4f * d, p.y + n.y * (brimHalfH * 1.18f) + 6.4f * d)
            }
            close()
        }
        blurFillPath(brimShadow, android.graphics.Color.argb(68, 12, 26, 46), 6.2f)
        blurFillPath(brimShadow, android.graphics.Color.argb(46, 10, 22, 40), 2.4f)

        val shDx = 2.6f * d + kotlin.math.abs(sTipPx) * 0.16f
        val shDy = 5.2f * d + kotlin.math.abs(sTipPx) * 0.14f
        val tailShadow = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.44f + sCrownPx + shDx, h * 0.09f + shDy)
            cubicTo(
                w * 0.21f + sMidPx * 0.7f + shDx, h * 0.10f + shDy,
                w * 0.10f + sMidPx + shDx, h * 0.30f + shDy,
                tipBaseX - 3.8f * d + shDx, tipBaseY + shDy
            )
            lineTo(tipBaseX + 4.4f * d + shDx, tipBaseY + shDy)
            cubicTo(
                w * 0.21f + sMidPx * 0.85f + shDx, h * 0.38f + shDy,
                w * 0.29f + sCrownPx * 0.6f + shDx, h * 0.25f + shDy,
                w * 0.45f + sCrownPx * 0.55f + shDx, h * 0.21f + shDy
            )
            close()
        }
        blurFillPath(tailShadow, android.graphics.Color.argb(56, 12, 26, 46), 5.0f)
        blurCircle(
            pomC.x + shDx * 1.1f,
            pomC.y + shDy * 1.05f,
            11.4f + kotlin.math.abs(pomLagPx / d) * 0.25f,
            android.graphics.Color.argb(60, 12, 26, 46),
            5.6f
        )

        // 2. Deep concave inner pocket fold behind the flopped crown
        val backFold = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.19f, h * 0.48f)
            cubicTo(w * 0.20f + sCrownPx * 0.35f, h * 0.19f, w * 0.38f + sCrownPx * 0.85f, h * 0.07f, w * 0.56f + sCrownPx * 0.7f, h * 0.09f)
            lineTo(w * 0.34f + sCrownPx * 0.35f, h * 0.37f)
            close()
        }
        drawPath(
            path = backFold,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color(0xFF3A0206),
                    androidx.compose.ui.graphics.Color(0xFF6B0710),
                    androidx.compose.ui.graphics.Color(0xFF470308)
                ),
                start = pt(0.24f, 0.16f),
                end = pt(0.45f, 0.38f)
            )
        )

        // 3. Main slumped crimson velvet dome with dynamic light sheen
        val crownPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.21f, h * 0.48f)
            cubicTo(
                w * 0.23f + sCrownPx * 0.45f, h * 0.15f,
                w * 0.46f + sCrownPx, h * 0.04f,
                w * 0.72f + sCrownPx * 0.55f, h * 0.10f
            )
            cubicTo(
                w * 0.80f + sCrownPx * 0.25f, h * 0.12f,
                w * 0.84f, h * 0.16f,
                w * 0.85f, h * 0.20f
            )
            lineTo(w * 0.22f, h * 0.50f)
            close()
        }
        drawPath(
            path = crownPath,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color(0xFFFF4D48),
                    androidx.compose.ui.graphics.Color(0xFFDB2127),
                    androidx.compose.ui.graphics.Color(0xFFA70F18),
                    androidx.compose.ui.graphics.Color(0xFF5D050C)
                ),
                start = androidx.compose.ui.geometry.Offset(w * 0.34f + sCrownPx * 1.1f, h * 0.06f),
                end = pt(0.79f, 0.34f)
            )
        )

        // Grazing velvet rim light & shifting highlight sheen
        val sheenShift = sCrownPx * 0.75f
        val sheenPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.28f + sheenShift * 0.5f, h * 0.30f)
            cubicTo(
                w * 0.37f + sheenShift, h * 0.11f,
                w * 0.55f + sheenShift * 0.8f, h * 0.08f,
                w * 0.71f + sheenShift * 0.4f, h * 0.13f
            )
        }
        blurStrokePath(sheenPath, android.graphics.Color.argb(104, 255, 138, 128), 7.2f, 4.8f)
        blurStrokePath(sheenPath, android.graphics.Color.argb(72, 255, 214, 206), 2.4f, 2.2f)

        // Gather folds & soft cloth creases converging toward brim
        val fold1 = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.31f + sCrownPx * 0.5f, h * 0.18f)
            cubicTo(w * 0.42f + sCrownPx * 0.55f, h * 0.22f, w * 0.54f + sCrownPx * 0.35f, h * 0.23f, w * 0.65f, h * 0.27f)
        }
        blurStrokePath(fold1, android.graphics.Color.argb(138, 52, 2, 7), 3.6f, 2.5f)

        val ridge1 = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.33f + sCrownPx * 0.5f, h * 0.23f)
            cubicTo(w * 0.44f + sCrownPx * 0.5f, h * 0.26f, w * 0.56f + sCrownPx * 0.3f, h * 0.26f, w * 0.67f, h * 0.29f)
        }
        blurStrokePath(ridge1, android.graphics.Color.argb(80, 255, 122, 112), 2.9f, 2.2f)

        val fold2 = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.46f + sCrownPx * 0.6f, h * 0.12f)
            cubicTo(w * 0.58f + sCrownPx * 0.4f, h * 0.16f, w * 0.68f + sCrownPx * 0.2f, h * 0.18f, w * 0.78f, h * 0.21f)
        }
        blurStrokePath(fold2, android.graphics.Color.argb(114, 58, 3, 8), 3.0f, 2.3f)

        // Subtle vertical gather pleats right above fur cuff
        for (i in 0..4) {
            val f = 0.24f + i * 0.13f
            val px = w * f
            val py = h * (0.44f - i * 0.055f)
            val pleat = androidx.compose.ui.graphics.Path().apply {
                moveTo(px + sCrownPx * 0.15f, py - 9.5f * d)
                lineTo(px, py)
            }
            blurStrokePath(pleat, android.graphics.Color.argb(82, 54, 3, 8), 2.0f, 1.8f)
        }

        // Subtle curved velvet nap texture strokes
        for (i in 0..30) {
            val f = i / 30f
            val sx = w * (0.26f + f * 0.52f) + sCrownPx * 0.25f
            val sy = h * (0.37f - f * 0.21f)
            val swayWave = java.lang.Math.sin((i * 1.9 + gustWave * 1.2)).toFloat() * 1.4f * d
            drawLine(
                color = if (i % 2 == 0) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.048f)
                else androidx.compose.ui.graphics.Color(0xFF330004).copy(alpha = 0.06f),
                start = androidx.compose.ui.geometry.Offset(sx, sy),
                end = androidx.compose.ui.geometry.Offset(sx + 6.5f * d + swayWave, sy - 7.5f * d),
                strokeWidth = 0.65f * d
            )
        }

        // 4. Drooping plush velvet tail swaying with secondary lag
        val tailPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.45f + sCrownPx, h * 0.08f)
            cubicTo(
                w * 0.21f + sMidPx * 0.72f, h * 0.09f,
                w * 0.09f + sMidPx, h * 0.30f,
                tipBaseX - 3.8f * d, tipBaseY
            )
            lineTo(tipBaseX + 4.4f * d, tipBaseY)
            cubicTo(
                w * 0.21f + sMidPx * 0.85f, h * 0.38f,
                w * 0.28f + sCrownPx * 0.6f, h * 0.24f,
                w * 0.44f + sCrownPx * 0.55f, h * 0.20f
            )
            close()
        }
        drawPath(
            path = tailPath,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color(0xFFF6433E),
                    androidx.compose.ui.graphics.Color(0xFFCC1B23),
                    androidx.compose.ui.graphics.Color(0xFF7D0912),
                    androidx.compose.ui.graphics.Color(0xFF430207)
                ),
                start = androidx.compose.ui.geometry.Offset(w * 0.14f + sMidPx, h * 0.16f),
                end = androidx.compose.ui.geometry.Offset(tipBaseX + 5f * d, tipBaseY - 2f * d)
            )
        )

        val tailHighlight = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.35f + sCrownPx * 0.8f, h * 0.12f)
            cubicTo(
                w * 0.18f + sMidPx * 0.8f, h * 0.19f,
                w * 0.13f + sMidPx * 0.95f, h * 0.39f,
                tipBaseX - 1.6f * d, tipBaseY - 4f * d
            )
        }
        blurStrokePath(tailHighlight, android.graphics.Color.argb(98, 255, 148, 138), 3.6f, 2.3f)

        val tailCrease = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.40f + sCrownPx * 0.65f, h * 0.13f)
            cubicTo(
                w * 0.27f + sMidPx * 0.55f, h * 0.21f,
                w * 0.22f + sMidPx * 0.72f, h * 0.33f,
                tipBaseX + 2.2f * d, tipBaseY - 8f * d
            )
        }
        blurStrokePath(tailCrease, android.graphics.Color.argb(122, 48, 2, 7), 3.2f, 2.3f)

        // Subtle delicate frost specks resting on velvet crest
        val frostSpecs = listOf(
            Triple(0.37f, 0.13f, 1.15f),
            Triple(0.51f, 0.09f, 1.35f),
            Triple(0.61f, 0.12f, 1.0f),
            Triple(0.45f, 0.18f, 0.95f),
            Triple(0.70f, 0.16f, 1.1f)
        )
        for ((idx, spec) in frostSpecs.withIndex()) {
            val (fx, fy, rDp) = spec
            val glint = 0.42f + 0.42f * kotlin.math.abs(java.lang.Math.sin(gustWave * 3.1 + idx * 1.4).toFloat())
            drawCircle(
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = glint),
                radius = rDp * d,
                center = androidx.compose.ui.geometry.Offset(w * fx + sCrownPx * 0.55f, h * fy)
            )
        }

        // 5. Ambient occlusion seam where velvet tucks behind faux-fur cuff
        val seamAo = androidx.compose.ui.graphics.Path().apply {
            val steps = 16
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val p = brimPt(t)
                val n = brimNormal(t)
                val ox = p.x - n.x * (brimHalfH * 0.94f)
                val oy = p.y - n.y * (brimHalfH * 0.94f)
                if (i == 0) moveTo(ox, oy) else lineTo(ox, oy)
            }
        }
        blurStrokePath(seamAo, android.graphics.Color.argb(136, 42, 3, 7), 5.8f, 3.1f)

        // 6. Dense contoured faux-fur brim base
        val brimRibbon = androidx.compose.ui.graphics.Path().apply {
            val steps = 20
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val p = brimPt(t)
                val n = brimNormal(t)
                val wave = (java.lang.Math.sin(t * 17.0) * 1.25 + java.lang.Math.cos(t * 29.0) * 0.55).toFloat() * d
                val taper = 0.80f + 0.22f * java.lang.Math.sin(t * java.lang.Math.PI).toFloat()
                val ox = p.x - n.x * (brimHalfH * taper + wave)
                val oy = p.y - n.y * (brimHalfH * taper + wave)
                if (i == 0) moveTo(ox, oy) else lineTo(ox, oy)
            }
            for (i in steps downTo 0) {
                val t = i.toFloat() / steps
                val p = brimPt(t)
                val n = brimNormal(t)
                val wave = (java.lang.Math.cos(t * 19.0) * 1.35 + java.lang.Math.sin(t * 31.0) * 0.5).toFloat() * d
                val taper = 0.80f + 0.22f * java.lang.Math.sin(t * java.lang.Math.PI).toFloat()
                lineTo(p.x + n.x * (brimHalfH * taper + wave), p.y + n.y * (brimHalfH * taper + wave))
            }
            close()
        }
        drawPath(
            path = brimRibbon,
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                    androidx.compose.ui.graphics.Color(0xFFF3F6FA),
                    androidx.compose.ui.graphics.Color(0xFFDCE5EF),
                    androidx.compose.ui.graphics.Color(0xFFB5C3D2)
                ),
                start = pt(0.46f, 0.24f),
                end = pt(0.58f, 0.52f)
            )
        )

        // Asymmetric multi-tone fur cluster tufts (avoids uniform pearl-ball look)
        val tuftCount = 22
        for (i in 0 until tuftCount) {
            val t = i.toFloat() / (tuftCount - 1)
            val p = brimPt(t)
            val n = brimNormal(t)
            val j1 = java.lang.Math.sin(i * 2.9).toFloat()
            val j2 = java.lang.Math.cos(i * 4.1).toFloat()
            val taper = 0.82f + 0.18f * java.lang.Math.sin(t * java.lang.Math.PI).toFloat()
            val rad = (5.4f + (i % 4) * 1.05f + j1 * 0.8f) * taper * d

            // Shaded cool underside tuft
            val lx = p.x + n.x * (brimHalfH * 0.36f + j2 * 1.5f * d)
            val ly = p.y + n.y * (brimHalfH * 0.36f + j2 * 1.5f * d)
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0xFFF0F4F8),
                        androidx.compose.ui.graphics.Color(0xFFCAD5E1),
                        androidx.compose.ui.graphics.Color(0x00AAB9C8)
                    ),
                    center = androidx.compose.ui.geometry.Offset(lx - 1.1f * d, ly - 1.4f * d),
                    radius = rad * 1.12f
                ),
                radius = rad * 1.12f,
                center = androidx.compose.ui.geometry.Offset(lx, ly)
            )

            // Crisp bright upper puff
            val ux = p.x - n.x * (brimHalfH * 0.28f + j1 * 1.5f * d)
            val uy = p.y - n.y * (brimHalfH * 0.28f + j1 * 1.5f * d)
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                        androidx.compose.ui.graphics.Color(0xFFF5F8FB),
                        androidx.compose.ui.graphics.Color(0x00DDE5EE)
                    ),
                    center = androidx.compose.ui.geometry.Offset(ux - 1.0f * d, uy - 1.5f * d),
                    radius = rad * 1.05f
                ),
                radius = rad * 1.05f,
                center = androidx.compose.ui.geometry.Offset(ux, uy)
            )
        }

        // Fine curved directional faux-fur wisps sweeping along top & bottom edges
        for (i in 0 until 118) {
            val t = i / 117f
            val p = brimPt(t)
            val n = brimNormal(t)
            val s1 = java.lang.Math.sin(i * 5.3).toFloat()
            val s2 = java.lang.Math.cos(i * 3.7).toFloat()
            val taper = 0.80f + 0.22f * java.lang.Math.sin(t * java.lang.Math.PI).toFloat()
            val lenPx = (2.4f + (i % 5) * 0.72f) * d

            val bx = p.x + n.x * (brimHalfH * taper * 0.84f + s1 * 1.3f * d)
            val by = p.y + n.y * (brimHalfH * taper * 0.84f + s1 * 1.3f * d)
            val hairCol = when (i % 4) {
                0 -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.90f)
                1 -> androidx.compose.ui.graphics.Color(0xFFEDF2F7).copy(alpha = 0.84f)
                2 -> androidx.compose.ui.graphics.Color(0xFFCBD6E2).copy(alpha = 0.70f)
                else -> androidx.compose.ui.graphics.Color(0xFFB3C2D2).copy(alpha = 0.56f)
            }
            val ex = bx + n.x * lenPx + (s2 * 2.0f - 0.8f) * d
            val ey = by + n.y * lenPx + 0.6f * d
            drawLine(
                color = hairCol,
                start = androidx.compose.ui.geometry.Offset(bx, by),
                end = androidx.compose.ui.geometry.Offset(ex, ey),
                strokeWidth = (0.65f + (i % 2) * 0.28f) * d,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )

            if (i % 2 == 0) {
                val tx = p.x - n.x * (brimHalfH * taper * 0.82f + s2 * 1.2f * d)
                val ty = p.y - n.y * (brimHalfH * taper * 0.82f + s2 * 1.2f * d)
                drawLine(
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f),
                    start = androidx.compose.ui.geometry.Offset(tx, ty),
                    end = androidx.compose.ui.geometry.Offset(tx - n.x * lenPx * 0.88f + s1 * 1.6f * d, ty - n.y * lenPx * 0.88f),
                    strokeWidth = 0.75f * d,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }

        // 7. 3D Shaggy pom-pom rotating slightly like a soft pendulum at the tail tip
        blurCircle(tipBaseX + 0.4f * d, tipBaseY - 0.2f * d, 5.2f, android.graphics.Color.argb(115, 62, 4, 9), 2.8f)

        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color(0xFFFFFFFF),
                    androidx.compose.ui.graphics.Color(0xFFF0F4F8),
                    androidx.compose.ui.graphics.Color(0xFFC4D0DD),
                    androidx.compose.ui.graphics.Color(0xFF9EAFC2)
                ),
                center = androidx.compose.ui.geometry.Offset(pomC.x - 3.0f * d, pomC.y - 3.6f * d),
                radius = pomR * 1.28f
            ),
            radius = pomR,
            center = pomC
        )

        for (i in 0 until 22) {
            val ang = i * (2.0 * java.lang.Math.PI / 22.0) + pomTiltRad
            val j = java.lang.Math.sin(i * 3.1).toFloat()
            val px = pomC.x + java.lang.Math.cos(ang).toFloat() * (pomR * (0.62f + j * 0.11f))
            val py = pomC.y + java.lang.Math.sin(ang).toFloat() * (pomR * (0.62f + j * 0.11f))
            val br = (3.6f + (i % 4) * 0.65f) * d
            val topLit = java.lang.Math.sin(ang).toFloat() < 0.20f
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    colors = listOf(
                        if (topLit) androidx.compose.ui.graphics.Color(0xFFFFFFFF) else androidx.compose.ui.graphics.Color(0xFFE6ECF3),
                        androidx.compose.ui.graphics.Color(0x00BDCAE0)
                    ),
                    center = androidx.compose.ui.geometry.Offset(px - 0.7f * d, py - 0.8f * d),
                    radius = br
                ),
                radius = br,
                center = androidx.compose.ui.geometry.Offset(px, py)
            )
        }

        // Bunched directional shaggy fur hairs around pom-pom perimeter
        for (i in 0 until 68) {
            val baseAng = i * (2.0 * java.lang.Math.PI / 68.0)
            val clumpWave = java.lang.Math.sin(i * 0.78).toDouble() * 0.11
            val ang = baseAng + pomTiltRad + clumpWave
            val r0 = pomR * (0.70f + (i % 2) * 0.08f)
            val r1 = pomR * (1.13f + (i % 4) * 0.055f)
            val sx = pomC.x + java.lang.Math.cos(ang).toFloat() * r0
            val sy = pomC.y + java.lang.Math.sin(ang).toFloat() * r0
            val ex = pomC.x + java.lang.Math.cos(ang + 0.09).toFloat() * r1
            val ey = pomC.y + java.lang.Math.sin(ang + 0.09).toFloat() * r1
            drawLine(
                color = when (i % 4) {
                    0 -> androidx.compose.ui.graphics.Color(0xFFBAC8D7).copy(alpha = 0.72f)
                    1 -> androidx.compose.ui.graphics.Color(0xFFDDE5EE).copy(alpha = 0.84f)
                    else -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f)
                },
                start = androidx.compose.ui.geometry.Offset(sx, sy),
                end = androidx.compose.ui.geometry.Offset(ex, ey),
                strokeWidth = (0.65f + (i % 2) * 0.25f) * d,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }

        // Top-left soft velvet/winter sky bounce highlight on pom-pom
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.94f),
                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0f)
                ),
                center = androidx.compose.ui.geometry.Offset(pomC.x - 2.9f * d, pomC.y - 3.2f * d),
                radius = 5.8f * d
            ),
            radius = 5.8f * d,
            center = androidx.compose.ui.geometry.Offset(pomC.x - 2.9f * d, pomC.y - 3.2f * d)
        )
    }
}
