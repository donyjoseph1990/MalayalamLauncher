package com.malayalam.launcher.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malayalam.launcher.model.AppGroup
import com.malayalam.launcher.model.InstalledApp
import com.malayalam.launcher.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsDrawer(
    allApps: List<InstalledApp>,
    autoFocusSearch: Boolean,
    onClose: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onUninstallApp: (InstalledApp) -> Unit
) {
    BackHandler {
        onClose()
    }

    var query by remember { mutableStateOf("") }
    var selectedAppForOptions by remember { mutableStateOf<InstalledApp?>(null) }
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }

    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            focusRequester.requestFocus()
        }
    }

    val filteredApps = remember(allApps, query) {
        if (query.isBlank()) {
            allApps
        } else {
            val q = query.trim().lowercase()
            allApps.filter {
                it.displayName.lowercase().contains(q) || it.englishName.lowercase().contains(q)
            }
        }
    }

    val groupedApps = remember(filteredApps) {
        filteredApps
            .groupBy { it.groupLetter }
            .map { (letter, apps) -> AppGroup(letter, apps) }
    }

    val availableLetters = remember(groupedApps) {
        groupedApps.map { it.letter }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 18.dp, end = 34.dp, top = 16.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All apps",
                    style = MaterialTheme.typography.headlineLarge,
                    color = InkPrimary
                )
                Text(
                    text = "${filteredApps.size}",
                    fontSize = 15.sp,
                    color = InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(groupedApps, key = { it.letter }) { group ->
                    AppLetterGroupCard(
                        group = group,
                        onAppClick = onLaunchApp,
                        onAppLongClick = { selectedAppForOptions = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(SearchSurface)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )

                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkSecondary
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = InkPrimary,
                            fontSize = 16.sp
                        ),
                        cursorBrush = SolidColor(AmberAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (availableLetters.isNotEmpty()) {
            var scrubberHeightPx by remember { mutableIntStateOf(1) }

            fun scrubToOffset(yOffset: Float) {
                val fraction = (yOffset / scrubberHeightPx.toFloat()).coerceIn(0f, 0.999f)
                val index = (fraction * availableLetters.size).toInt().coerceIn(0, availableLetters.lastIndex)
                val targetLetter = availableLetters[index]
                activeScrubLetter = targetLetter
                coroutineScope.launch {
                    listState.scrollToItem(index)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp, top = 76.dp, bottom = 76.dp)
                    .width(24.dp)
                    .fillMaxHeight()
                    .onSizeChanged { scrubberHeightPx = it.height.coerceAtLeast(1) }
                    .pointerInput(availableLetters) {
                        detectTapGestures { offset ->
                            scrubToOffset(offset.y)
                            activeScrubLetter = null
                        }
                    }
                    .pointerInput(availableLetters) {
                        detectVerticalDragGestures(
                            onDragStart = { offset -> scrubToOffset(offset.y) },
                            onVerticalDrag = { change, _ -> scrubToOffset(change.position.y) },
                            onDragEnd = { activeScrubLetter = null },
                            onDragCancel = { activeScrubLetter = null }
                        )
                    },
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                availableLetters.forEach { letter ->
                    val isSelected = activeScrubLetter == letter
                    Text(
                        text = letter,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) AmberAccent else InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        activeScrubLetter?.let { letter ->
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 48.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AmberAccent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    color = CreamBg
                )
            }
        }
    }

    selectedAppForOptions?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedAppForOptions = null },
            containerColor = CreamBg,
            title = {
                Text(
                    text = app.displayName,
                    color = InkPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Open App",
                        color = InkPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedAppForOptions = null
                                onLaunchApp(app)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                    Text(
                        text = "App Info",
                        color = InkPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedAppForOptions = null
                                onOpenAppInfo(app)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                    Text(
                        text = "Uninstall",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedAppForOptions = null
                                onUninstallApp(app)
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAppForOptions = null }) {
                    Text("Cancel", color = AmberAccent)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppLetterGroupCard(
    group: AppGroup,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit
) {
    val rows = group.apps.chunked(2)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = CardSurface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEachIndexed { rowIndex, pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (rowIndex == 0) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(AmberBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = group.letter,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AmberAccent
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(30.dp))
                        }

                        val leftApp = pair[0]
                        Text(
                            text = leftApp.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .combinedClickable(
                                    onClick = { onAppClick(leftApp) },
                                    onLongClick = { onAppLongClick(leftApp) }
                                )
                                .padding(vertical = 4.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(DividerLine)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (pair.size > 1) {
                            val rightApp = pair[1]
                            Text(
                                text = rightApp.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary,
                                textAlign = TextAlign.Start,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = { onAppClick(rightApp) },
                                        onLongClick = { onAppLongClick(rightApp) }
                                    )
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
