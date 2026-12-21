package com.malayalam.launcher.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.view.SoundEffectConstants
import android.view.HapticFeedbackConstants
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.data.QuickPanelPerson
import com.malayalam.launcher.data.QuickPanelReminder
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.model.WeatherState
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private data class QuickPanelSpec(val id: String, val ml: String, val en: String)

private val allQuickPanelSpecs = listOf(
    QuickPanelSpec("apps", "ആപ്പുകൾ", "Apps"),
    QuickPanelSpec("people", "വ്യക്തികൾ", "People"),
    QuickPanelSpec("tasks", "ടാസ്ക്കുകൾ", "Tasks"),
    QuickPanelSpec("weather", "കാലാവസ്ഥ", "Weather"),
    QuickPanelSpec("tools", "ടൂളുകൾ", "Tools"),
    QuickPanelSpec("clipboard", "ക്ലിപ്പ്", "Clips"),
    QuickPanelSpec("reminders", "ഓർമ്മ", "Reminders")
)

private val panelGlassTop = Color(0xFF525654).copy(alpha = 0.62f)
private val panelGlassBottom = Color(0xFF313432).copy(alpha = 0.68f)
private val panelGlassRim = Color.White.copy(alpha = 0.22f)
private val panelEditTop = Color(0xFF202422).copy(alpha = 0.94f)
private val panelEditBottom = Color(0xFF141715).copy(alpha = 0.96f)
private val panelEditRim = Color.White.copy(alpha = 0.36f)
private val panelTextWhite = Color.White.copy(alpha = 0.96f)
private val panelTextSoft = Color.White.copy(alpha = 0.74f)
private val panelTileBg = Color.White.copy(alpha = 0.16f)

@Composable
fun QuickEdgePanelOverlay(
    repository: AppRepository,
    installedApps: List<AppInfo>,
    isOpen: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSearch: () -> Unit = {},
    isAppEnglish: Boolean = false
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current

    var enabledPanels by remember { mutableStateOf(repository.getEnabledQuickPanels()) }
    var activePanelIndex by remember { mutableIntStateOf(0) }
    var isEditing by remember { mutableStateOf(false) }
    var showPanelsSelector by remember { mutableStateOf(false) }

    var panelPackages by remember(installedApps) { mutableStateOf(repository.getQuickPanelPackages(installedApps)) }
    var showAddAppDialog by remember { mutableStateOf(false) }

    var people by remember { mutableStateOf(repository.getQuickPanelPeople()) }
    var showAddPersonDialog by remember { mutableStateOf(false) }

    var reminders by remember { mutableStateOf(repository.getQuickPanelReminders()) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    var clipItems by remember { mutableStateOf(repository.getQuickPanelClipboard()) }

    var currentCity by remember(isOpen, showPanelsSelector) { mutableStateOf(repository.getCurrentCity()) }
    var weather by remember(isOpen, showPanelsSelector) { mutableStateOf(WeatherState(cityName = currentCity)) }
    var weatherRefreshTick by remember { mutableIntStateOf(0) }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var torchOn by remember { mutableStateOf(false) }

    val safeIndex = activePanelIndex.coerceIn(0, (enabledPanels.size - 1).coerceAtLeast(0))
    val activePanelId = enabledPanels.getOrElse(safeIndex) { "apps" }
    val activeSpec = allQuickPanelSpecs.firstOrNull { it.id == activePanelId } ?: allQuickPanelSpecs.first()

    val panelApps = remember(installedApps, panelPackages) {
        panelPackages.mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
    }

    LaunchedEffect(isOpen, activePanelId, showPanelsSelector, currentCity, weatherRefreshTick) {
        if ((isOpen && activePanelId == "weather") || showPanelsSelector) {
            weather = repository.fetchLiveWeather(currentCity)
        }
    }

    LaunchedEffect(isOpen, activePanelId) {
        if (isOpen && activePanelId == "clipboard") {
            val latest = readQuickClipboardText(context)
            if (!latest.isNullOrBlank() && latest !in clipItems) {
                val updated = (listOf(latest) + clipItems).distinct().take(12)
                clipItems = updated
                repository.saveQuickPanelClipboard(updated)
            }
        }
    }

    DisposableEffect(isOpen, activePanelId) {
        if (!isOpen || activePanelId != "tools") return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rot = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val acc = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val g = FloatArray(3)
        val m = FloatArray(3)
        var hasG = false
        var hasM = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val rMat = FloatArray(9)
                val ori = FloatArray(3)
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rMat, event.values)
                        SensorManager.getOrientation(rMat, ori)
                        azimuthDeg = ((Math.toDegrees(ori[0].toDouble()) + 360.0) % 360.0).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(event.values, 0, g, 0, 3); hasG = true }
                    Sensor.TYPE_MAGNETIC_FIELD -> { System.arraycopy(event.values, 0, m, 0, 3); hasM = true }
                }
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR && hasG && hasM) {
                    if (SensorManager.getRotationMatrix(rMat, null, g, m)) {
                        SensorManager.getOrientation(rMat, ori)
                        azimuthDeg = ((Math.toDegrees(ori[0].toDouble()) + 360.0) % 360.0).toFloat()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (rot != null) sm.registerListener(listener, rot, SensorManager.SENSOR_DELAY_UI)
        else if (acc != null && mag != null) {
            sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val uri = res.data?.data ?: return@rememberLauncherForActivityResult
            try {
                val proj = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                )
                context.contentResolver.query(uri, proj, null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val name = c.getString(0)?.trim().orEmpty().ifBlank { "Contact" }
                        val num = c.getString(1)?.trim().orEmpty()
                        if (num.isNotBlank()) {
                            val updated = people + QuickPanelPerson("${System.currentTimeMillis()}", name, num)
                            people = updated
                            repository.saveQuickPanelPeople(updated)
                            showAddPersonDialog = false
                        }
                    }
                }
            } catch (_: Exception) {
                Toast.makeText(context, if (isAppEnglish) "Could not read contact" else "Contact read cheyyan pattiyilla", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (isOpen || showPanelsSelector) {
        BackHandler {
            when {
                showPanelsSelector -> showPanelsSelector = false
                isEditing -> isEditing = false
                else -> onClose()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!isOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(24.dp)
                    .height(114.dp)
                    .systemGestureExclusion()
                    .pointerInput(Unit) {
                        var dx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dx = 0f },
                            onHorizontalDrag = { change, drag ->
                                change.consume()
                                dx += drag
                                if (dx > 20f) {
                                    dx = 0f
                                    onOpen()
                                }
                            }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpen
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(104.dp)
                        .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(
                            width = 0.6.dp,
                            color = Color.Black.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp)
                        )
                )
            }
        }

        if (isOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.04f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isEditing = false; onClose() }
                    )
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(initialOffsetX = { -it - 24 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it - 24 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 2.dp, top = 2.dp, bottom = 2.dp)
                .fillMaxHeight()
        ) {
            val pillShape = RoundedCornerShape(34.dp)
            val bgTop by animateColorAsState(if (isEditing) panelEditTop else panelGlassTop, tween(220), label = "qpTop")
            val bgBot by animateColorAsState(if (isEditing) panelEditBottom else panelGlassBottom, tween(220), label = "qpBot")
            val rimCol by animateColorAsState(if (isEditing) panelEditRim else panelGlassRim, tween(220), label = "qpRim")
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(Brush.verticalGradient(listOf(bgTop, bgBot)))
                    .border(if (isEditing) 1.dp else 0.8.dp, rimCol, pillShape)
                    .pointerInput(isEditing) {
                        var totalDx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDx = 0f },
                            onHorizontalDrag = { change, drag ->
                                totalDx += drag
                            },
                            onDragEnd = {
                                if (!isEditing && totalDx < -64f) {
                                    isEditing = false
                                    onClose()
                                }
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isAppEnglish) "Quick\nEdge\nPanel" else "ത്വരിത\nഗമന\nജാലകം",
                        fontSize = 11.sp,
                        lineHeight = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = panelTextWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.20f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isAppEnglish) activeSpec.en else activeSpec.ml,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = panelTextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (isEditing) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(if (isAppEnglish) "Editing" else "തിരുത്തൽ", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = panelTextWhite)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    AnimatedContent(
                        targetState = activePanelId,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "quickPanelSwitch",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds()
                    ) { panelId ->
                        when (panelId) {
                            "apps" -> QuickAppsBody(
                                panelApps = panelApps,
                                isEditing = isEditing,
                                onLaunch = { app ->
                                    val launch = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                    if (launch != null) {
                                        repository.recordRecentApp(app.packageName)
                                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(launch)
                                        onClose()
                                    }
                                },
                                onRemove = { pkg ->
                                    val updated = panelPackages.filterNot { it == pkg }
                                    panelPackages = updated
                                    repository.saveQuickPanelPackages(updated)
                                },
                                onMove = { from, to ->
                                    val list = panelPackages.toMutableList()
                                    val moved = list.removeAt(from)
                                    list.add(to, moved)
                                    panelPackages = list
                                    repository.saveQuickPanelPackages(list)
                                },
                                onAddClick = { showAddAppDialog = true },
                                isAppEnglish = isAppEnglish
                            )
                            "people" -> QuickPeopleBody(
                                people = people,
                                isEditing = isEditing,
                                onCall = { person ->
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:${person.phone}"))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        onClose()
                                    } catch (_: Exception) {}
                                },
                                onRemove = { id ->
                                    val updated = people.filterNot { it.id == id }
                                    people = updated
                                    repository.saveQuickPanelPeople(updated)
                                },
                                onAddClick = { showAddPersonDialog = true },
                                isAppEnglish = isAppEnglish
                            )
                            "tasks" -> QuickTasksBody(
                                context = context,
                                installedApps = installedApps,
                                onLaunched = onClose,
                                isAppEnglish = isAppEnglish
                            )
                            "weather" -> QuickWeatherBody(
                                weather = weather,
                                onRefresh = { weatherRefreshTick++ },
                                isAppEnglish = isAppEnglish,
                                onOpenWeather = {
                                    val wi = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_APP_WEATHER)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    try {
                                        context.startActivity(wi)
                                    } catch (_: Exception) {
                                        try {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://www.google.com/search?q=weather+${Uri.encode(currentCity)}")
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        } catch (_: Exception) {}
                                    }
                                    onClose()
                                }
                            )
                            "tools" -> QuickToolsBody(
                                azimuthDeg = azimuthDeg,
                                torchOn = torchOn,
                                isAppEnglish = isAppEnglish,
                                onToggleTorch = {
                                    val next = !torchOn
                                    if (toggleQuickTorch(context, next)) torchOn = next
                                    else Toast.makeText(context, if (isAppEnglish) "Torch unavailable" else "ടോർച്ച് ലഭ്യമല്ല", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "clipboard" -> QuickClipboardBody(
                                items = clipItems,
                                isEditing = isEditing,
                                onRefresh = {
                                    val latest = readQuickClipboardText(context)
                                    if (!latest.isNullOrBlank()) {
                                        val updated = (listOf(latest) + clipItems).distinct().take(12)
                                        clipItems = updated
                                        repository.saveQuickPanelClipboard(updated)
                                    } else {
                                        Toast.makeText(context, if (isAppEnglish) "Clipboard is empty" else "ക്ലിപ്പ്ബോർഡ് ശൂന്യമാണ്", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCopy = { text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Copied", text))
                                    Toast.makeText(context, if (isAppEnglish) "Copied" else "പകർത്തി", Toast.LENGTH_SHORT).show()
                                },
                                isAppEnglish = isAppEnglish,
                                onRemove = { text ->
                                    val updated = clipItems.filterNot { it == text }
                                    clipItems = updated
                                    repository.saveQuickPanelClipboard(updated)
                                }
                            )
                            else -> QuickRemindersBody(
                                items = reminders,
                                isEditing = isEditing,
                                onToggleDone = { id ->
                                    val updated = reminders.map { if (it.id == id) it.copy(isDone = !it.isDone) else it }
                                    reminders = updated
                                    repository.saveQuickPanelReminders(updated)
                                },
                                onRemove = { id ->
                                    val updated = reminders.filterNot { it.id == id }
                                    reminders = updated
                                    repository.saveQuickPanelReminders(updated)
                                },
                                onAddClick = { showAddReminderDialog = true },
                                isAppEnglish = isAppEnglish
                            )
                        }
                    }

                    if (enabledPanels.size > 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.20f),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        QuickPanelTuningWheel(
                            count = enabledPanels.size,
                            selectedIndex = safeIndex,
                            onSelectIndex = { newIdx ->
                                if (newIdx != safeIndex) {
                                    activePanelIndex = newIdx
                                    isEditing = false
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(5.dp))
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    isEditing = false
                                    onOpenAllApps()
                                },
                            contentAlignment = Alignment.Center
                        ) { QuickDotsGridIcon(panelTextWhite) }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    isEditing = false
                                    onClose()
                                    onOpenSearch()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = if (isAppEnglish) "Search" else "\u0D24\u0D3F\u0D30\u0D2F\u0D41\u0D15",
                                tint = panelTextWhite,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    isEditing = false
                                    showPanelsSelector = true
                                },
                            contentAlignment = Alignment.Center
                        ) { QuickPanelsStackIcon(panelTextWhite) }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isEditing) Color.White.copy(alpha = 0.28f)
                                    else Color.Transparent
                                )
                                .clickable { isEditing = !isEditing },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Outlined.Check else Icons.Outlined.Edit,
                                contentDescription = if (isAppEnglish) "Edit" else "\u0D24\u0D3F\u0D30\u0D41\u0D24\u0D4D\u0D24\u0D41\u0D15",
                                tint = panelTextWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                }
            }
        }
    }

    if (showPanelsSelector) {
        PanelsSelectorModal(
            enabledPanels = enabledPanels,
            panelApps = panelApps,
            weather = weather,
            accentColor = palette.accent,
            onTogglePanel = { id ->
                val updated = if (id in enabledPanels) {
                    if (enabledPanels.size <= 1) enabledPanels else enabledPanels.filterNot { it == id }
                } else {
                    enabledPanels + id
                }
                enabledPanels = updated
                repository.saveEnabledQuickPanels(updated)
                if (activePanelIndex >= updated.size) activePanelIndex = updated.lastIndex
            },
            onEditApps = {
                showPanelsSelector = false
                val idx = enabledPanels.indexOf("apps")
                if (idx >= 0) activePanelIndex = idx
                isEditing = true
                if (!isOpen) onOpen()
            },
            onDismiss = { showPanelsSelector = false },
            isAppEnglish = isAppEnglish
        )
    }

    if (showAddAppDialog) {
        var query by remember { mutableStateOf("") }
        val available = remember(installedApps, panelPackages, query) {
            installedApps.filter { app ->
                app.packageName !in panelPackages && (
                    query.isBlank() ||
                        app.label.lowercase(Locale.ROOT).contains(query.trim().lowercase(Locale.ROOT)) ||
                        app.malayalamLabel.contains(query.trim())
                    )
            }
        }
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = palette.cardSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAppEnglish) "Add App" else "ആപ്പ് ചേർക്കുക", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(if (isAppEnglish) "Search app..." else "ആപ്പ് തിരയുക...", fontSize = 13.sp, color = palette.textSecondary) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(290.dp)) {
                    items(available, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val updated = panelPackages + app.packageName
                                panelPackages = updated
                                repository.saveQuickPanelPackages(updated)
                                showAddAppDialog = false
                            }.padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = remember(app.packageName) {
                                try { app.icon?.toBitmap(96, 96)?.asImageBitmap() } catch (_: Exception) { null }
                            }
                            if (bmp != null) {
                                Image(bmp, if (isAppEnglish) app.label else app.malayalamLabel, Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(if (isAppEnglish) app.label else app.malayalamLabel, fontSize = 14.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text(if (isAppEnglish) "Close" else "അടയ്ക്കുക", color = palette.accent) }
            }
        )
    }

    if (showAddPersonDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPersonDialog = false },
            containerColor = palette.cardSurface,
            title = { Text(if (isAppEnglish) "Add Person" else "വ്യക്തിയെ ചേർക്കുക", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            try {
                                contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                            } catch (_: Exception) {
                                Toast.makeText(context, if (isAppEnglish) "Contacts unavailable" else "Contacts ലഭ്യമല്ല", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Person, null, tint = palette.badgeText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAppEnglish) "Pick from Contacts" else "Contacts-ൽ നിന്ന് തിരഞ്ഞെടുക്കുക", color = palette.badgeText, fontSize = 12.sp)
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text(if (isAppEnglish) "Name" else "പേര്") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, singleLine = true, label = { Text(if (isAppEnglish) "Phone Number" else "ഫോൺ നമ്പർ") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        val updated = people + QuickPanelPerson("${System.currentTimeMillis()}", name.trim(), phone.trim())
                        people = updated
                        repository.saveQuickPanelPeople(updated)
                        showAddPersonDialog = false
                    }
                }) { Text(if (isAppEnglish) "Save" else "സേവ്", color = palette.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddPersonDialog = false }) { Text(if (isAppEnglish) "Cancel" else "വേണ്ട", color = palette.textSecondary) }
            }
        )
    }

    if (showAddReminderDialog) {
        var text by remember { mutableStateOf("") }
        var due by remember(isAppEnglish) { mutableStateOf(if (isAppEnglish) "Today" else "ഇന്ന്") }
        AlertDialog(
            onDismissRequest = { showAddReminderDialog = false },
            containerColor = palette.cardSurface,
            title = { Text(if (isAppEnglish) "New Reminder" else "പുതിയ ഓർമ്മക്കുറിപ്പ്", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text(if (isAppEnglish) "Reminder" else "ഓർമ്മക്കുറിപ്പ്") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (if (isAppEnglish) listOf("Today", "Tomorrow", "Later") else listOf("ഇന്ന്", "നാളെ", "പിന്നീട്")).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (due == tag) palette.accent else palette.background,
                                modifier = Modifier.clickable { due = tag }
                            ) {
                                Text(tag, fontSize = 11.sp, color = if (due == tag) palette.badgeText else palette.textPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (text.isNotBlank()) {
                        val updated = listOf(QuickPanelReminder("${System.currentTimeMillis()}", text.trim(), due, false)) + reminders
                        reminders = updated
                        repository.saveQuickPanelReminders(updated)
                        showAddReminderDialog = false
                    }
                }) { Text(if (isAppEnglish) "Save" else "സേവ്", color = palette.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddReminderDialog = false }) { Text(if (isAppEnglish) "Cancel" else "വേണ്ട", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun QuickAppsBody(
    panelApps: List<AppInfo>,
    isEditing: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onAddClick: () -> Unit,
    isAppEnglish: Boolean = false
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(panelApps, key = { _, app -> app.packageName }) { index, app ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { if (!isEditing) onLaunch(app) }.padding(vertical = 2.dp)
            ) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    val bmp = remember(app.packageName) {
                        try { app.icon?.toBitmap(108, 108)?.asImageBitmap() } catch (_: Exception) { null }
                    }
                    if (bmp != null) {
                        Image(bmp, if (isAppEnglish) app.label else app.malayalamLabel, Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)))
                    }
                    if (isEditing) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                                .border(1.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                                .clickable { onRemove(app.packageName) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.Close, "Remove", tint = Color.White, modifier = Modifier.size(12.dp)) }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (isAppEnglish) app.label else app.malayalamLabel,
                    fontSize = 10.sp,
                    fontWeight = if (isEditing) FontWeight.SemiBold else FontWeight.Normal,
                    color = panelTextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isEditing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.50f), CircleShape)
                                    .clickable { onMove(index, index - 1) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                        }
                        if (index < panelApps.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.28f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.50f), CircleShape)
                                    .clickable { onMove(index, index + 1) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        }
        item(key = "apps_dotted_add") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).height(2.dp)) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f), 0f)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(panelTileBg).clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Add, if (isAppEnglish) "Add" else "ചേർക്കുക", tint = panelTextWhite, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.height(2.dp))
                Text(if (isAppEnglish) "Add" else "ചേർക്കുക", fontSize = 10.sp, color = panelTextSoft, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickPeopleBody(
    people: List<QuickPanelPerson>,
    isEditing: Boolean,
    onCall: (QuickPanelPerson) -> Unit,
    onRemove: (String) -> Unit,
    onAddClick: () -> Unit,
    isAppEnglish: Boolean = false
) {
    val avatarColors = listOf(Color(0xFF4F81BD), Color(0xFFC0504D), Color(0xFF54A876), Color(0xFFD4942A), Color(0xFF8064A2))
    LazyColumn(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(11.dp)) {
        itemsIndexed(people, key = { _, p -> p.id }) { idx, person ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clickable { if (!isEditing) onCall(person) }) {
                Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(avatarColors[idx % avatarColors.size]), contentAlignment = Alignment.Center) {
                        Text(person.name.take(1).uppercase(Locale.ROOT), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    if (isEditing) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                                .border(1.dp, Color.White.copy(alpha = 0.92f), CircleShape)
                                .clickable { onRemove(person.id) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.Close, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(person.name, fontSize = 10.sp, color = panelTextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onAddClick), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, if (isAppEnglish) "Add" else "ചേർക്കുക", tint = panelTextWhite, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(if (isAppEnglish) "Add" else "ചേർക്കുക", fontSize = 10.sp, color = panelTextSoft)
            }
        }
    }
}

@Composable
private fun QuickTasksBody(context: Context, installedApps: List<AppInfo>, onLaunched: () -> Unit, isAppEnglish: Boolean = false) {
    val tasks = listOf(
        Triple("event", if (isAppEnglish) "Event" else "ഇവന്റ്", Color(0xFF2EA396)),
        Triple("alarm", if (isAppEnglish) "Alarm" else "അലാറം", Color(0xFFF2A900)),
        Triple("camera", if (isAppEnglish) "Camera" else "ക്യാമറ", Color(0xFF6B7CFF)),
        Triple("voice", if (isAppEnglish) "Voice" else "വോയ്സ്", Color(0xFFE53935)),
        Triple("note", if (isAppEnglish) "Note" else "നോട്ട്", Color(0xFFF5C443)),
        Triple("contact", if (isAppEnglish) "Contact" else "കോൺടാക്റ്റ്", Color(0xFFD84315))
    )
    LazyColumn(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(tasks, key = { it.first }) { (key, label, dot) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    launchQuickTask(context, key, installedApps, isAppEnglish)
                    onLaunched()
                }.padding(vertical = 2.dp)
            ) {
                Box(modifier = Modifier.size(44.dp)) {
                    Box(modifier = Modifier.size(40.dp).align(Alignment.Center).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                        when (key) {
                            "event" -> Icon(Icons.Outlined.DateRange, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(21.dp))
                            "alarm" -> QuickSimpleBadgeIcon("alarm", Color(0xFF1F2A2A))
                            "camera" -> QuickSimpleBadgeIcon("camera", Color(0xFF1F2A2A))
                            "voice" -> QuickSimpleBadgeIcon("mic", Color(0xFF1F2A2A))
                            "note" -> Icon(Icons.Outlined.Edit, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(19.dp))
                            else -> Icon(Icons.Outlined.Person, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(21.dp))
                        }
                    }
                    Box(modifier = Modifier.size(13.dp).align(Alignment.BottomEnd).clip(CircleShape).background(dot).border(1.dp, Color.White, CircleShape))
                }
                Spacer(Modifier.height(2.dp))
                Text(label, fontSize = 9.5.sp, color = panelTextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickWeatherBody(weather: WeatherState, onRefresh: () -> Unit, onOpenWeather: () -> Unit, isAppEnglish: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxSize().clickable(onClick = onOpenWeather).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.LocationOn, null, tint = panelTextSoft, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(2.dp))
        Text(weather.cityName, fontSize = 11.sp, color = panelTextWhite, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        QuickWeatherCanvasIcon(weather.condition)
        Spacer(Modifier.height(10.dp))
        Text(weather.tempC, fontSize = 27.sp, fontWeight = FontWeight.Light, color = panelTextWhite)
        Spacer(Modifier.height(4.dp))
        Text(weather.condition, fontSize = 10.sp, color = panelTextSoft, maxLines = 2, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onRefresh), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Refresh, null, tint = panelTextWhite, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(if (isAppEnglish) "Open" else "തുറക്കാം", fontSize = 9.5.sp, color = panelTextSoft)
    }
}

@Composable
private fun QuickToolsBody(azimuthDeg: Float, torchOn: Boolean, onToggleTorch: () -> Unit, isAppEnglish: Boolean = false) {
    val dir = when (((azimuthDeg + 22.5f) / 45f).toInt() % 8) {
        0 -> "N"; 1 -> "NE"; 2 -> "E"; 3 -> "SE"; 4 -> "S"; 5 -> "SW"; 6 -> "W"; else -> "NW"
    }
    Column(modifier = Modifier.fillMaxSize().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly) {
        CompassDialGraphic(azimuthDeg = azimuthDeg, centerDir = dir, isPreview = false)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(if (torchOn) Color(0xFFF5C443) else panelTileBg).clickable(onClick = onToggleTorch),
                contentAlignment = Alignment.Center
            ) { QuickSimpleBadgeIcon("torch", if (torchOn) Color(0xFF1F1F1F) else panelTextWhite) }
            Spacer(Modifier.height(5.dp))
            Text(if (torchOn) (if (isAppEnglish) "On" else "ഓൺ") else (if (isAppEnglish) "Torch" else "ടോർച്ച്"), fontSize = 10.sp, color = panelTextWhite)
        }
    }
}

@Composable
private fun QuickClipboardBody(items: List<String>, isEditing: Boolean, onRefresh: () -> Unit, onCopy: (String) -> Unit, onRemove: (String) -> Unit, isAppEnglish: Boolean = false) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = RoundedCornerShape(10.dp), color = panelTileBg, modifier = Modifier.fillMaxWidth().clickable(onClick = onRefresh)) {
            Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Refresh, null, tint = panelTextWhite, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (isAppEnglish) "Paste" else "എടുക്കൂ", fontSize = 10.sp, color = panelTextWhite)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (items.isEmpty()) {
                item { Text(if (isAppEnglish) "Empty" else "ശൂന്യമാണ്", fontSize = 10.sp, color = panelTextSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) }
            }
            items(items, key = { it }) { snippet ->
                Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(panelTileBg).clickable { if (isEditing) onRemove(snippet) else onCopy(snippet) }.padding(7.dp)) {
                    Text(snippet, fontSize = 10.sp, color = panelTextWhite, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (isEditing) Icon(Icons.Outlined.Delete, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(13.dp).align(Alignment.TopEnd))
                }
            }
        }
    }
}

@Composable
private fun QuickRemindersBody(items: List<QuickPanelReminder>, isEditing: Boolean, onToggleDone: (String) -> Unit, onRemove: (String) -> Unit, onAddClick: () -> Unit, isAppEnglish: Boolean = false) {
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val buckets = listOf(
            Triple("today", if (isAppEnglish) "Today" else "ഇന്ന്", setOf("ഇന്ന്", "Today")),
            Triple("tomorrow", if (isAppEnglish) "Tomorrow" else "നാളെ", setOf("നാളെ", "Tomorrow")),
            Triple("later", if (isAppEnglish) "Later" else "പിന്നീട്", setOf("പിന്നീട്", "Later", "Upcoming"))
        )
        buckets.forEach { (key, title, matches) ->
            val rows = items.filter { it.dueLabel in matches }
            if (rows.isNotEmpty()) {
                item(key = "hdr_$key") {
                    Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9EC0FF))
                }
                items(rows, key = { it.id }) { rem ->
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(panelTileBg).clickable { if (isEditing) onRemove(rem.id) else onToggleDone(rem.id) }.padding(7.dp)) {
                        Text(rem.text, fontSize = 10.sp, color = if (rem.isDone) panelTextSoft else panelTextWhite, textDecoration = if (rem.isDone) TextDecoration.LineThrough else TextDecoration.None, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (isEditing) Icon(Icons.Outlined.Close, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(13.dp).align(Alignment.TopEnd))
                    }
                }
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onAddClick), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Add, if (isAppEnglish) "Add" else "ചേർക്കുക", tint = panelTextWhite, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(if (isAppEnglish) "Add" else "ചേർക്കുക", fontSize = 9.sp, color = panelTextSoft)
            }
        }
    }
}

@Composable
private fun PanelsSelectorModal(
    enabledPanels: List<String>,
    panelApps: List<AppInfo>,
    weather: WeatherState,
    accentColor: Color,
    onTogglePanel: (String) -> Unit,
    onEditApps: () -> Unit,
    onDismiss: () -> Unit,
    isAppEnglish: Boolean = false
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).systemBarsPadding().padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAppEnglish) "‹  Panels" else "‹  പാനലുകൾ", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.clickable(onClick = onDismiss))
                TextButton(onClick = onDismiss) { Text(if (isAppEnglish) "Done" else "കഴിഞ്ഞു", color = accentColor, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(14.dp))
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFF18191C)).padding(vertical = 20.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    allQuickPanelSpecs.forEach { spec ->
                        val checked = spec.id in enabledPanels
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp).clickable { onTogglePanel(spec.id) }) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (checked) Color(0xFF4F8CFF) else Color.Transparent)
                                    .border(1.5.dp, if (checked) Color(0xFF4F8CFF) else Color(0xFF888A8E), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (checked) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(if (isAppEnglish) spec.en else spec.ml, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier.width(86.dp).height(344.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF040404)).padding(horizontal = 7.dp, vertical = 10.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                PanelMiniPreview(panelId = spec.id, panelApps = panelApps, weather = weather, isAppEnglish = isAppEnglish)
                            }
                            if (spec.id == "apps") {
                                Spacer(Modifier.height(8.dp))
                                Text(if (isAppEnglish) "Edit" else "തിരുത്തുക", fontSize = 12.sp, color = Color(0xFF6EA1FF), fontWeight = FontWeight.Medium, modifier = Modifier.clickable(onClick = onEditApps))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (isAppEnglish) "Tick (✓) the panels you want. Spin (or tap) the metal wheel below to switch panels quickly." else "വേണ്ട പാനലുകൾ tick (✓) ചെയ്ത് തിരഞ്ഞെടുക്കാം. താഴെയുള്ള മെറ്റൽ വീൽ തിരിച്ച് (അല്ലെങ്കിൽ ടാപ്പ് ചെയ്ത്) പാനലുകൾ വേഗം മാറാം.",
                fontSize = 12.sp,
                color = Color(0xFFA0A3A8),
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun PanelMiniPreview(panelId: String, panelApps: List<AppInfo>, weather: WeatherState, isAppEnglish: Boolean = false) {
    when (panelId) {
        "apps" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
            val topApps = panelApps.take(2)
            val botApps = panelApps.drop(2).take(4)
            (0 until 2).forEach { i ->
                val app = topApps.getOrNull(i)
                val bmp = remember(app?.packageName) { try { app?.icon?.toBitmap(84, 84)?.asImageBitmap() } catch (_: Exception) { null } }
                if (bmp != null) Image(bmp, null, Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)))
                else MiniDefaultAppIcon(i)
            }
            Canvas(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(2.dp)) {
                drawLine(Color.Gray.copy(alpha = 0.7f), Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 5f), 0f))
            }
            (0 until 4).forEach { i ->
                val app = botApps.getOrNull(i)
                val bmp = remember(app?.packageName) { try { app?.icon?.toBitmap(84, 84)?.asImageBitmap() } catch (_: Exception) { null } }
                if (bmp != null) Image(bmp, null, Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)))
                else MiniDefaultAppIcon(i + 2)
            }
        }
        "people" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(11.dp), modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
            (0 until 6).forEach { idx -> MiniAvatarPortrait(idx) }
        }
        "tasks" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
            (0 until 6).forEach { idx -> MiniTaskIcon(idx) }
        }
        "weather" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
            val cityLabel = weather.cityName.ifBlank { "Al Jubail" }
            val tempLabel = if (weather.tempC == "--°" || weather.tempC.isBlank()) "23°" else weather.tempC
            Icon(Icons.Outlined.LocationOn, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(13.dp))
            Spacer(Modifier.height(2.dp))
            Text(cityLabel, fontSize = 8.5.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            QuickWeatherCanvasIcon(weather.condition.ifBlank { "Partly Cloudy" })
            Spacer(Modifier.height(4.dp))
            Text(tempLabel, fontSize = 23.sp, color = Color.White, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(50.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF282A2F)))
            Spacer(Modifier.height(5.dp))
            Box(Modifier.width(38.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF222428)))
            Spacer(Modifier.height(28.dp))
            Canvas(Modifier.size(12.dp)) {
                val p = Path().apply {
                    moveTo(size.width / 2f, 1.dp.toPx())
                    cubicTo(size.width * 0.95f, size.height * 0.55f, size.width * 0.85f, size.height * 0.95f, size.width / 2f, size.height * 0.95f)
                    cubicTo(size.width * 0.15f, size.height * 0.95f, size.width * 0.05f, size.height * 0.55f, size.width / 2f, 1.dp.toPx())
                    close()
                }
                drawPath(p, Color(0xFF4FB3FF))
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.width(48.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1E2126)))
            Spacer(Modifier.height(18.dp))
            Canvas(Modifier.size(13.dp)) {
                drawCircle(Color(0xFFFFC107), 3.4.dp.toPx())
                for (i in 0 until 8) {
                    val a = i * PI / 4.0
                    drawLine(Color(0xFFFFC107), Offset(size.width / 2f + (cos(a) * 4.7.dp.toPx()).toFloat(), size.height / 2f + (sin(a) * 4.7.dp.toPx()).toFloat()), Offset(size.width / 2f + (cos(a) * 6.dp.toPx()).toFloat(), size.height / 2f + (sin(a) * 6.dp.toPx()).toFloat()), 1.1.dp.toPx(), StrokeCap.Round)
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(Modifier.width(48.dp).height(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF1E2126)))
        }
        "tools" -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize().padding(vertical = 22.dp)) {
            CompassDialGraphic(azimuthDeg = 330f, centerDir = "NW", isPreview = true)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.LocationOn, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(13.dp))
                Box(Modifier.width(38.dp).height(7.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF282A2F)))
            }
            Box(Modifier.width(48.dp).height(18.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF2C2F35)))
        }
        "clipboard" -> Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))) {
            MiniClipboardCard(0, Modifier.weight(1f).fillMaxWidth())
            MiniClipboardCard(1, Modifier.weight(1f).fillMaxWidth())
            MiniClipboardCard(2, Modifier.weight(1f).fillMaxWidth())
        }
        else -> Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxSize().padding(top = 4.dp)) {
            Text(if (isAppEnglish) "Today" else "ഇന്ന്", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
            MiniReminderPreviewCard(if (isAppEnglish) "Recycle paper" else "പേപ്പർ റീസൈക്കിൾ", if (isAppEnglish) "When home" else "വീട്ടിലെത്തുമ്പോൾ", Color(0xFF2E3136))
            MiniReminderPreviewCard(if (isAppEnglish) "Lock doors" else "വാതിലുകൾ അടയ്ക്കാം", "11:00 PM", Color(0xFF2E3136))
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Color(0xFF1E2024)).padding(4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("example.com", fontSize = 6.5.sp, color = Color.White, maxLines = 1)
                MiniPinwheelThumb(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(4.dp)))
            }
            Spacer(Modifier.height(4.dp))
            Text(if (isAppEnglish) "Upcoming" else "വരാനിരിക്കുന്നവ", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            MiniReminderPreviewCard(if (isAppEnglish) "Team meeting" else "ടീം മീറ്റിംഗ്", "6:30 AM", Color(0xFF2E3136))
            MiniReminderPreviewCard(if (isAppEnglish) "Video 6:12" else "വീഡിയോ 6:12", "8:00 PM", Color(0xFF2E3136))
        }
    }
}

@Composable
private fun CompassDialGraphic(azimuthDeg: Float, centerDir: String, isPreview: Boolean) {
    val dialSize = if (isPreview) 76.dp else 80.dp
    val ringOffset = if (isPreview) 22.dp else 6.dp
    Box(modifier = Modifier.size(width = dialSize, height = if (isPreview) 146.dp else dialSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val ringR = (if (isPreview) 30.dp else 33.dp).toPx()
            val arcR = (if (isPreview) 52.dp else 37.dp).toPx()

            if (isPreview) {
                val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textAlign = Paint.Align.CENTER
                    textSize = 6.5.sp.toPx()
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                for (deg in -60..60 step 4) {
                    val topA = (deg - 90f) * PI / 180.0
                    val major = deg % 20 == 0
                    val r0 = arcR - (if (major) 7.dp else 3.5.dp).toPx()
                    drawLine(Color.White.copy(alpha = if (major) 0.85f else 0.4f), Offset(c.x + (cos(topA) * r0).toFloat(), c.y + (sin(topA) * r0).toFloat()), Offset(c.x + (cos(topA) * arcR).toFloat(), c.y + (sin(topA) * arcR).toFloat()), (if (major) 1.2.dp else 0.8.dp).toPx())
                    val botA = (deg + 90f) * PI / 180.0
                    drawLine(Color.White.copy(alpha = if (major) 0.85f else 0.4f), Offset(c.x + (cos(botA) * r0).toFloat(), c.y + (sin(botA) * r0).toFloat()), Offset(c.x + (cos(botA) * arcR).toFloat(), c.y + (sin(botA) * arcR).toFloat()), (if (major) 1.2.dp else 0.8.dp).toPx())
                }
                val topLabels = listOf(-40 to "300", 0 to "330", 40 to "0")
                topLabels.forEach { (off, txt) ->
                    val a = (off - 90f) * PI / 180.0
                    tp.color = 0xFFD8DCE2.toInt()
                    drawContext.canvas.nativeCanvas.drawText(txt, c.x + (cos(a) * (arcR - 13.dp.toPx())).toFloat(), c.y + (sin(a) * (arcR - 13.dp.toPx())).toFloat() + 2.dp.toPx(), tp)
                }
                val nA = (36 - 90f) * PI / 180.0
                tp.color = 0xFFFF5252.toInt()
                drawContext.canvas.nativeCanvas.drawText("N", c.x + (cos(nA) * (ringR + 9.dp.toPx())).toFloat(), c.y + (sin(nA) * (ringR + 9.dp.toPx())).toFloat(), tp)

                val sA = (130f) * PI / 180.0
                tp.color = 0xFF64B5F6.toInt()
                drawContext.canvas.nativeCanvas.drawText("S", c.x + (cos(sA) * (ringR + 10.dp.toPx())).toFloat(), c.y + (sin(sA) * (ringR + 10.dp.toPx())).toFloat(), tp)

                listOf(-38 to "120", 0 to "150", 38 to "180").forEach { (off, txt) ->
                    val a = (off + 90f) * PI / 180.0
                    tp.color = 0xFFD8DCE2.toInt()
                    drawContext.canvas.nativeCanvas.drawText(txt, c.x + (cos(a) * (arcR - 13.dp.toPx())).toFloat(), c.y + (sin(a) * (arcR - 13.dp.toPx())).toFloat() + 2.dp.toPx(), tp)
                }
            } else {
                for (i in 0 until 24) {
                    val ang = ((i * 15f) - azimuthDeg - 90f) * PI / 180.0
                    val inner = if (i % 6 == 0) ringR - 8.dp.toPx() else ringR - 4.dp.toPx()
                    drawLine(if (i == 0) Color(0xFFFF5252) else Color.White.copy(alpha = 0.5f), Offset(c.x + (cos(ang) * inner).toFloat(), c.y + (sin(ang) * inner).toFloat()), Offset(c.x + (cos(ang) * ringR).toFloat(), c.y + (sin(ang) * ringR).toFloat()), if (i == 0) 2.5.dp.toPx() else 1.dp.toPx())
                }
            }
            drawCircle(Color(0xFF4F8CFF).copy(alpha = 0.22f), ringR + 2.dp.toPx(), c, style = Stroke(3.dp.toPx()))
            drawCircle(Color(0xFF4F8CFF), ringR, c, style = Stroke(1.8.dp.toPx()))
            drawLine(Color(0xFF4F8CFF), Offset(c.x, c.y - ringR - 6.dp.toPx()), Offset(c.x, c.y - ringR + 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(centerDir, fontSize = if (isPreview) 8.sp else 9.sp, color = Color(0xFF8DB5FF), fontWeight = FontWeight.Bold)
            Text("${azimuthDeg.roundToInt()}", fontSize = if (isPreview) 15.sp else 16.sp, color = Color.White, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun MiniDefaultAppIcon(idx: Int) {
    val bgList = listOf(Color(0xFFFF9800), Color(0xFF2E7D32), Color(0xFFE53935), Color(0xFFE91E63), Color(0xFF5E35B1), Color(0xFF78909C))
    val bg = bgList[idx % bgList.size]
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(bg), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(20.dp)) {
            val w = size.width; val h = size.height
            when (idx % 6) {
                0 -> { drawCircle(Color.White, w * 0.28f, Offset(w * 0.5f, h * 0.42f)); drawRoundRect(Color.White, Offset(w * 0.36f, h * 0.65f), Size(w * 0.28f, h * 0.18f), CornerRadius(2.dp.toPx())) }
                1 -> { drawCircle(Color.White, w * 0.38f, style = Stroke(2.dp.toPx())); drawLine(Color.White, Offset(w * 0.3f, h * 0.5f), Offset(w * 0.7f, h * 0.5f), 2.dp.toPx()); drawLine(Color.White, Offset(w * 0.5f, h * 0.3f), Offset(w * 0.5f, h * 0.7f), 2.dp.toPx()) }
                2 -> { drawRoundRect(Color.White, Offset(w * 0.2f, h * 0.15f), Size(w * 0.6f, h * 0.7f), CornerRadius(2.dp.toPx())); drawLine(bg, Offset(w * 0.32f, h * 0.4f), Offset(w * 0.68f, h * 0.4f), 1.5.dp.toPx()); drawLine(bg, Offset(w * 0.32f, h * 0.6f), Offset(w * 0.62f, h * 0.6f), 1.5.dp.toPx()) }
                3 -> { for (p in 0 until 6) rotate(p * 60f, Offset(w * 0.5f, h * 0.5f)) { drawOval(Color.White.copy(alpha = 0.9f), Offset(w * 0.38f, h * 0.12f), Size(w * 0.24f, h * 0.38f)) }; drawCircle(bg, 2.dp.toPx()) }
                4 -> { drawCircle(Color.White, w * 0.28f); drawOval(Color.White, Offset(w * 0.08f, h * 0.38f), Size(w * 0.84f, h * 0.24f), style = Stroke(1.8.dp.toPx())) }
                else -> { drawCircle(Color.White, w * 0.4f, style = Stroke(2.dp.toPx())); drawLine(Color.White, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.25f), 2.dp.toPx(), StrokeCap.Round); drawLine(Color.White, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.72f, h * 0.58f), 2.dp.toPx(), StrokeCap.Round) }
            }
        }
    }
}

@Composable
private fun MiniAvatarPortrait(idx: Int) {
    val bgs = listOf(Color(0xFFC9D5DE), Color(0xFFD6CEC2), Color(0xFFC4B39D), Color(0xFFDFD5C8), Color(0xFFB7C4D4), Color(0xFFD3CBCD))
    val skins = listOf(Color(0xFFE5BCA0), Color(0xFFEBC8AE), Color(0xFFC99067), Color(0xFFEBC3A4), Color(0xFFDFB291), Color(0xFFE7C2A8))
    val hairs = listOf(Color(0xFF3A2920), Color(0xFF7B3E26), Color(0xFF2B211C), Color(0xFF4F3828), Color(0xFF6B533E), Color(0xFF4A3528))
    val shirts = listOf(Color(0xFF2C3E50), Color(0xFF4A2535), Color(0xFF355C54), Color(0xFF5D4037), Color(0xFF455A64), Color(0xFF8E7A70))
    val i = idx % 6
    Canvas(Modifier.size(36.dp).clip(CircleShape).background(bgs[i])) {
        val w = size.width; val h = size.height
        drawOval(shirts[i], Offset(w * 0.14f, h * 0.68f), Size(w * 0.72f, h * 0.52f))
        if (i == 0) drawLine(Color.White, Offset(w * 0.5f, h * 0.69f), Offset(w * 0.5f, h * 0.9f), 2.5.dp.toPx())
        drawOval(hairs[i], Offset(w * 0.27f, h * 0.14f), Size(w * 0.46f, h * (if (i == 1 || i == 3) 0.55f else 0.34f)))
        drawOval(skins[i], Offset(w * 0.33f, h * 0.24f), Size(w * 0.34f, h * 0.41f))
        drawOval(hairs[i], Offset(w * 0.31f, h * 0.16f), Size(w * 0.38f, h * 0.18f))
        if (i == 5) drawRoundRect(Color(0xFF7A6A62), Offset(w * 0.28f, h * 0.10f), Size(w * 0.44f, h * 0.20f), CornerRadius(7.dp.toPx()))
        drawCircle(Color(0xFF2B211C), 1.1.dp.toPx(), Offset(w * 0.43f, h * 0.44f))
        drawCircle(Color(0xFF2B211C), 1.1.dp.toPx(), Offset(w * 0.57f, h * 0.44f))
        drawArc(Color(0xFF9C664A), 15f, 150f, false, Offset(w * 0.43f, h * 0.48f), Size(w * 0.14f, h * 0.08f), style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun MiniTaskIcon(idx: Int) {
    val badges = listOf(Color(0xFF2EA396), Color(0xFFF2A900), Color(0xFF6B7CFF), Color(0xFFE53935), Color(0xFFF54242), Color(0xFFD84315))
    Box(Modifier.size(36.dp)) {
        Box(Modifier.size(32.dp).align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(22.dp)) {
                val w = size.width; val h = size.height
                when (idx % 6) {
                    0 -> {
                        drawCircle(Color(0xFF2EA396), w * 0.36f, Offset(w * 0.45f, h * 0.45f), style = Stroke(2.dp.toPx()))
                        drawRect(Color(0xFF2EA396), Offset(w * 0.3f, h * 0.3f), Size(w * 0.4f, h * 0.14f))
                        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1F2A2A.toInt(); textSize = 7.sp.toPx(); textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
                        drawContext.canvas.nativeCanvas.drawText("31", w * 0.5f, h * 0.72f, tp)
                    }
                    1 -> {
                        drawCircle(Color(0xFFF2A900), w * 0.38f, style = Stroke(2.2.dp.toPx()))
                        drawLine(Color(0xFFF2A900), Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.28f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFFF2A900), Offset(w * 0.5f, h * 0.5f), Offset(w * 0.68f, h * 0.56f), 2.dp.toPx(), StrokeCap.Round)
                    }
                    2 -> {
                        drawCircle(Color(0xFF6B7CFF), w * 0.36f, Offset(w * 0.5f, h * 0.54f), style = Stroke(2.dp.toPx()))
                        drawLine(Color(0xFF6B7CFF), Offset(w * 0.5f, h * 0.54f), Offset(w * 0.5f, h * 0.34f), 1.8.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFF6B7CFF), Offset(w * 0.5f, h * 0.54f), Offset(w * 0.65f, h * 0.60f), 1.8.dp.toPx(), StrokeCap.Round)
                    }
                    3 -> {
                        drawRoundRect(Color(0xFFE53935), Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.44f), CornerRadius(4.dp.toPx()), style = Stroke(1.8.dp.toPx()))
                        drawLine(Color(0xFFE53935), Offset(w * 0.5f, h * 0.66f), Offset(w * 0.5f, h * 0.84f), 1.8.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFFE53935), Offset(w * 0.32f, h * 0.84f), Offset(w * 0.68f, h * 0.84f), 1.8.dp.toPx(), StrokeCap.Round)
                    }
                    4 -> {
                        val sq = Path().apply {
                            moveTo(w * 0.16f, h * 0.72f); lineTo(w * 0.34f, h * 0.32f)
                            lineTo(w * 0.48f, h * 0.66f); lineTo(w * 0.66f, h * 0.36f); lineTo(w * 0.82f, h * 0.70f)
                        }
                        drawPath(sq, Color(0xFFE53935), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    else -> {
                        drawLine(Color(0xFFD84315), Offset(w * 0.5f, h * 0.22f), Offset(w * 0.5f, h * 0.78f), 2.5.dp.toPx(), StrokeCap.Round)
                        drawLine(Color(0xFFD84315), Offset(w * 0.22f, h * 0.5f), Offset(w * 0.78f, h * 0.5f), 2.5.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
        }
        Box(Modifier.size(12.dp).align(Alignment.BottomEnd).clip(CircleShape).background(badges[idx % badges.size]).border(1.dp, Color.White, CircleShape))
    }
}

@Composable
private fun MiniClipboardCard(idx: Int, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        when (idx) {
            0 -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1D29), Color(0xFF144852), Color(0xFF0D1B2A))))
                val ribbon = Path().apply { moveTo(w * 0.05f, h * 0.42f); cubicTo(w * 0.32f, h * 0.08f, w * 0.68f, h * 0.52f, w * 0.96f, h * 0.16f); lineTo(w * 0.96f, h * 0.36f); cubicTo(w * 0.65f, h * 0.68f, w * 0.35f, h * 0.26f, w * 0.05f, h * 0.56f); close() }
                drawPath(ribbon, Brush.horizontalGradient(listOf(Color(0xFF2EFF9F).copy(alpha = 0.62f), Color(0xFF1DE9B6).copy(alpha = 0.48f), Color(0xFF64FFDA).copy(alpha = 0.25f))))
                val mtn = Path().apply { moveTo(0f, h * 0.72f); lineTo(w * 0.26f, h * 0.48f); lineTo(w * 0.56f, h * 0.66f); lineTo(w * 0.82f, h * 0.52f); lineTo(w, h * 0.68f); lineTo(w, h); lineTo(0f, h); close() }
                drawPath(mtn, Color(0xFF081018))
                drawRect(Brush.verticalGradient(listOf(Color(0xFF26A69A).copy(alpha = 0.36f), Color(0xFF081018))), Offset(0f, h * 0.74f), Size(w, h * 0.26f))
            }
            1 -> {
                drawRect(Brush.radialGradient(listOf(Color(0xFF294D2B), Color(0xFF102211))))
                drawCircle(Color(0xFF3E6B38).copy(alpha = 0.5f), w * 0.28f, Offset(w * 0.82f, h * 0.78f))
                val c = Offset(w * 0.5f, h * 0.5f)
                for (p in 0 until 14) rotate(p * (360f / 14f), c) {
                    drawOval(Color(0xFFF6F7F4), Offset(c.x - 4.5.dp.toPx(), c.y - 26.dp.toPx()), Size(9.dp.toPx(), 23.dp.toPx()))
                }
                drawCircle(Color(0xFFE6A100), 9.dp.toPx(), c)
                drawCircle(Color(0xFFFFD54F), 6.5.dp.toPx(), Offset(c.x - 1.dp.toPx(), c.y - 1.dp.toPx()))
            }
            else -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF9BA5F8), Color(0xFFD1A4EE), Color(0xFF1A2857))))
                drawRect(Brush.verticalGradient(listOf(Color(0xFF5D6CB5), Color(0xFF0B1433))), Offset(0f, h * 0.56f), Size(w, h * 0.44f))
                val pier = Path().apply { moveTo(w * 0.14f, h); lineTo(w * 0.44f, h * 0.54f); lineTo(w * 0.54f, h * 0.54f); lineTo(w * 0.40f, h); close() }
                drawPath(pier, Color(0xFF0E1326))
                drawRect(Color(0xFFE6D4F8).copy(alpha = 0.35f), Offset(w * 0.54f, h * 0.58f), Size(w * 0.24f, 2.dp.toPx()))
            }
        }
    }
}

@Composable
private fun MiniReminderPreviewCard(title: String, time: String, bg: Color) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 5.dp, vertical = 4.dp)) {
        Text(title, fontSize = 6.3.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(time, fontSize = 5.5.sp, color = Color(0xFFB0B4BA), maxLines = 1)
    }
}

@Composable
private fun MiniPinwheelThumb(modifier: Modifier) {
    Canvas(modifier = modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3E4EB8), Color(0xFFFFB74D))))
        val c = Offset(size.width * 0.6f, size.height * 0.54f)
        val cols = listOf(Color(0xFFE91E63), Color(0xFF2196F3), Color(0xFF4CAF50), Color(0xFFFFC107), Color(0xFF9C27B0), Color(0xFFFF5722))
        cols.forEachIndexed { idx, col ->
            rotate(idx * 60f, c) {
                val leaf = Path().apply { moveTo(c.x, c.y); lineTo(c.x + 12.dp.toPx(), c.y - 4.dp.toPx()); lineTo(c.x + 7.dp.toPx(), c.y + 8.dp.toPx()); close() }
                drawPath(leaf, col)
            }
        }
    }
}

@Composable
private fun QuickDotsGridIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val r = 1.4.dp.toPx()
        val step = size.width / 4f
        for (row in 1..3) for (col in 1..3) drawCircle(color, r, Offset(step * col, step * row))
    }
}

@Composable
private fun QuickPanelsStackIcon(color: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val st = Stroke(1.3.dp.toPx())
        drawRoundRect(color, Offset(2.dp.toPx(), 2.dp.toPx()), Size(8.dp.toPx(), 12.dp.toPx()), CornerRadius(2.dp.toPx()), st)
        drawLine(color, Offset(13.dp.toPx(), 4.dp.toPx()), Offset(13.dp.toPx(), 12.dp.toPx()), 1.3.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun QuickWeatherCanvasIcon(condition: String) {
    Canvas(modifier = Modifier.size(34.dp)) {
        val cond = condition.lowercase(Locale.ROOT)
        drawCircle(Color(0xFFFFB300), radius = 9.dp.toPx(), center = Offset(size.width * 0.50f, size.height * 0.36f))
        if (cond.contains("cloud") || cond.contains("rain") || cond.contains("fog") || cond.isBlank()) {
            drawCircle(Color.White, radius = 7.dp.toPx(), center = Offset(13.dp.toPx(), 19.dp.toPx()))
            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(21.dp.toPx(), 20.dp.toPx()))
            drawRoundRect(Color.White, Offset(6.dp.toPx(), 18.dp.toPx()), Size(22.dp.toPx(), 9.dp.toPx()), CornerRadius(5.dp.toPx()))
        }
    }
}

@Composable
private fun QuickSimpleBadgeIcon(kind: String, color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val st = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            "alarm" -> {
                drawCircle(color, radius = 7.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f + 1.dp.toPx()), style = st)
                drawLine(color, Offset(size.width / 2f, size.height / 2f + 1.dp.toPx()), Offset(size.width / 2f, 6.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(size.width / 2f, size.height / 2f + 1.dp.toPx()), Offset(size.width / 2f + 4.dp.toPx(), size.height / 2f + 2.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round)
            }
            "camera" -> {
                drawRoundRect(color, Offset(2.dp.toPx(), 5.dp.toPx()), Size(16.dp.toPx(), 12.dp.toPx()), CornerRadius(3.dp.toPx()), st)
                drawCircle(color, radius = 3.dp.toPx(), center = Offset(size.width / 2f, 11.dp.toPx()), style = st)
            }
            "mic" -> {
                drawRoundRect(color, Offset(7.dp.toPx(), 2.dp.toPx()), Size(6.dp.toPx(), 10.dp.toPx()), CornerRadius(3.dp.toPx()), st)
                drawLine(color, Offset(10.dp.toPx(), 14.dp.toPx()), Offset(10.dp.toPx(), 18.dp.toPx()), 1.7.dp.toPx(), StrokeCap.Round)
                drawLine(color, Offset(6.dp.toPx(), 18.dp.toPx()), Offset(14.dp.toPx(), 18.dp.toPx()), 1.7.dp.toPx(), StrokeCap.Round)
            }
            "torch" -> {
                val path = Path().apply {
                    moveTo(6.dp.toPx(), 3.dp.toPx()); lineTo(14.dp.toPx(), 3.dp.toPx())
                    lineTo(12.dp.toPx(), 8.dp.toPx()); lineTo(12.dp.toPx(), 18.dp.toPx())
                    lineTo(8.dp.toPx(), 18.dp.toPx()); lineTo(8.dp.toPx(), 8.dp.toPx()); close()
                }
                drawPath(path, color, style = st)
            }
        }
    }
}

private fun launchQuickTask(context: Context, key: String, installedApps: List<AppInfo>, isAppEnglish: Boolean = false) {
    try {
        when (key) {
            "event" -> context.startActivity(Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "alarm" -> context.startActivity(Intent(AlarmClock.ACTION_SET_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "camera" -> context.startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "voice" -> context.startActivity(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "note" -> {
                val pkg = listOf("com.samsung.android.app.notes", "com.google.android.keep", "com.microsoft.office.onenote")
                    .firstOrNull { context.packageManager.getLaunchIntentForPackage(it) != null }
                    ?: installedApps.firstOrNull { it.label.lowercase(Locale.ROOT).contains("note") }?.packageName
                val li = pkg?.let { context.packageManager.getLaunchIntentForPackage(it) }
                if (li != null) context.startActivity(li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else Toast.makeText(context, if (isAppEnglish) "Notes app not found" else "Notes ആപ്പ് കണ്ടില്ല", Toast.LENGTH_SHORT).show()
            }
            "contact" -> context.startActivity(Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (_: Exception) {
        Toast.makeText(context, if (isAppEnglish) "Action unavailable" else "ഈ ആക്ഷൻ ലഭ്യമല്ല", Toast.LENGTH_SHORT).show()
    }
}

private fun toggleQuickTorch(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(camId, enable)
        true
    } catch (_: Exception) { false }
}

private fun readQuickClipboardText(context: Context): String? {
    return try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    } catch (_: Exception) { null }
}

@Composable
private fun QuickPanelTuningWheel(
    count: Int,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val latestIndex by rememberUpdatedState(selectedIndex)
    var wheelPhase by remember { mutableFloatStateOf(0f) }

    val soundPlayer = remember(context) { QuickGearClickPlayer(context) }
    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    val housingShape = RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    val slotShape = RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 4.dp, bottomEnd = 4.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Active category slot dots directly above the wheel
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            for (idx in 0 until count) {
                Box(
                    modifier = Modifier
                        .size(width = if (idx == selectedIndex) 10.dp else 4.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            if (idx == selectedIndex) Color.White.copy(alpha = 0.96f)
                            else Color.White.copy(alpha = 0.34f)
                        )
                        .clickable {
                            if (idx != selectedIndex) {
                                wheelPhase += (selectedIndex - idx) * 0.55f
                                onSelectIndex(idx)
                                soundPlayer.play()
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                )
            }
        }

        // Recessed brushed-metal half-cylinder gear housing matching SS 3
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(31.dp)
                .clip(housingShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFC2C7CC),
                            Color(0xFF7B8187),
                            Color(0xFF4F5459),
                            Color(0xFF949AA1)
                        )
                    )
                )
                .border(0.7.dp, Color.White.copy(alpha = 0.55f), housingShape)
                .padding(start = 3.dp, end = 3.dp, top = 4.dp, bottom = 2.5.dp)
                .pointerInput(count) {
                    val detentPx = 26.dp.toPx()
                    var dragAccum = 0f
                    var localIdx = 0
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragAccum = 0f
                            localIdx = latestIndex
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            wheelPhase += dragAmount * 0.048f
                            dragAccum += dragAmount
                            while (dragAccum <= -detentPx) {
                                dragAccum += detentPx
                                localIdx = (localIdx + 1) % count
                                onSelectIndex(localIdx)
                                soundPlayer.play()
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            while (dragAccum >= detentPx) {
                                dragAccum -= detentPx
                                localIdx = (localIdx - 1 + count) % count
                                onSelectIndex(localIdx)
                                soundPlayer.play()
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    )
                }
                .pointerInput(count) {
                    detectTapGestures { offset ->
                        if (count <= 1) return@detectTapGestures
                        val step = when {
                            offset.x < size.width * 0.45f -> -1
                            offset.x > size.width * 0.55f -> 1
                            else -> 0
                        }
                        if (step != 0) {
                            wheelPhase -= step * 0.55f
                            val next = (latestIndex + step + count) % count
                            onSelectIndex(next)
                            soundPlayer.play()
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
        ) {
            // Deep recessed cavity
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(slotShape)
                    .background(Color(0xFF14171A))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    clipRect {
                        val w = size.width
                        val h = size.height
                        val cx = w / 2f
                        val cylRadius = w * 0.54f
                        val stepRad = (PI / 11.0).toFloat()
                        val modOffset = ((wheelPhase % stepRad) + stepRad) % stepRad

                        // Base curved cylinder metallic gradient
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color(0xFF2B2F33),
                                0.22f to Color(0xFFA2A9B0),
                                0.42f to Color(0xFFF0F4F8),
                                0.68f to Color(0xFF7D858C),
                                1.0f to Color(0xFF202428)
                            )
                        )

                        // Rolling 3D knurled vertical ridges
                        for (k in -7..7) {
                            val theta0 = k * stepRad + modOffset - stepRad * 0.5f
                            val theta1 = theta0 + stepRad * 0.46f
                            if (theta1 < -1.48f || theta0 > 1.48f) continue
                            val t0 = theta0.coerceIn(-1.48f, 1.48f)
                            val t1 = theta1.coerceIn(-1.48f, 1.48f)
                            val x0 = cx + sin(t0.toDouble()).toFloat() * cylRadius
                            val x1 = cx + sin(t1.toDouble()).toFloat() * cylRadius
                            val grooveW = (x1 - x0).coerceAtLeast(1f)
                            val facing = cos(((t0 + t1) * 0.5f).toDouble()).toFloat().coerceIn(0f, 1f)

                            drawRect(
                                color = Color(0xFF161A1D).copy(alpha = 0.76f - 0.16f * facing),
                                topLeft = Offset(x0, 0f),
                                size = Size(grooveW, h)
                            )

                            val t2 = (theta0 + stepRad).coerceIn(-1.48f, 1.48f)
                            val x2 = cx + sin(t2.toDouble()).toFloat() * cylRadius
                            val ridgeW = (x2 - x1).coerceAtLeast(0.5f)
                            drawRect(
                                color = Color.White.copy(alpha = 0.15f + 0.55f * facing),
                                topLeft = Offset(x1, h * 0.16f),
                                size = Size(ridgeW, h * 0.54f)
                            )
                        }

                        // Curved side falloff shadows inside housing
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.72f),
                                0.17f to Color.Black.copy(alpha = 0.18f),
                                0.50f to Color.Transparent,
                                0.83f to Color.Black.copy(alpha = 0.18f),
                                1.0f to Color.Black.copy(alpha = 0.72f)
                            )
                        )

                        // Upper & lower bezel inner occlusion shadow
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.50f),
                                0.24f to Color.Transparent,
                                0.78f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.58f)
                            )
                        )
                    }
                }
            }

            // Center detent notch marker on top lip
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 8.dp, height = 5.dp)
            ) {
                val notch = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width / 2f, size.height)
                    close()
                }
                drawPath(notch, color = Color(0xFFFFD54F))
            }
        }
    }
}

private class QuickGearClickPlayer(context: Context) {
    private val sampleRate = 22050
    private val pcmSamples: ShortArray = buildClickSamples()
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var track: AudioTrack? = null

    private fun buildClickSamples(): ShortArray {
        val count = (sampleRate * 0.016f).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate.toFloat()
            val env1 = exp((-t * 360f).toDouble()).toFloat()
            val env2 = exp((-t * 950f).toDouble()).toFloat()
            val metallic = sin(2.0 * PI * 1950.0 * t).toFloat() * 0.55f * env1
            val tooth = sin(2.0 * PI * 4200.0 * t).toFloat() * 0.45f * env2
            val body = sin(2.0 * PI * 680.0 * t).toFloat() * 0.30f * env1
            val sample = ((metallic + tooth + body) * 0.72f).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun play() {
        try {
            val am = audioManager ?: return
            if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            if (am.getStreamVolume(AudioManager.STREAM_SYSTEM) <= 0) return

            val t = track ?: createTrack()?.also { track = it }
            if (t != null && t.state == AudioTrack.STATE_INITIALIZED) {
                if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    t.stop()
                }
                t.reloadStaticData()
                t.play()
            } else {
                am.playSoundEffect(SoundEffectConstants.CLICK)
            }
        } catch (_: Exception) {
            try {
                audioManager?.playSoundEffect(SoundEffectConstants.CLICK)
            } catch (_: Exception) {}
        }
    }

    private fun createTrack(): AudioTrack? {
        return try {
            val at = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcmSamples.size * 2)
                .build()
            at.write(pcmSamples, 0, pcmSamples.size)
            at
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        try {
            track?.release()
        } catch (_: Exception) {}
        track = null
    }
}
