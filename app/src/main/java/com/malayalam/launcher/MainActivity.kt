package com.malayalam.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.window.DialogProperties
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.data.GitHubReleaseInfo
import com.malayalam.launcher.data.GitHubUpdater
import com.malayalam.launcher.data.InstallOutcome
import com.malayalam.launcher.data.LauncherNotificationListener
import com.malayalam.launcher.data.UpdateCheckResult
import com.malayalam.launcher.model.AppInfo
import com.malayalam.launcher.model.LauncherThemeOption
import com.malayalam.launcher.model.ShortcutMode
import com.malayalam.launcher.ui.screens.AllAppsDrawer
import com.malayalam.launcher.ui.screens.HomeScreen
import com.malayalam.launcher.ui.theme.LocalLauncherPalette
import com.malayalam.launcher.ui.theme.MalayalamLauncherTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private lateinit var repository: AppRepository
    private var defaultLauncherTick = mutableIntStateOf(0)
    private var resumeTick = mutableIntStateOf(0)
    private var isDrawerOpenState = mutableStateOf(false)
    private var showLauncherMenuState = mutableStateOf(false)

    private val defaultHomeLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        defaultLauncherTick.intValue++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = AppRepository(applicationContext)
        if (!isTaskRoot && intent?.hasCategory(Intent.CATEGORY_HOME) != true) {
            finish()
            return
        }

        if (savedInstanceState == null && intent?.hasCategory(Intent.CATEGORY_HOME) != true) {
            showLauncherMenuState.value = true
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val tick by defaultLauncherTick
            val resTick by resumeTick

            var currentTheme by remember { mutableStateOf(repository.getSelectedTheme()) }
            var currentShortcutMode by remember { mutableStateOf(repository.getShortcutMode()) }
            var isAppEnglish by remember { mutableStateOf(repository.isAppEnglish()) }
            var showLanguagePrompt by remember { mutableStateOf(!repository.isLanguagePromptShown()) }
            var installedApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
            var isDrawerOpen by isDrawerOpenState
            var showLauncherMenu by showLauncherMenuState

            var availableRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableFloatStateOf(0f) }
            var updateStatusNote by remember { mutableStateOf<String?>(null) }

            val unreadBadges by LauncherNotificationListener.unreadBadges.collectAsState()
            val isDefaultHome = remember(tick) { repository.isDefaultHomeLauncher() }

            LaunchedEffect(Unit) {
                installedApps = repository.loadInstalledApps()
                while (true) {
                    val check = GitHubUpdater.checkForUpdate(context)
                    if (check is UpdateCheckResult.UpdateAvailable) {
                        availableRelease = check.release
                        context.getSharedPreferences("malayalam_launcher_prefs", Context.MODE_PRIVATE)
                            .edit().putString("last_daily_update_check", LocalDate.now().toString()).apply()
                    }
                    delay(6 * 60 * 60 * 1000L)
                }
            }

            LaunchedEffect(resTick) {
                if (resTick > 0) installedApps = repository.loadInstalledApps()
                if (resTick > 0 && availableRelease == null) {
                    val prefs = context.getSharedPreferences("malayalam_launcher_prefs", Context.MODE_PRIVATE)
                    val todayStr = LocalDate.now().toString()
                    val lastChecked = prefs.getString("last_daily_update_check", "")
                    if (lastChecked != todayStr) {
                        val check = GitHubUpdater.checkForUpdate(context)
                        prefs.edit().putString("last_daily_update_check", todayStr).apply()
                        if (check is UpdateCheckResult.UpdateAvailable) {
                            availableRelease = check.release
                        }
                    }
                }
            }

            MalayalamLauncherTheme(themeOption = currentTheme) {
                LaunchedEffect(tick) {
                    currentTheme = repository.getSelectedTheme()
                    isAppEnglish = repository.isAppEnglish()
                }
                if (!isDrawerOpen) {
                    BackHandler(enabled = true) {
                        if (showLauncherMenu) {
                            showLauncherMenu = false
                        }
                    }
                }
                if (isDrawerOpen) {
                    AllAppsDrawer(
                        repository = repository,
                        installedApps = installedApps,
                        unreadBadges = unreadBadges,
                        onAppsReloaded = { updated -> installedApps = updated },
                        onClose = { isDrawerOpen = false },
                        isAppEnglish = isAppEnglish
                    )
                } else {
                    HomeScreen(
                        repository = repository,
                        installedApps = installedApps,
                        unreadBadges = unreadBadges,
                        shortcutMode = currentShortcutMode,
                        isDefaultHome = isDefaultHome,
                        onRequestSetDefaultHome = {
                            defaultHomeLauncher.launch(repository.buildDefaultLauncherIntent())
                        },
                        onOpenDrawer = { isDrawerOpen = true },
                        onOpenLauncherMenu = { showLauncherMenu = true },
                        isAppEnglish = isAppEnglish
                    )
                }

                if (showLauncherMenu && !showLanguagePrompt) {
                    LauncherMenuAndCreatorDialog(
                        repository = repository,
                        currentTheme = currentTheme,
                        currentShortcutMode = currentShortcutMode,
                        isAppEnglish = isAppEnglish,
                        isDefaultHome = isDefaultHome,
                        onSelectTheme = { theme ->
                            currentTheme = theme
                            repository.saveSelectedTheme(theme)
                        },
                        onSelectShortcutMode = { mode ->
                            currentShortcutMode = mode
                            repository.saveShortcutMode(mode)
                        },
                        onSelectLanguage = { eng ->
                            isAppEnglish = eng
                            repository.setAppEnglish(eng)
                        },
                        onRequestSetDefaultHome = {
                            defaultHomeLauncher.launch(repository.buildDefaultLauncherIntent())
                        },
                        onReleaseFound = { rel ->
                            showLauncherMenu = false
                            availableRelease = rel
                        },
                        onDismiss = { showLauncherMenu = false }
                    )
                }

                if (showLanguagePrompt && availableRelease == null) {
                    LanguageChoiceDialog(
                        onChooseEnglish = {
                            repository.setAppEnglish(true)
                            repository.markLanguagePromptShown()
                            isAppEnglish = true
                            showLanguagePrompt = false
                            showLauncherMenu = false
                        },
                        onKeepAsIs = {
                            repository.setAppEnglish(false)
                            repository.markLanguagePromptShown()
                            isAppEnglish = false
                            showLanguagePrompt = false
                            showLauncherMenu = false
                        }
                    )
                }

                availableRelease?.let { release ->
                    val palette = LocalLauncherPalette.current
                    val buildNum = release.tagName.substringAfterLast('.')
                    val updateHeader = "Doney's Update #$buildNum"

                    AlertDialog(
                        onDismissRequest = { },
                        properties = DialogProperties(
                            dismissOnBackPress = false,
                            dismissOnClickOutside = false
                        ),
                        containerColor = palette.cardSurface,
                        title = {
                            Column {
                                Text(
                                    text = updateHeader,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                if (release.sizeMb.isNotBlank()) {
                                    Text(
                                        text = "${release.tagName} · ${release.sizeMb}",
                                        fontSize = 12.sp,
                                        color = palette.accent
                                    )
                                }
                            }
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isAppEnglish) "This update is mandatory. Please update now to continue." else "ഈ പുതിയ അപ്‌ഡേറ്റ് നിർബന്ധമാണ് (Mandatory Update). തുടരുന്നതിന് ദയവായി ഇപ്പോൾ തന്നെ അപ്‌ഡേറ്റ് ചെയ്യുക.",
                                    fontSize = 13.sp,
                                    color = palette.textPrimary
                                )
                                if (isDownloadingUpdate) {
                                    LinearProgressIndicator(
                                        progress = { downloadProgress },
                                        color = palette.accent,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "Downloading... ${(downloadProgress * 100).toInt()}%",
                                        fontSize = 12.sp,
                                        color = palette.textSecondary
                                    )
                                }
                                updateStatusNote?.let { note ->
                                    Text(
                                        text = note,
                                        fontSize = 12.sp,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    val i = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(i)
                                }
                            ) {
                                Text("App Settings", color = palette.textSecondary)
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    isDownloadingUpdate = true
                                    updateStatusNote = null
                                    scope.launch {
                                        val outcome = GitHubUpdater.downloadAndInstallApk(
                                            context = context,
                                            release = release,
                                            onProgress = { p -> downloadProgress = p }
                                        )
                                        isDownloadingUpdate = false
                                        when (outcome) {
                                            is InstallOutcome.InstallerLaunched -> {
                                                updateStatusNote = if (isAppEnglish) "Completing installation..." else "ഇൻസ്റ്റാളേഷൻ പൂർത്തിയാക്കുക..."
                                            }
                                            is InstallOutcome.PermissionRequired -> {
                                                updateStatusNote =
                                                    "Allow 'Install unknown apps' for Malayalam Launcher, then tap Update Now again."
                                            }
                                            is InstallOutcome.Failed -> {
                                                updateStatusNote = "Error: ${outcome.reason}"
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isDownloadingUpdate) "Downloading..." else "Update Now",
                                    color = palette.badgeText
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        defaultLauncherTick.intValue++
        resumeTick.intValue++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            isDrawerOpenState.value = false
            showLauncherMenuState.value = false
        }
    }
}
@Composable
private fun LauncherMenuAndCreatorDialog(
    repository: AppRepository,
    currentTheme: LauncherThemeOption,
    currentShortcutMode: ShortcutMode,
    isAppEnglish: Boolean,
    isDefaultHome: Boolean,
    onSelectTheme: (LauncherThemeOption) -> Unit,
    onSelectShortcutMode: (ShortcutMode) -> Unit,
    onSelectLanguage: (Boolean) -> Unit,
    onRequestSetDefaultHome: () -> Unit,
    onReleaseFound: (GitHubReleaseInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalLauncherPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val creatorInfo = remember { repository.getCreatorInfo() }
    val notifPermGranted = remember { LauncherNotificationListener.isPermissionGranted(context) }
    val installedVer = remember { GitHubUpdater.getInstalledVersionName(context) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var checkMessage by remember { mutableStateOf<String?>(null) }

    var devPreviewTapCount by remember { mutableStateOf(0) }
    var showDevPreviewMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.cardSurface,
        title = {
            Text(
                text = if (isAppEnglish) "Doney's Minimalistic Launcher" else "Malayalam Launcher",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 440.dp),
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
                                text = if (isAppEnglish) "Home Launcher & Notifications" else "ഹോം ലോഞ്ചർ & നോട്ടിഫിക്കേഷൻ",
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
                    Surface(shape = RoundedCornerShape(16.dp), color = palette.background) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isAppEnglish) "Language" else "Language (\u0D2D\u0D3E\u0D37)",
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectLanguage(true) }.padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("English", fontSize = 13.sp, color = palette.textPrimary, fontWeight = if (isAppEnglish) FontWeight.Bold else FontWeight.Normal)
                                if (isAppEnglish) Text("\u2713", color = palette.accent, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectLanguage(false) }.padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAppEnglish) "Malayalam (Keep as it is)" else "\u0D07\u0D2A\u0D4D\u0D2A\u0D4B\u0D7E \u0D09\u0D33\u0D4D\u0D33\u0D24\u0D41\u0D2A\u0D4B\u0D32\u0D46 (Default)",
                                    fontSize = 13.sp, color = palette.textPrimary, fontWeight = if (!isAppEnglish) FontWeight.Bold else FontWeight.Normal
                                )
                                if (!isAppEnglish) Text("\u2713", color = palette.accent, fontWeight = FontWeight.Bold)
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
                                text = if (isAppEnglish) "Shortcut Preset" else "Shortcut Preset (ഹോം ഷോർട്ട്കട്ടുകൾ)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                            ShortcutMode.entries.forEach { mode ->
                                val selected = mode == currentShortcutMode
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectShortcutMode(mode) }
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isAppEnglish) mode.label else "${mode.label} · ${mode.malayalamLabel}",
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
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Doney's Updates (v$installedVer)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                            OutlinedButton(
                                enabled = !isCheckingUpdate,
                                onClick = {
                                    isCheckingUpdate = true
                                    checkMessage = null
                                    scope.launch {
                                        val res = GitHubUpdater.checkForUpdate(context)
                                        isCheckingUpdate = false
                                        when (res) {
                                            is UpdateCheckResult.UpdateAvailable -> {
                                                onReleaseFound(res.release)
                                            }
                                            is UpdateCheckResult.UpToDate -> {
                                                checkMessage = "✓ Latest version (v${res.currentVersion}) installed"
                                            }
                                            is UpdateCheckResult.Error -> {
                                                checkMessage = res.message
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isCheckingUpdate) "Checking Updates..." else "Check for Updates",
                                    color = palette.textPrimary,
                                    fontSize = 12.sp
                                )
                            }
                            checkMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    fontSize = 12.sp,
                                    color = palette.accent
                                )
                            }
                        }
                    }
                }

                if (showDevPreviewMenu) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = palette.background) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(text = "Seasonal Preview (Test)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                                val currentPrev = com.malayalam.launcher.ui.screens.FestivePreviewState.previewOverride
                                com.malayalam.launcher.ui.screens.FestivePhase.entries.forEach { ph ->
                                    val selected = (ph == com.malayalam.launcher.ui.screens.FestivePhase.NONE && currentPrev == null) || currentPrev == ph
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            com.malayalam.launcher.ui.screens.FestivePreviewState.previewOverride =
                                                if (ph == com.malayalam.launcher.ui.screens.FestivePhase.NONE) null else ph
                                        }.padding(vertical = 5.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = ph.label, fontSize = 13.sp, color = palette.textPrimary, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                                            Text(text = ph.scheduleHint, fontSize = 10.sp, color = palette.textSecondary)
                                        }
                                        if (selected) Text("✓", color = palette.accent, fontWeight = FontWeight.Bold)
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
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isAppEnglish) "Color Themes (5 Themes)" else "കളർ തീമുകൾ (5 Themes)",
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
                                        text = if (isAppEnglish) option.displayName else "${option.displayName} · ${option.malayalamName}",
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
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Creator Details",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent,
                                modifier = Modifier.clickable { devPreviewTapCount++; if (devPreviewTapCount >= 5) showDevPreviewMenu = true }
                            )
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
                                    text = if (isAppEnglish) "A simple, minimal home screen experience." else creatorInfo.bio,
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = palette.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun LanguageChoiceDialog(onChooseEnglish: () -> Unit, onKeepAsIs: () -> Unit) {
    val palette = LocalLauncherPalette.current
    AlertDialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        containerColor = palette.cardSurface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Choose Language", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Text("\u0D2D\u0D3E\u0D37 \u0D24\u0D3F\u0D30\u0D1E\u0D4D\u0D1E\u0D46\u0D1F\u0D41\u0D15\u0D4D\u0D15\u0D41\u0D15", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.accent)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Do you want to use the app in English or keep it as it is?\n\n\u0D07\u0D02\u0D17\u0D4D\u0D32\u0D40\u0D37\u0D3F\u0D7D \u0D09\u0D2A\u0D2F\u0D4B\u0D17\u0D3F\u0D15\u0D4D\u0D15\u0D23\u0D4B \u0D05\u0D24\u0D4B \u0D07\u0D2A\u0D4D\u0D2A\u0D4B\u0D7E \u0D09\u0D33\u0D4D\u0D33\u0D24\u0D41\u0D2A\u0D4B\u0D32\u0D46 \u0D24\u0D41\u0D1F\u0D30\u0D23\u0D4B?\n\nYou can change this anytime in \u22EE Menu.",
                    fontSize = 13.sp, color = palette.textPrimary, lineHeight = 19.sp
                )
                Button(onClick = onChooseEnglish, colors = ButtonDefaults.buttonColors(containerColor = palette.accent), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("English", color = palette.badgeText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 4.dp))
                }
                OutlinedButton(onClick = onKeepAsIs, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("\u0D07\u0D2A\u0D4D\u0D2A\u0D4B\u0D7E \u0D09\u0D33\u0D4D\u0D33\u0D24\u0D41\u0D2A\u0D4B\u0D32\u0D46 (Keep as it is)", color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        },
        confirmButton = { }
    )
}
