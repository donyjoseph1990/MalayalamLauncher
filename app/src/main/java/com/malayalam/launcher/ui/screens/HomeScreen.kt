package com.malayalam.launcher.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malayalam.launcher.data.MalayalamCalendarHelper
import com.malayalam.launcher.model.HolidayItem
import com.malayalam.launcher.model.HomeShortcut
import com.malayalam.launcher.model.InstalledApp
import com.malayalam.launcher.model.WorldCityClock
import com.malayalam.launcher.ui.theme.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    installedApps: List<InstalledApp>,
    worldCities: List<WorldCityClock>,
    availableWorldCities: List<WorldCityClock>,
    onUpdateWorldCities: (List<WorldCityClock>) -> Unit,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    onLaunchShortcut: (HomeShortcut) -> Unit,
    onAssignShortcut: (shortcutId: String, packageName: String) -> Unit
) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var editingShortcut by remember { mutableStateOf<HomeShortcut?>(null) }
    var showCityPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = ZonedDateTime.now()
            delay(5_000L)
        }
    }

    val shortcuts = remember {
        listOf(
            HomeShortcut(
                id = "phone",
                defaultMalayalamLabel = "ഫോൺ\nവിളിക്കാം",
                preferredPackages = listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer"),
                fallbackAction = "DIAL",
                icon = Icons.Outlined.Call,
                isLeftColumn = true
            ),
            HomeShortcut(
                id = "messages",
                defaultMalayalamLabel = "മെസേജ്\nനോക്കൂ",
                preferredPackages = listOf("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging"),
                fallbackAction = "SMS",
                icon = Icons.Outlined.ChatBubble,
                isLeftColumn = false
            ),
            HomeShortcut(
                id = "whatsapp",
                defaultMalayalamLabel = "വാട്ട്സാപ്പ്",
                preferredPackages = listOf("com.whatsapp", "com.whatsapp.w4b"),
                fallbackAction = "SMS",
                icon = Icons.Outlined.Chat,
                isLeftColumn = true
            ),
            HomeShortcut(
                id = "chrome",
                defaultMalayalamLabel = "ക്രോം ബ്രൗസർ",
                preferredPackages = listOf("com.android.chrome", "org.mozilla.firefox", "com.brave.browser"),
                fallbackAction = "BROWSER",
                icon = Icons.Outlined.Public,
                isLeftColumn = false
            ),
            HomeShortcut(
                id = "gmail",
                defaultMalayalamLabel = "ജീ മെയിൽ",
                preferredPackages = listOf("com.google.android.gm"),
                fallbackAction = "EMAIL",
                icon = Icons.Outlined.MailOutline,
                isLeftColumn = true
            ),
            HomeShortcut(
                id = "radio",
                defaultMalayalamLabel = "റേഡിയോ\nവെൽവെറ്റ്",
                preferredPackages = listOf("com.google.android.apps.youtube.music", "com.spotify.music"),
                fallbackAction = "MUSIC",
                icon = Icons.Outlined.Radio,
                isLeftColumn = false
            )
        )
    }

    val holidays = remember {
        listOf(
            HolidayItem("Christmas", 12, 25, "🇮🇳 🎄 🇮🇹 🇬🇧 🇺🇸 🇨🇦"),
            HolidayItem("St. Stephen's Day", 12, 26, "🇮🇹")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onVerticalDrag = { _, dragAmount -> totalDrag += dragAmount },
                    onDragEnd = {
                        if (totalDrag < -70f) {
                            onOpenDrawer(false)
                        }
                    }
                )
            }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HeroClockCard(now = now)

            // Customizable World Clock Card (Tap to add/remove any number of cities)
            WorldClockCard(
                cities = worldCities,
                onEditCities = { showCityPicker = true }
            )

            UpcomingHolidaysCard(today = now.toLocalDate(), holidays = holidays)
        }

        val leftShortcuts = shortcuts.filter { it.isLeftColumn }
        val rightShortcuts = shortcuts.filter { !it.isLeftColumn }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.End
            ) {
                leftShortcuts.forEach { shortcut ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onLaunchShortcut(shortcut) },
                                onLongClick = { editingShortcut = shortcut }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = shortcut.defaultMalayalamLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.End
                        )
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = shortcut.id,
                            tint = AmberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(DividerLine)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.Start
            ) {
                rightShortcuts.forEach { shortcut ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = { onLaunchShortcut(shortcut) },
                                onLongClick = { editingShortcut = shortcut }
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = shortcut.icon,
                            contentDescription = shortcut.id,
                            tint = AmberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = shortcut.defaultMalayalamLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Start
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = { onOpenDrawer(false) },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "All Apps",
                    tint = InkSecondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(SearchSurface)
                    .clickable { onOpenDrawer(true) }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkSecondary
                )
            }
        }
    }

    // World Clock City Picker & Manager Dialog
    if (showCityPicker) {
        WorldCityPickerDialog(
            selectedCities = worldCities,
            allAvailableCities = availableWorldCities,
            onDismiss = { showCityPicker = false },
            onAddCity = { newCity ->
                if (worldCities.none { it.cityName.equals(newCity.cityName, ignoreCase = true) }) {
                    onUpdateWorldCities(worldCities + newCity)
                }
            },
            onRemoveCity = { cityToRemove ->
                onUpdateWorldCities(worldCities.filterNot {
                    it.cityName == cityToRemove.cityName && it.zoneId == cityToRemove.zoneId
                })
            }
        )
    }

    // Long-press shortcut app picker
    editingShortcut?.let { shortcut ->
        AlertDialog(
            onDismissRequest = { editingShortcut = null },
            containerColor = CreamBg,
            title = {
                Text(
                    text = "Select App for Shortcut",
                    color = InkPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    installedApps.forEach { app ->
                        Text(
                            text = "${app.displayName} (${app.englishName})",
                            color = InkPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAssignShortcut(shortcut.id, app.packageName)
                                    editingShortcut = null
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingShortcut = null }) {
                    Text("Close", color = AmberAccent)
                }
            }
        )
    }
}

@Composable
private fun HeroClockCard(now: ZonedDateTime) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("h:mm", Locale.ENGLISH) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH) }
    val weekNumber = now.get(WeekFields.ISO.weekOfWeekBasedYear())
    val dayOfYear = now.dayOfYear
    val malayalamDateText = remember(now.toLocalDate()) {
        MalayalamCalendarHelper.formatKollavarshamDate(now.toLocalDate())
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroGradientStart, HeroGradientEnd)
                )
            )
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = now.format(timeFormatter),
                    style = MaterialTheme.typography.displayLarge,
                    color = InkPrimary
                )

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WbSunny,
                            contentDescription = "Weather",
                            tint = AmberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "0°",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Light,
                            color = InkPrimary
                        )
                    }
                    Text(
                        text = "clear",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                    Text(
                        text = "Milan",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "W$weekNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "Day $dayOfYear",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = now.format(dateFormatter),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = InkPrimary
                )
                Text(
                    text = malayalamDateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmberAccent
                )
            }
        }
    }
}

@Composable
private fun WorldClockCard(
    cities: List<WorldCityClock>,
    onEditCities: () -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("hh:mma", Locale.ENGLISH) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable { onEditCities() },
        shape = RoundedCornerShape(26.dp),
        color = CardSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (cities.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap to add World Clock cities",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add City",
                        tint = AmberAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                val rows = cities.chunked(3)
                rows.forEachIndexed { rowIndex, rowCities ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowCities.forEach { city ->
                            val cityTime = ZonedDateTime.now(ZoneId.of(city.zoneId))
                            val isDay = cityTime.hour in 6..18
                            val formattedTime = cityTime.format(formatter).lowercase(Locale.ENGLISH)

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isDay) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(AmberAccent)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.DarkMode,
                                            contentDescription = "Night",
                                            tint = InkSecondary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                    Text(
                                        text = city.cityName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = formattedTime,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = InkPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        // Fill remaining slots or show + Add button on the last row
                        if (rowCities.size < 3) {
                            if (rowIndex == rows.lastIndex) {
                                Row(
                                    modifier = Modifier
                                        .weight((3 - rowCities.size).toFloat())
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onEditCities() }
                                        .padding(vertical = 4.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "Add City",
                                        tint = AmberAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Cities",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberAccent
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight((3 - rowCities.size).toFloat()))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorldCityPickerDialog(
    selectedCities: List<WorldCityClock>,
    allAvailableCities: List<WorldCityClock>,
    onDismiss: () -> Unit,
    onAddCity: (WorldCityClock) -> Unit,
    onRemoveCity: (WorldCityClock) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val previewFormatter = remember { DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH) }

    val filteredCities = remember(searchQuery, allAvailableCities) {
        if (searchQuery.isBlank()) {
            allAvailableCities.take(45)
        } else {
            val q = searchQuery.trim().lowercase()
            allAvailableCities.filter {
                it.cityName.lowercase().contains(q) || it.zoneId.lowercase().contains(q)
            }.take(60)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "World Clock Cities (${selectedCities.size})",
                    color = InkPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Currently added cities chips (tap X to remove)
                if (selectedCities.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selectedCities.forEach { city ->
                            Surface(
                                shape = CircleShape,
                                color = AmberBadgeBg
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onRemoveCity(city) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = city.cityName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkPrimary
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove ${city.cityName}",
                                        tint = AmberAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Search input for any city or country
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text("Search any city (Dubai, London, Kochi...)", fontSize = 13.sp)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                // List of matching cities with live time
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredCities, key = { "${it.cityName}_${it.zoneId}" }) { city ->
                        val isAdded = selectedCities.any {
                            it.cityName.equals(city.cityName, ignoreCase = true)
                        }
                        val liveTime = remember(city.zoneId) {
                            try {
                                ZonedDateTime.now(ZoneId.of(city.zoneId)).format(previewFormatter)
                            } catch (_: Exception) {
                                ""
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isAdded) AmberBadgeBg.copy(alpha = 0.5f) else Color.Transparent)
                                .clickable {
                                    if (isAdded) onRemoveCity(city) else onAddCity(city)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = city.cityName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkPrimary,
                                    fontWeight = if (isAdded) FontWeight.SemiBold else FontWeight.Normal
                                )
                                Text(
                                    text = city.zoneId,
                                    fontSize = 11.sp,
                                    color = InkSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = liveTime,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkSecondary
                                )
                                Text(
                                    text = if (isAdded) "Added" else "+ Add",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = AmberAccent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun UpcomingHolidaysCard(today: LocalDate, holidays: List<HolidayItem>) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = HolidaySurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            holidays.forEach { holiday ->
                var targetDate = LocalDate.of(today.year, holiday.month, holiday.dayOfMonth)
                if (targetDate.isBefore(today)) {
                    targetDate = targetDate.plusYears(1)
                }
                val daysLeft = ChronoUnit.DAYS.between(today, targetDate)
                val countdownLabel = when (daysLeft) {
                    0L -> "today"
                    1L -> "in 1 day"
                    else -> "in $daysLeft days"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = holiday.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkPrimary
                        )
                        Text(
                            text = "${targetDate.format(monthFormatter)} · $countdownLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                    Text(
                        text = holiday.flags,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
