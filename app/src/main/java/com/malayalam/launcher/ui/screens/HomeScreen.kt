package com.malayalam.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private fun ShortcutItemView(
    item: ResolvedShortcut,
    iconOnLeft: Boolean,
    unreadCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val iconVector: ImageVector = when (item.iconKey) {
        "phone" -> Icons.Outlined.Call
        "messages" -> Icons.Rounded.Chat
        "browser" -> Icons.Outlined.Language
        "camera" -> Icons.Outlined.PhotoCamera
        "gallery" -> Icons.Outlined.Image
        "notepad" -> Icons.Outlined.Description
        "whatsapp" -> Icons.Outlined.ChatBubbleOutline
        "gmail" -> Icons.Outlined.Email
        "payment" -> Icons.Outlined.AccountBalanceWallet
        "facebook" -> Icons.Outlined.Public
        "youtube" -> Icons.Outlined.PlayCircleOutline
        "music" -> Icons.Outlined.MusicNote
        "instagram" -> Icons.Outlined.CameraAlt
        "maps" -> Icons.Outlined.LocationOn
        "calculator" -> Icons.Outlined.Calculate
        "calendar" -> Icons.Outlined.DateRange
        "clock" -> Icons.Outlined.AccessTime
        "settings" -> Icons.Outlined.Settings
        "files" -> Icons.Outlined.Folder
        "shopping" -> Icons.Outlined.ShoppingCart
        "terminal" -> Icons.Outlined.Code
        "add" -> Icons.Outlined.AddCircleOutline
        else -> Icons.Outlined.Apps
    }

    val textColor = if (item.isAddSlot) palette.textSecondary else palette.textPrimary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        if (iconOnLeft) {
            ShortcutIconWithBadge(
                item = item,
                iconVector = iconVector,
                unreadCount = unreadCount
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
        } else {
            Text(
                text = item.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End
            )
            Spacer(modifier = Modifier.width(10.dp))
            ShortcutIconWithBadge(
                item = item,
                iconVector = iconVector,
                unreadCount = unreadCount
            )
        }
    }
}

@Composable
private fun ShortcutIconWithBadge(
    item: ResolvedShortcut,
    iconVector: ImageVector,
    unreadCount: Int
) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier.size(32.dp),
        contentAlignment = Alignment.Center
    ) {
        val customBmp = remember(item.packageName, item.iconKey) {
            if (item.iconKey == "custom_app" && item.appIcon != null) {
                try {
                    androidx.core.graphics.drawable.toBitmap(item.appIcon, 64, 64)
                        .let { androidx.compose.ui.graphics.asImageBitmap(it) }
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }

        if (customBmp != null) {
            val monoMatrix = remember {
                androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }
            }
            androidx.compose.foundation.Image(
                bitmap = customBmp,
                contentDescription = item.title,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(monoMatrix),
                modifier = Modifier
                    .size(23.dp)
                    .clip(CircleShape)
            )
        } else {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(23.dp)
            )
        }

        if (unreadCount > 0) {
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
                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                    color = palette.badgeText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
