package com.malayalam.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import com.malayalam.launcher.data.AppRepository
import com.malayalam.launcher.model.InstalledApp
import com.malayalam.launcher.ui.screens.AllAppsDrawer
import com.malayalam.launcher.ui.screens.HomeScreen
import com.malayalam.launcher.ui.theme.CreamBg
import com.malayalam.launcher.ui.theme.MalayalamLauncherTheme

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private var refreshTrigger by mutableIntStateOf(0)

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshTrigger++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                CreamBg.toArgb(),
                CreamBg.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                CreamBg.toArgb(),
                CreamBg.toArgb()
            )
        )

        appRepository = AppRepository(applicationContext)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, filter)

        setContent {
            MalayalamLauncherTheme {
                var isDrawerOpen by remember { mutableStateOf(false) }
                var autoFocusSearch by remember { mutableStateOf(false) }

                val installedApps by remember(refreshTrigger) {
                    mutableStateOf(appRepository.loadInstalledApps(useMalayalamNames = true))
                }

                var worldCities by remember {
                    mutableStateOf(appRepository.getSavedWorldCities())
                }

                BackHandler(enabled = !isDrawerOpen) { }

                AnimatedContent(
                    targetState = isDrawerOpen,
                    transitionSpec = {
                        if (targetState) {
                            (slideInVertically { it / 3 } + fadeIn()) togetherWith fadeOut()
                        } else {
                            fadeIn() togetherWith (slideOutVertically { it / 3 } + fadeOut())
                        }
                    },
                    label = "LauncherTransition"
                ) { drawerVisible ->
                    if (drawerVisible) {
                        AllAppsDrawer(
                            allApps = installedApps,
                            autoFocusSearch = autoFocusSearch,
                            onClose = {
                                isDrawerOpen = false
                                autoFocusSearch = false
                            },
                            onLaunchApp = { app: InstalledApp ->
                                appRepository.launchApp(app.packageName)
                            },
                            onOpenAppInfo = { app: InstalledApp ->
                                appRepository.openAppInfo(app.packageName)
                            },
                            onUninstallApp = { app: InstalledApp ->
                                appRepository.uninstallApp(app.packageName)
                            }
                        )
                    } else {
                        HomeScreen(
                            installedApps = installedApps,
                            worldCities = worldCities,
                            availableWorldCities = appRepository.popularWorldCities,
                            onUpdateWorldCities = { updatedList ->
                                worldCities = updatedList
                                appRepository.saveWorldCities(updatedList)
                            },
                            onOpenDrawer = { focusSearch ->
                                autoFocusSearch = focusSearch
                                isDrawerOpen = true
                            },
                            onLaunchShortcut = { shortcut ->
                                appRepository.launchShortcut(
                                    shortcutId = shortcut.id,
                                    preferredPackages = shortcut.preferredPackages,
                                    fallbackAction = shortcut.fallbackAction
                                )
                            },
                            onAssignShortcut = { shortcutId, packageName ->
                                appRepository.saveCustomShortcut(shortcutId, packageName)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(packageChangeReceiver)
        } catch (_: Exception) {
        }
    }
}
