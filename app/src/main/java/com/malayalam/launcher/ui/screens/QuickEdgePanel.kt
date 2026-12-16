package com.malayalam.launcher.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import java.util.Locale

@Composable
fun BoxScope.QuickEdgePanelOverlay(
    repository: AppRepository,
    installedApps: List<AppInfo>,
    isOpen: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onOpenAllApps: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current
    val isMalayalam = remember(isOpen) { repository.isDrawerMalayalam() }

    var panelPackages by remember(installedApps) {
        mutableStateOf(repository.getQuickPanelPackages(installedApps))
    }
    var isEditing by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val panelApps = remember(installedApps, panelPackages) {
        panelPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }
        }
    }

    if (isOpen) {
        BackHandler {
            if (isEditing) {
                isEditing = false
            } else {
                onClose()
            }
        }
    }

    if (!isOpen) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(24.dp)
                .height(86.dp)
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        if (dragAmount > 10f) {
                            onOpen()
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpen
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Surface(
                shape = RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp),
                color = palette.accent.copy(alpha = 0.42f),
                border = BorderStroke(1.dp, palette.textPrimary.copy(alpha = 0.20f)),
                modifier = Modifier
                    .width(4.5.dp)
                    .height(68.dp)
            ) {}
        }
    }

    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.26f))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        if (dragAmount < -18f) {
                            isEditing = false
                            onClose()
                        }
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    isEditing = false
                    onClose()
                }
        )
    }
    AnimatedVisibility(
        visible = isOpen,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it }),
        modifier = Modifier
            .align(Alignment.CenterStart)
            .fillMaxHeight()
    ) {
        Surface(
            shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
            color = palette.cardSurface,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, palette.divider),
            modifier = Modifier
                .width(102.dp)
                .fillMaxHeight()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        if (dragAmount < -18f) {
                            isEditing = false
                            onClose()
                        }
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ത്വരിത\nഗമന\nജാലകം",
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp)
                )

                HorizontalDivider(
                    color = palette.divider,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (isEditing) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.accentSoft,
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = if (isMalayalam) "എഡിറ്റ്" else "Edit",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(panelApps, key = { _, app -> app.packageName }) { index, app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (!isEditing) {
                                        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                                        if (intent != null) {
                                            repository.recordRecentApp(app.packageName)
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                            onClose()
                                        }
                                    }
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.background,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val bmp = remember(app.packageName) {
                                            try {
                                                app.icon?.toBitmap(72, 72)?.asImageBitmap()
                                            } catch (_: Exception) {
                                                null
                                            }
                                        }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }

                                if (isEditing) {
                                    Surface(
                                        onClick = {
                                            val updated = panelPackages.filterNot { it == app.packageName }
                                            panelPackages = updated
                                            repository.saveQuickPanelPackages(updated)
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isMalayalam) app.malayalamLabel else app.label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (isEditing) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    if (index > 0) {
                                        Surface(
                                            onClick = {
                                                val list = panelPackages.toMutableList()
                                                val item = list.removeAt(index)
                                                list.add(index - 1, item)
                                                panelPackages = list
                                                repository.saveQuickPanelPackages(list)
                                            },
                                            shape = CircleShape,
                                            color = palette.accentSoft,
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.KeyboardArrowUp,
                                                    contentDescription = "Move Up",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (index < panelApps.lastIndex) {
                                        Surface(
                                            onClick = {
                                                val list = panelPackages.toMutableList()
                                                val item = list.removeAt(index)
                                                list.add(index + 1, item)
                                                panelPackages = list
                                                repository.saveQuickPanelPackages(list)
                                            },
                                            shape = CircleShape,
                                            color = palette.accentSoft,
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                                    contentDescription = "Move Down",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "quick_panel_add_section") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val dotColor = palette.textSecondary.copy(alpha = 0.45f)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .height(2.dp)
                            ) {
                                drawLine(
                                    color = dotColor,
                                    start = Offset(0f, size.height / 2f),
                                    end = Offset(size.width, size.height / 2f),
                                    strokeWidth = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Surface(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                color = palette.accentSoft,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Add App",
                                        tint = palette.accent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isMalayalam) "ചേർക്കുക" else "Add",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            isEditing = false
                            onOpenAllApps()
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        val gridDotColor = palette.textPrimary
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val r = 1.8.dp.toPx()
                            val step = size.width / 4f
                            for (row in 1..3) {
                                for (col in 1..3) {
                                    drawCircle(
                                        color = gridDotColor,
                                        radius = r,
                                        center = Offset(step * col, step * row)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { isEditing = !isEditing },
                        shape = CircleShape,
                        color = if (isEditing) palette.accent else Color.Transparent,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isEditing) Icons.Outlined.Check else Icons.Outlined.Edit,
                                contentDescription = if (isEditing) "Done" else "Edit",
                                tint = if (isEditing) palette.badgeText else palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var query by remember { mutableStateOf("") }
        val availableToAdd = remember(installedApps, panelPackages, query) {
            installedApps.filter { app ->
                app.packageName !in panelPackages && (
                    query.isBlank() ||
                        app.label.lowercase(Locale.ROOT).contains(query.trim().lowercase(Locale.ROOT)) ||
                        app.malayalamLabel.contains(query.trim())
                    )
            }
        }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = palette.cardSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isMalayalam) "Quick Panel-ലേക്ക് ആപ്പ് ചേർക്കുക" else "Add App to Quick Panel",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = if (isMalayalam) "ആപ്പ് തിരയുക..." else "Search app...",
                                fontSize = 13.sp,
                                color = palette.textSecondary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    items(availableToAdd, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val updated = panelPackages + app.packageName
                                    panelPackages = updated
                                    repository.saveQuickPanelPackages(updated)
                                    showAddDialog = false
                                }
                                .padding(vertical = 9.dp, horizontal = 4.dp),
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
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                            Text(
                                text = "${app.label} (${app.malayalamLabel})",
                                fontSize = 14.sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Close", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
