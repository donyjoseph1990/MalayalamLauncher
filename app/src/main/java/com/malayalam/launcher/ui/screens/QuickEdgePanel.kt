package com.malayalam.launcher.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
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
import androidx.compose.material.icons.outlined.Call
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
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.roundToInt
import kotlin.math.sin

private data class QuickPanelSpec(val id: String, val en: String, val ml: String)

private val allQuickPanelSpecs = listOf(
    QuickPanelSpec("apps", "Apps", "ആപ്പുകൾ"),
    QuickPanelSpec("people", "People", "വ്യക്തികൾ"),
    QuickPanelSpec("tasks", "Tasks", "ടാസ്ക്കുകൾ"),
    QuickPanelSpec("weather", "Weather", "കാലാവസ്ഥ"),
    QuickPanelSpec("tools", "Tools", "ടൂളുകൾ"),
    QuickPanelSpec("clipboard", "Clipboard", "ക്ലിപ്പ്"),
    QuickPanelSpec("reminders", "Reminder", "ഓർമ്മ")
)

private val panelGlassTop = Color(0xFF525654).copy(alpha = 0.62f)
private val panelGlassBottom = Color(0xFF313432).copy(alpha = 0.68f)
private val panelGlassRim = Color.White.copy(alpha = 0.22f)
private val panelTextWhite = Color.White.copy(alpha = 0.96f)
private val panelTextSoft = Color.White.copy(alpha = 0.72f)
private val panelTileBg = Color.White.copy(alpha = 0.16f)

@Composable
fun QuickEdgePanelOverlay(
    repository: AppRepository,
    installedApps: List<AppInfo>,
    isOpen: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onOpenAllApps: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current
    val isMalayalam = repository.isDrawerMalayalam()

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

    var currentCity by remember(isOpen) { mutableStateOf(repository.getCurrentCity()) }
    var weather by remember(isOpen) { mutableStateOf(WeatherState(cityName = currentCity)) }
    var weatherRefreshTick by remember { mutableIntStateOf(0) }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var torchOn by remember { mutableStateOf(false) }

    val safeIndex = activePanelIndex.coerceIn(0, (enabledPanels.size - 1).coerceAtLeast(0))
    val activePanelId = enabledPanels.getOrElse(safeIndex) { "apps" }
    val activeSpec = allQuickPanelSpecs.firstOrNull { it.id == activePanelId } ?: allQuickPanelSpecs.first()

    val panelApps = remember(installedApps, panelPackages) {
        panelPackages.mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
    }

    LaunchedEffect(isOpen, activePanelId, currentCity, weatherRefreshTick) {
        if (isOpen && activePanelId == "weather") {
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
                Toast.makeText(context, "Contact read cheyyan pattiyilla", Toast.LENGTH_SHORT).show()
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
        // S24 Ultra-style ultra-translucent slim left-edge pull handle
        if (!isOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-18).dp)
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

        // Subtle transparent tap-to-close backdrop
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

        // Floating rounded vertical smoked-glass pill matching SS 1
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(initialOffsetX = { -it - 40 }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it - 40 }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-10).dp)
                .padding(vertical = 26.dp)
                .fillMaxHeight()
        ) {
            val pillShape = RoundedCornerShape(34.dp)
            Box(
                modifier = Modifier
                    .width(94.dp)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(Brush.verticalGradient(listOf(panelGlassTop, panelGlassBottom)))
                    .border(0.8.dp, panelGlassRim, pillShape)
                    .pointerInput(enabledPanels, safeIndex) {
                        var totalDx = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDx = 0f },
                            onHorizontalDrag = { change, drag ->
                                change.consume()
                                totalDx += drag
                            },
                            onDragEnd = {
                                when {
                                    totalDx < -38f -> {
                                        if (safeIndex > 0) activePanelIndex = safeIndex - 1
                                        else { isEditing = false; onClose() }
                                    }
                                    totalDx > 38f && enabledPanels.size > 1 && safeIndex < enabledPanels.lastIndex -> {
                                        activePanelIndex = safeIndex + 1
                                    }
                                }
                            }
                        )
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isMalayalam) activeSpec.ml else activeSpec.en,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = panelTextSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (enabledPanels.size > 1) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            enabledPanels.forEachIndexed { idx, _ ->
                                Box(
                                    modifier = Modifier
                                        .size(if (idx == safeIndex) 6.dp else 4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx == safeIndex) panelTextWhite
                                            else Color.White.copy(alpha = 0.32f)
                                        )
                                        .clickable { activePanelIndex = idx; isEditing = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    AnimatedContent(
                        targetState = activePanelId,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "quickPanelSwitch",
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { panelId ->
                        when (panelId) {
                            "apps" -> QuickAppsBody(
                                panelApps = panelApps,
                                isMalayalam = isMalayalam,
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
                                onAddClick = { showAddAppDialog = true }
                            )
                            "people" -> QuickPeopleBody(
                                people = people,
                                isMalayalam = isMalayalam,
                                isEditing = isEditing,
                                onCall = { person ->
                                    try {
                                        val i = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${person.phone}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(i)
                                        onClose()
                                    } catch (_: Exception) {}
                                },
                                onRemove = { id ->
                                    val updated = people.filterNot { it.id == id }
                                    people = updated
                                    repository.saveQuickPanelPeople(updated)
                                },
                                onAddClick = { showAddPersonDialog = true }
                            )
                            "tasks" -> QuickTasksBody(
                                context = context,
                                installedApps = installedApps,
                                isMalayalam = isMalayalam,
                                onLaunched = onClose
                            )
                            "weather" -> QuickWeatherBody(
                                weather = weather,
                                isMalayalam = isMalayalam,
                                onRefresh = { weatherRefreshTick++ },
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
                                isMalayalam = isMalayalam,
                                onToggleTorch = {
                                    val next = !torchOn
                                    if (toggleQuickTorch(context, next)) torchOn = next
                                    else Toast.makeText(context, "Flashlight labhyamalla", Toast.LENGTH_SHORT).show()
                                }
                            )
                            "clipboard" -> QuickClipboardBody(
                                items = clipItems,
                                isMalayalam = isMalayalam,
                                isEditing = isEditing,
                                onRefresh = {
                                    val latest = readQuickClipboardText(context)
                                    if (!latest.isNullOrBlank()) {
                                        val updated = (listOf(latest) + clipItems).distinct().take(12)
                                        clipItems = updated
                                        repository.saveQuickPanelClipboard(updated)
                                    } else {
                                        Toast.makeText(context, "Clipboard empty aanu", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCopy = { text ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Copied", text))
                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                },
                                onRemove = { text ->
                                    val updated = clipItems.filterNot { it == text }
                                    clipItems = updated
                                    repository.saveQuickPanelClipboard(updated)
                                }
                            )
                            else -> QuickRemindersBody(
                                items = reminders,
                                isMalayalam = isMalayalam,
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
                                onAddClick = { showAddReminderDialog = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Bottom bar matching SS 1: 3x3 Grid, Panels Selector, Edit Pencil
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).clickable {
                                isEditing = false
                                onOpenAllApps()
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            QuickDotsGridIcon(panelTextWhite)
                        }

                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).clickable {
                                isEditing = false
                                showPanelsSelector = true
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            QuickPanelsStackIcon(panelTextWhite)
                        }

                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(if (isEditing) Color.White.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable { isEditing = !isEditing },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Outlined.Check else Icons.Outlined.Edit,
                                contentDescription = "Edit",
                                tint = panelTextWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPanelsSelector) {
        PanelsSelectorModal(
            enabledPanels = enabledPanels,
            isMalayalam = isMalayalam,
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
            onDismiss = { showPanelsSelector = false }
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
                    Text(if (isMalayalam) "ആപ്പ് ചേർക്കുക" else "Add App", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(if (isMalayalam) "തിരയുക..." else "Search app...", fontSize = 13.sp, color = palette.textSecondary) },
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = panelPackages + app.packageName
                                    panelPackages = updated
                                    repository.saveQuickPanelPackages(updated)
                                    showAddAppDialog = false
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val bmp = remember(app.packageName) {
                                try { app.icon?.toBitmap(96, 96)?.asImageBitmap() } catch (_: Exception) { null }
                            }
                            if (bmp != null) {
                                Image(bmp, app.label, Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(if (isMalayalam) app.malayalamLabel else app.label, fontSize = 14.sp, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) { Text("Close", color = palette.accent) }
            }
        )
    }

    if (showAddPersonDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPersonDialog = false },
            containerColor = palette.cardSurface,
            title = { Text(if (isMalayalam) "വ്യക്തിയെ ചേർക്കുക" else "Add Contact", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            try {
                                contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                            } catch (_: Exception) {
                                Toast.makeText(context, "Contacts app labhyamalla", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Person, null, tint = palette.badgeText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isMalayalam) "Contacts-ൽ നിന്ന് തിരഞ്ഞെടുക്കുക" else "Pick from Contacts", color = palette.badgeText, fontSize = 13.sp)
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, singleLine = true, label = { Text("Phone number") }, modifier = Modifier.fillMaxWidth())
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
                }) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddPersonDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showAddReminderDialog) {
        var text by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("Today") }
        AlertDialog(
            onDismissRequest = { showAddReminderDialog = false },
            containerColor = palette.cardSurface,
            title = { Text(if (isMalayalam) "പുതിയ ഓർമ്മക്കുറിപ്പ്" else "Add Reminder", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Reminder") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Today", "Tomorrow", "Upcoming").forEach { tag ->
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
                }) { Text("Save", color = palette.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddReminderDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun QuickAppsBody(
    panelApps: List<AppInfo>,
    isMalayalam: Boolean,
    isEditing: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (Int, Int) -> Unit,
    onAddClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(panelApps, key = { _, app -> app.packageName }) { index, app ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { if (!isEditing) onLaunch(app) }
                    .padding(vertical = 2.dp)
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    val bmp = remember(app.packageName) {
                        try { app.icon?.toBitmap(108, 108)?.asImageBitmap() } catch (_: Exception) { null }
                    }
                    if (bmp != null) {
                        Image(bmp, app.label, Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)))
                    }
                    if (isEditing) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD93025))
                                .clickable { onRemove(app.packageName) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Close, "Remove", tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (isMalayalam) app.malayalamLabel else app.label,
                    fontSize = 10.sp,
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
                                modifier = Modifier.size(20.dp).clip(CircleShape).background(panelTileBg).clickable { onMove(index, index - 1) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
                        }
                        if (index < panelApps.lastIndex) {
                            Box(
                                modifier = Modifier.size(20.dp).clip(CircleShape).background(panelTileBg).clickable { onMove(index, index + 1) },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Outlined.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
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
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(panelTileBg).clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Add, "Add", tint = panelTextWhite, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.height(3.dp))
                Text(if (isMalayalam) "ചേർക്കുക" else "Add", fontSize = 10.sp, color = panelTextSoft, maxLines = 1)
            }
        }
    }
}

@Composable
private fun QuickPeopleBody(
    people: List<QuickPanelPerson>,
    isMalayalam: Boolean,
    isEditing: Boolean,
    onCall: (QuickPanelPerson) -> Unit,
    onRemove: (String) -> Unit,
    onAddClick: () -> Unit
) {
    val avatarColors = listOf(Color(0xFF4F81BD), Color(0xFFC0504D), Color(0xFF54A876), Color(0xFFD4942A), Color(0xFF8064A2))
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(people, key = { _, p -> p.id }) { idx, person ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().clickable { if (!isEditing) onCall(person) }
            ) {
                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(avatarColors[idx % avatarColors.size]),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(person.name.take(1).uppercase(Locale.ROOT), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    if (isEditing) {
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Color(0xFFD93025)).clickable { onRemove(person.id) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Outlined.Close, null, tint = Color.White, modifier = Modifier.size(11.dp)) }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(person.name, fontSize = 10.sp, color = panelTextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Add, "Add", tint = panelTextWhite, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.height(3.dp))
                Text(if (isMalayalam) "ചേർക്കുക" else "Add", fontSize = 10.sp, color = panelTextSoft)
            }
        }
    }
}

@Composable
private fun QuickTasksBody(
    context: Context,
    installedApps: List<AppInfo>,
    isMalayalam: Boolean,
    onLaunched: () -> Unit
) {
    val tasks = listOf(
        Triple("event", if (isMalayalam) "ഇവന്റ്" else "Event", Color(0xFF2EA396)),
        Triple("alarm", if (isMalayalam) "അലാറം" else "Alarm", Color(0xFFF2A900)),
        Triple("camera", if (isMalayalam) "ക്യാമറ" else "Camera", Color(0xFF6B7CFF)),
        Triple("voice", if (isMalayalam) "വോയ്സ്" else "Voice", Color(0xFFE53935)),
        Triple("note", if (isMalayalam) "നോട്ട്" else "Note", Color(0xFFF5C443)),
        Triple("contact", if (isMalayalam) "കോൺടാക്റ്റ്" else "Contact", Color(0xFFD84315))
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tasks, key = { it.first }) { (key, label, dot) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                    launchQuickTask(context, key, installedApps)
                    onLaunched()
                }.padding(vertical = 2.dp)
            ) {
                Box(modifier = Modifier.size(46.dp)) {
                    Box(
                        modifier = Modifier.size(42.dp).align(Alignment.Center).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.90f)),
                        contentAlignment = Alignment.Center
                    ) {
                        when (key) {
                            "event" -> Icon(Icons.Outlined.DateRange, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(22.dp))
                            "alarm" -> QuickSimpleBadgeIcon("alarm", Color(0xFF1F2A2A))
                            "camera" -> QuickSimpleBadgeIcon("camera", Color(0xFF1F2A2A))
                            "voice" -> QuickSimpleBadgeIcon("mic", Color(0xFF1F2A2A))
                            "note" -> Icon(Icons.Outlined.Edit, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(20.dp))
                            else -> Icon(Icons.Outlined.Person, null, tint = Color(0xFF1F2A2A), modifier = Modifier.size(22.dp))
                        }
                    }
                    Box(modifier = Modifier.size(14.dp).align(Alignment.BottomEnd).clip(CircleShape).background(dot).border(1.dp, Color.White, CircleShape))
                }
                Spacer(Modifier.height(3.dp))
                Text(label, fontSize = 10.sp, color = panelTextWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun QuickWeatherBody(
    weather: WeatherState,
    isMalayalam: Boolean,
    onRefresh: () -> Unit,
    onOpenWeather: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().clickable(onClick = onOpenWeather).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Outlined.LocationOn, null, tint = panelTextSoft, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(2.dp))
        Text(weather.cityName, fontSize = 11.sp, color = panelTextWhite, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        QuickWeatherCanvasIcon(weather.condition)
        Spacer(Modifier.height(10.dp))
        Text(weather.tempC, fontSize = 28.sp, fontWeight = FontWeight.Light, color = panelTextWhite)
        Spacer(Modifier.height(4.dp))
        Text(weather.condition, fontSize = 10.sp, color = panelTextSoft, maxLines = 2, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onRefresh),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Refresh, null, tint = panelTextWhite, modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(if (isMalayalam) "തുറക്കാം" else "Tap", fontSize = 9.sp, color = panelTextSoft)
    }
}

@Composable
private fun QuickToolsBody(
    azimuthDeg: Float,
    torchOn: Boolean,
    isMalayalam: Boolean,
    onToggleTorch: () -> Unit
) {
    val dir = when (((azimuthDeg + 22.5f) / 45f).toInt() % 8) {
        0 -> "N"; 1 -> "NE"; 2 -> "E"; 3 -> "SE"; 4 -> "S"; 5 -> "SW"; 6 -> "W"; else -> "NW"
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Box(modifier = Modifier.size(78.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 4.dp.toPx()
                drawCircle(Color.White.copy(alpha = 0.25f), r, c, style = Stroke(1.5.dp.toPx()))
                drawCircle(Color(0xFF4F8CFF), r - 5.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                for (i in 0 until 24) {
                    val ang = ((i * 15f) - azimuthDeg - 90f) * PI / 180.0
                    val inner = if (i % 6 == 0) r - 9.dp.toPx() else r - 5.dp.toPx()
                    val tickCol = if (i == 0) Color(0xFFFF5252) else Color.White.copy(alpha = 0.55f)
                    drawLine(
                        color = tickCol,
                        start = Offset(c.x + (cos(ang) * inner).toFloat(), c.y + (sin(ang) * inner).toFloat()),
                        end = Offset(c.x + (cos(ang) * r).toFloat(), c.y + (sin(ang) * r).toFloat()),
                        strokeWidth = if (i == 0) 2.5.dp.toPx() else 1.dp.toPx()
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(dir, fontSize = 10.sp, color = Color(0xFF8DB5FF), fontWeight = FontWeight.Bold)
                Text("${azimuthDeg.roundToInt()}°", fontSize = 17.sp, color = panelTextWhite, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (torchOn) Color(0xFFF5C443) else panelTileBg)
                    .clickable(onClick = onToggleTorch),
                contentAlignment = Alignment.Center
            ) { QuickSimpleBadgeIcon("torch", if (torchOn) Color(0xFF1F1F1F) else panelTextWhite) }
            Spacer(Modifier.height(5.dp))
            Text(
                text = if (torchOn) (if (isMalayalam) "ഓൺ" else "ON") else (if (isMalayalam) "ടോർച്ച്" else "Torch"),
                fontSize = 10.sp,
                color = panelTextWhite
            )
        }
    }
}

@Composable
private fun QuickClipboardBody(
    items: List<String>,
    isMalayalam: Boolean,
    isEditing: Boolean,
    onRefresh: () -> Unit,
    onCopy: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = panelTileBg,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onRefresh)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Refresh, null, tint = panelTextWhite, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (isMalayalam) "എടുക്കൂ" else "Paste", fontSize = 10.sp, color = panelTextWhite)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (items.isEmpty()) {
                item {
                    Text(if (isMalayalam) "ശൂന്യമാണ്" else "Empty", fontSize = 10.sp, color = panelTextSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 20.dp))
                }
            }
            items(items, key = { it }) { snippet ->
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(panelTileBg).clickable {
                        if (isEditing) onRemove(snippet) else onCopy(snippet)
                    }.padding(7.dp)
                ) {
                    Text(snippet, fontSize = 10.sp, color = panelTextWhite, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    if (isEditing) {
                        Icon(Icons.Outlined.Delete, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(13.dp).align(Alignment.TopEnd))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickRemindersBody(
    items: List<QuickPanelReminder>,
    isMalayalam: Boolean,
    isEditing: Boolean,
    onToggleDone: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAddClick: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val groups = listOf("Today", "Tomorrow", "Upcoming")
        groups.forEach { grp ->
            val rows = items.filter { it.dueLabel == grp }
            if (rows.isNotEmpty()) {
                item(key = "hdr_$grp") {
                    Text(grp, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9EC0FF))
                }
                items(rows, key = { it.id }) { rem ->
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(panelTileBg).clickable {
                            if (isEditing) onRemove(rem.id) else onToggleDone(rem.id)
                        }.padding(7.dp)
                    ) {
                        Text(
                            text = rem.text,
                            fontSize = 10.sp,
                            color = if (rem.isDone) panelTextSoft else panelTextWhite,
                            textDecoration = if (rem.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isEditing) {
                            Icon(Icons.Outlined.Close, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(13.dp).align(Alignment.TopEnd))
                        }
                    }
                }
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(panelTileBg).clickable(onClick = onAddClick),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Add, "Add", tint = panelTextWhite, modifier = Modifier.size(18.dp)) }
                Spacer(Modifier.height(2.dp))
                Text(if (isMalayalam) "ചേർക്കുക" else "Add", fontSize = 9.sp, color = panelTextSoft)
            }
        }
    }
}

@Composable
private fun PanelsSelectorModal(
    enabledPanels: List<String>,
    isMalayalam: Boolean,
    accentColor: Color,
    onTogglePanel: (String) -> Unit,
    onEditApps: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)).systemBarsPadding().padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isMalayalam) "‹  പാനലുകൾ" else "‹  Panels", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.clickable(onClick = onDismiss))
                TextButton(onClick = onDismiss) { Text("Done", color = accentColor, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color(0xFF18191C)).padding(vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    allQuickPanelSpecs.forEach { spec ->
                        val checked = spec.id in enabledPanels
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(88.dp).clickable { onTogglePanel(spec.id) }
                        ) {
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
                            Text(if (isMalayalam) spec.ml else spec.en, fontSize = 13.sp, color = Color.White, maxLines = 1)
                            Spacer(Modifier.height(14.dp))
                            Box(
                                modifier = Modifier.width(82.dp).height(340.dp).clip(RoundedCornerShape(28.dp)).background(Color(0xFF040404)).padding(10.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                PanelMiniPreview(spec.id)
                            }
                            if (spec.id == "apps") {
                                Spacer(Modifier.height(10.dp))
                                Text("Edit", fontSize = 13.sp, color = Color(0xFF6EA1FF), fontWeight = FontWeight.Medium, modifier = Modifier.clickable(onClick = onEditApps))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = if (isMalayalam) "വേണ്ട പാനലുകൾ tick (✓) ചെയ്ത് തിരഞ്ഞെടുക്കാം. Quick panel-ൽ ഇടത്തോട്ട്/വലത്തോട്ട് swipe ചെയ്ത് മാറാം."
                else "Check the panels you want. Swipe left/right inside the Quick Panel to switch.",
                fontSize = 12.sp,
                color = Color(0xFFA0A3A8),
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun PanelMiniPreview(panelId: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
        when (panelId) {
            "apps" -> {
                listOf(Color(0xFFFF8F00), Color(0xFF4CAF50)).forEach { Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(it)) }
                Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                    drawLine(Color.Gray, Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f), 0f))
                }
                listOf(Color(0xFFE53935), Color(0xFFE91E63), Color(0xFF6C4DFF), Color(0xFF9E9E9E)).forEach { Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(it)) }
            }
            "people" -> {
                listOf(Color(0xFF4F81BD), Color(0xFFC0504D), Color(0xFF54A876), Color(0xFFD4942A), Color(0xFF8064A2), Color(0xFF607D8B)).forEach {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(it))
                }
            }
            "tasks" -> {
                listOf(Color(0xFF2EA396), Color(0xFFF2A900), Color(0xFF6B7CFF), Color(0xFFE53935), Color(0xFFF5C443)).forEach { dot ->
                    Box(Modifier.size(34.dp)) {
                        Box(Modifier.size(30.dp).align(Alignment.Center).clip(RoundedCornerShape(10.dp)).background(Color.White))
                        Box(Modifier.size(11.dp).align(Alignment.BottomEnd).clip(CircleShape).background(dot))
                    }
                }
            }
            "weather" -> {
                Spacer(Modifier.height(16.dp))
                Icon(Icons.Outlined.LocationOn, null, tint = Color.White, modifier = Modifier.size(14.dp))
                Box(Modifier.width(38.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF333333)))
                Spacer(Modifier.height(10.dp))
                QuickWeatherCanvasIcon("Partly Cloudy")
                Text("23°", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Light)
                Box(Modifier.width(44.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF333333)))
            }
            "tools" -> {
                Spacer(Modifier.height(36.dp))
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(Color(0xFF4F8CFF), size.minDimension / 2f - 2.dp.toPx(), style = Stroke(2.dp.toPx()))
                    }
                    Text("330°", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
                Box(Modifier.width(38.dp).height(18.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF333333)))
            }
            "clipboard" -> {
                listOf(Color(0xFF1E88E5), Color(0xFF43A047), Color(0xFF5E35B1)).forEach {
                    Box(Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(10.dp)).background(it.copy(alpha = 0.72f)))
                }
            }
            else -> {
                Text("Today", fontSize = 9.sp, color = Color.White, modifier = Modifier.fillMaxWidth())
                repeat(3) {
                    Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF222428)))
                }
                Text("Upcoming", fontSize = 9.sp, color = Color.White, modifier = Modifier.fillMaxWidth())
                repeat(2) {
                    Box(Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF222428)))
                }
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
        drawCircle(Color(0xFFFFB300), radius = 9.dp.toPx(), center = Offset(size.width * 0.48f, size.height * 0.40f))
        if (cond.contains("cloud") || cond.contains("rain") || cond.contains("fog")) {
            drawRoundRect(Color.White, Offset(4.dp.toPx(), 15.dp.toPx()), Size(26.dp.toPx(), 12.dp.toPx()), CornerRadius(6.dp.toPx()))
            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(14.dp.toPx(), 16.dp.toPx()))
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

private fun launchQuickTask(context: Context, key: String, installedApps: List<AppInfo>) {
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
                else Toast.makeText(context, "Notes app kandilla", Toast.LENGTH_SHORT).show()
            }
            "contact" -> context.startActivity(Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Ee action support cheyyunna app illa", Toast.LENGTH_SHORT).show()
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
    } catch (_: Exception) {
        false
    }
}

private fun readQuickClipboardText(context: Context): String? {
    return try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount <= 0) return null
        clip.getItemAt(0).coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}
