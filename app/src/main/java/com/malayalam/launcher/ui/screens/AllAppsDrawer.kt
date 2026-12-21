package com.malayalam.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.model.AppBadgeCount
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsDrawer(
    repository: AppRepository,
    installedApps: List<AppInfo>,
    unreadBadges: List<AppBadgeCount>,
    onAppsReloaded: (List<AppInfo>) -> Unit = {},
    onClose: () -> Unit,
    isAppEnglish: Boolean = false
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val searchInteractionSource = remember { MutableInteractionSource() }

    var isMalayalam by remember(isAppEnglish) {
        mutableStateOf(if (isAppEnglish) false else repository.isDrawerMalayalam())
    }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var selectedAppForOptions by remember { mutableStateOf<AppInfo?>(null) }
    var editingMalayalamApp by remember { mutableStateOf<AppInfo?>(null) }
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var recentPackages by remember { mutableStateOf(repository.getRecentAppPackages()) }

    BackHandler {
        if (isSearchFocused || searchQuery.isNotEmpty()) {
            searchQuery = ""
            isSearchFocused = false
            focusManager.clearFocus()
        } else {
            onClose()
        }
    }

    LaunchedEffect(searchInteractionSource) {
        searchInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                isSearchFocused = true
            }
        }
    }

    val unreadMap = remember(unreadBadges) {
        unreadBadges.associate { it.packageName to it.count }
    }

    val recentApps = remember(installedApps, recentPackages) {
        recentPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }
        }
    }

    val filteredApps = remember(installedApps, searchQuery, isMalayalam) {
        val base = if (searchQuery.isBlank()) {
            installedApps
        } else {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            installedApps.filter {
                it.label.lowercase(Locale.ROOT).contains(q) ||
                    it.malayalamLabel.contains(q)
            }
        }
        if (isMalayalam) {
            base.sortedBy { it.malayalamLabel }
        } else {
            base.sortedBy { it.label.lowercase(Locale.ROOT) }
        }
    }

    val groupedApps = remember(filteredApps, isMalayalam) {
        filteredApps.groupBy { app ->
            if (isMalayalam) app.malayalamGroup else app.englishGroup
        }
    }

    val groupKeys = remember(groupedApps) { groupedApps.keys.toList() }
    val showAllRecommended = isSearchFocused && searchQuery.isBlank() && recentApps.isNotEmpty()
    val showTopRecentCard = !isSearchFocused && searchQuery.isBlank() && recentApps.isNotEmpty()
    val headerOffset = if (showAllRecommended || showTopRecentCard) 1 else 0
    val launchApp: (AppInfo) -> Unit = { app ->
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            repository.recordRecentApp(app.packageName)
            recentPackages = repository.getRecentAppPackages()
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .pointerInput(Unit) {
                var dx = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dx += dragAmount.x
                    },
                    onDragEnd = {
                        if (dx > 110f) onClose()
                    }
                )
            }
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "Back to Home",
                        tint = palette.textSecondary
                    )
                }

                if (!isAppEnglish) {
                    Surface(shape = RoundedCornerShape(20.dp), color = palette.cardSurface) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            Surface(
                                onClick = {
                                    isMalayalam = true
                                    repository.setDrawerMalayalam(true)
                                },
                                shape = RoundedCornerShape(17.dp),
                                color = if (isMalayalam) palette.accent else palette.cardSurface
                            ) {
                                Text(
                                    text = "മലയാളം",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMalayalam) palette.badgeText else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    isMalayalam = false
                                    repository.setDrawerMalayalam(false)
                                },
                                shape = RoundedCornerShape(17.dp),
                                color = if (!isMalayalam) palette.accent else palette.cardSurface
                            ) {
                                Text(
                                    text = "English",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!isMalayalam) palette.badgeText else palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                } else {
                    Text("All Apps", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                }

                Spacer(modifier = Modifier.width(34.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    isSearchFocused = true
                },
                singleLine = true,
                interactionSource = searchInteractionSource,
                placeholder = {
                    Text(
                        text = if (isMalayalam) "ആപ്പുകൾ തിരയുക..." else "Search apps...",
                        fontSize = 14.sp,
                        color = palette.textSecondary
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = palette.textSecondary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty() || isSearchFocused) {
                        IconButton(onClick = {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = ""
                            } else {
                                isSearchFocused = false
                                focusManager.clearFocus()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear",
                                tint = palette.textSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (state.isFocused) {
                            isSearchFocused = true
                        }
                    }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.weight(1f)) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showAllRecommended) {
                        item(key = "recommended_all_recent") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = palette.heroCardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = if (isMalayalam) {
                                            "ശുപാർശ ചെയ്യുന്നവ · അടുത്തിടെ തുറന്നവ (${recentApps.size})"
                                        } else {
                                            "Recommended · Recently Opened (${recentApps.size})"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent
                                    )
                                    recentApps.chunked(4).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowApps.forEach { app ->
                                                RecentAppGridCell(
                                                    app = app,
                                                    isMalayalam = isMalayalam,
                                                    unread = unreadMap[app.packageName] ?: 0,
                                                    iconSize = 46.dp,
                                                    fontSize = 12.sp,
                                                    onClick = { launchApp(app) },
                                                    onLongClick = { selectedAppForOptions = app },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(4 - rowApps.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (showTopRecentCard) {
                        item(key = "top_recent_card") {
                            val topTen = recentApps.take(10)
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = palette.cardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (isMalayalam) "അടുത്തിടെ ഉപയോഗിച്ചവ" else "Recent Apps",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    topTen.chunked(5).forEach { rowApps ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowApps.forEach { app ->
                                                RecentAppGridCell(
                                                    app = app,
                                                    isMalayalam = isMalayalam,
                                                    unread = unreadMap[app.packageName] ?: 0,
                                                    iconSize = 38.dp,
                                                    fontSize = 11.sp,
                                                    onClick = { launchApp(app) },
                                                    onLongClick = { selectedAppForOptions = app },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(5 - rowApps.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    groupKeys.forEach { letter ->
                        val appsInGroup = groupedApps[letter].orEmpty()
                        item(key = "group_$letter") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = palette.cardSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = letter,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent
                                    )
                                    appsInGroup.forEach { app ->
                                        DrawerAppRow(
                                            app = app,
                                            isMalayalam = isMalayalam,
                                            unread = unreadMap[app.packageName] ?: 0,
                                            onClick = { launchApp(app) },
                                            onLongClick = { selectedAppForOptions = app }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (groupKeys.isNotEmpty() && !showAllRecommended) {
                    Column(
                        modifier = Modifier
                            .width(24.dp)
                            .fillMaxHeight()
                            .pointerInput(groupKeys, headerOffset) {
                                detectVerticalDragGestures(
                                    onDragEnd = { activeScrubLetter = null },
                                    onDragCancel = { activeScrubLetter = null },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        val ratio = (change.position.y / size.height).coerceIn(0f, 0.999f)
                                        val idx = (ratio * groupKeys.size).toInt().coerceIn(0, groupKeys.lastIndex)
                                        activeScrubLetter = groupKeys[idx]
                                        scope.launch {
                                            listState.scrollToItem(idx + headerOffset)
                                        }
                                    }
                                )
                            },
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        groupKeys.forEach { letter ->
                            Text(
                                text = letter,
                                fontSize = 11.sp,
                                fontWeight = if (activeScrubLetter == letter) FontWeight.Bold else FontWeight.Medium,
                                color = if (activeScrubLetter == letter) palette.accent else palette.textSecondary,
                                modifier = Modifier.clickable {
                                    val idx = groupKeys.indexOf(letter)
                                    if (idx >= 0) {
                                        scope.launch { listState.scrollToItem(idx + headerOffset) }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        activeScrubLetter?.let { letter ->
            Surface(
                shape = CircleShape,
                color = palette.accent,
                modifier = Modifier.align(Alignment.Center).size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.badgeText
                    )
                }
            }
        }
    }

    selectedAppForOptions?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            containerColor = palette.cardSurface,
            title = {
                Text(
                    text = if (isAppEnglish) app.label else "${app.label} (${app.malayalamLabel})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isAppEnglish) {
                        TextButton(onClick = {
                            editingMalayalamApp = app
                            selectedAppForOptions = null
                        }) {
                            Text("മലയാളം പേര് തിരുത്തുക", color = palette.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    TextButton(onClick = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${app.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        selectedAppForOptions = null
                    }) {
                        Text("App Info", color = palette.textPrimary)
                    }
                    TextButton(onClick = {
                        val intent = Intent(Intent.ACTION_DELETE).apply {
                            data = Uri.parse("package:${app.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                        selectedAppForOptions = null
                    }) {
                        Text("Uninstall", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForOptions = null }) {
                    Text("Close", color = palette.accent)
                }
            }
        )
    }

    editingMalayalamApp?.let { app ->
        var customName by remember(app) { mutableStateOf(app.malayalamLabel) }
        AlertDialog(
            onDismissRequest = { editingMalayalamApp = null },
            containerColor = palette.cardSurface,
            title = {
                Text(
                    text = "${app.label} — മലയാളം പേര്",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    repository.saveCustomMalayalamName(app.packageName, customName)
                    editingMalayalamApp = null
                    scope.launch {
                        onAppsReloaded(repository.loadInstalledApps())
                    }
                }) {
                    Text("Save", color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMalayalamApp = null }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentAppGridCell(
    app: AppInfo,
    isMalayalam: Boolean,
    unread: Int,
    iconSize: Dp,
    fontSize: TextUnit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLauncherPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier.size(iconSize + 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = remember(app.packageName) {
                try {
                    app.icon?.toBitmap(96, 96)?.asImageBitmap()
                } catch (_: Exception) {
                    null
                }
            }
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(iconSize)
                        .clip(CircleShape)
                )
            }
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                        .clip(CircleShape)
                        .background(palette.badgeBg)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unread > 99) "99+" else unread.toString(),
                        color = palette.badgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = if (isMalayalam) app.malayalamLabel else app.label,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppInfo,
    isMalayalam: Boolean,
    unread: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val bmp = remember(app.packageName) {
            try {
                app.icon?.toBitmap(64, 64)?.asImageBitmap()
            } catch (_: Exception) {
                null
            }
        }
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = app.label,
                modifier = Modifier.size(34.dp).clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = if (isMalayalam) app.malayalamLabel else app.label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (unread > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.badgeBg)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = unread.toString(),
                    color = palette.badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
