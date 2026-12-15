package com.malayalam.launcher

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.data.LauncherNotificationListener
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.model.CreatorInfo
import com.malayalam.launcher.model.LauncherThemeOption
import com.malayalam.launcher.ui.screens.AllAppsDrawer
import com.malayalam.launcher.ui.screens.HomeScreen
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import com.malayalam.launcher.ui.theme.MalayalamLauncherTheme

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private var defaultLauncherTick = mutableIntStateOf(0)

    private val defaultHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        defaultLauncherTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = AppRepository(applicationContext)

        val openedFromAppIcon = intent?.hasCategory(Intent.CATEGORY_HOME) != true

        setContent {
            val tick by defaultLauncherTick
            var currentTheme by remember { mutableStateOf(repository.getSelectedTheme()) }
            var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
            var isDrawerOpen by remember { mutableStateOf(false) }
            var showLauncherMenu by remember { mutableStateOf(openedFromAppIcon) }

            val unreadBadges by LauncherNotificationListener.unreadBadges.collectAsState()
            val isDefaultHome = remember(tick) { repository.isDefaultHomeLauncher() }

            LaunchedEffect(Unit) {
                installedApps = repository.loadInstalledApps()
            }

            MalayalamLauncherTheme(themeOption = currentTheme) {
                if (isDrawerOpen) {
                    AllAppsDrawer(
                        repository = repository,
                        installedApps = installedApps,
                        unreadBadges = unreadBadges,
                        onClose = { isDrawerOpen = false }
                    )
                } else {
                    HomeScreen(
                        repository = repository,
                        installedApps = installedApps,
                        unreadBadges = unreadBadges,
                        isDefaultHome = isDefaultHome,
                        onRequestSetDefaultHome = {
                            defaultHomeLauncher.launch(repository.buildDefaultLauncherIntent())
                        },
                        onOpenDrawer = { isDrawerOpen = true },
                        onOpenLauncherMenu = { showLauncherMenu = true }
                    )
                }

                if (showLauncherMenu) {
                    LauncherMenuAndCreatorDialog(
                        repository = repository,
                        currentTheme = currentTheme,
                        isDefaultHome = isDefaultHome,
                        onSelectTheme = { theme ->
                            currentTheme = theme
                            repository.saveSelectedTheme(theme)
                        },
                        onRequestSetDefaultHome = {
                            defaultHomeLauncher.launch(repository.buildDefaultLauncherIntent())
                        },
                        onDismiss = { showLauncherMenu = false }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        defaultLauncherTick.intValue++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun LauncherMenuAndCreatorDialog(
    repository: AppRepository,
    currentTheme: LauncherThemeOption,
    isDefaultHome: Boolean,
    onSelectTheme: (LauncherThemeOption) -> Unit,
    onRequestSetDefaultHome: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current

    var creatorInfo by remember { mutableStateOf(repository.getCreatorInfo()) }
    var isEditingCreator by remember { mutableStateOf(false) }

    var editName by remember(creatorInfo) { mutableStateOf(creatorInfo.name) }
    var editRole by remember(creatorInfo) { mutableStateOf(creatorInfo.role) }
    var editBio by remember(creatorInfo) { mutableStateOf(creatorInfo.bio) }
    var editContact by remember(creatorInfo) { mutableStateOf(creatorInfo.contact) }

    val notifPermGranted = remember { LauncherNotificationListener.isPermissionGranted(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = "Malayalam Launcher",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.background
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ഹോം ലോഞ്ചർ & നോട്ടിഫിക്കേഷൻ",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                            Button(
                                onClick = onRequestSetDefaultHome,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isDefaultHome) "✓ Default Launcher Active" else "Set as Default Launcher",
                                    color = palette.badgeText,
                                    fontSize = 13.sp
                                )
                            }
                            if (!notifPermGranted) {
                                OutlinedButton(
                                    onClick = {
                                        val i = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        context.startActivity(i)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Enable Unread Notification Badges",
                                        color = palette.textPrimary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.background
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "കളർ തീമുകൾ (5 Themes)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                            LauncherThemeOption.entries.forEach { option ->
                                val selected = option == currentTheme
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectTheme(option) }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${option.displayName} · ${option.malayalamName}",
                                        fontSize = 13.sp,
                                        color = palette.textPrimary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (selected) {
                                        Text("✓", color = palette.accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.background
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Creator Details",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
                                )
                                Text(
                                    text = if (isEditingCreator) "Cancel" else "+ Edit / Add",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent,
                                    modifier = Modifier.clickable {
                                        isEditingCreator = !isEditingCreator
                                    }
                                )
                            }

                            if (isEditingCreator) {
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Creator Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editRole,
                                    onValueChange = { editRole = it },
                                    label = { Text("Role / Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editBio,
                                    onValueChange = { editBio = it },
                                    label = { Text("Description / Note") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = editContact,
                                    onValueChange = { editContact = it },
                                    label = { Text("Contact / Link") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val updated = CreatorInfo(
                                            name = editName.ifBlank { "Dony Joseph" },
                                            role = editRole,
                                            bio = editBio,
                                            contact = editContact
                                        )
                                        repository.saveCreatorInfo(updated)
                                        creatorInfo = updated
                                        isEditingCreator = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save Creator Details", color = palette.badgeText)
                                }
                            } else {
                                Text(
                                    text = creatorInfo.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                if (creatorInfo.role.isNotBlank()) {
                                    Text(
                                        text = creatorInfo.role,
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                if (creatorInfo.bio.isNotBlank()) {
                                    Text(
                                        text = creatorInfo.bio,
                                        fontSize = 12.sp,
                                        color = palette.textPrimary
                                    )
                                }
                                if (creatorInfo.contact.isNotBlank()) {
                                    Text(
                                        text = creatorInfo.contact,
                                        fontSize = 12.sp,
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
