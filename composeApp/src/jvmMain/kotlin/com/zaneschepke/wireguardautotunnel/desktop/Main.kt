package com.zaneschepke.wireguardautotunnel.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InstallDesktop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import co.touchlab.kermit.CommonWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.platformLogWriter
import com.dokar.sonner.TextToastAction
import com.dokar.sonner.Toast
import com.dokar.sonner.ToastType
import com.dokar.sonner.Toaster
import com.dokar.sonner.ToasterDefaults
import com.dokar.sonner.rememberToasterState
import com.wgtunnel.backend.BackendLog
import com.wgtunnel.backend.LogLevel
import com.zaneschepke.wireguardautotunnel.client.data.EncryptedDataReset
import com.zaneschepke.wireguardautotunnel.client.data.model.TitleBarMode
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.data.repository.PropertiesClientCacheRepository
import com.zaneschepke.wireguardautotunnel.client.di.databaseModule
import com.zaneschepke.wireguardautotunnel.client.di.serviceModule
import com.zaneschepke.wireguardautotunnel.client.domain.model.WindowBounds
import com.zaneschepke.wireguardautotunnel.client.domain.repository.AutoTunnelSettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.ClientCacheRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.DisplaySettingsRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.GeneralSettingRepository
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository
import com.zaneschepke.wireguardautotunnel.client.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.client.service.BackendService
import com.zaneschepke.wireguardautotunnel.client.service.DaemonService
import com.zaneschepke.wireguardautotunnel.composeApp.BuildConfig
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.app_name
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.appicon
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.autolaunch_update_failed
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.dismiss
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.kill_switch_on
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.titleicon
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray_exit
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray_minimize_to_tray
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.tray_open
import com.zaneschepke.wireguardautotunnel.core.helper.FilePathsHelper
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelState
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.TunnelStatus
import com.zaneschepke.wireguardautotunnel.core.profile.AppVariant
import com.zaneschepke.wireguardautotunnel.desktop.di.viewModelModule
import com.zaneschepke.wireguardautotunnel.desktop.ui.WindowIntent
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.CommandToastMessage
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.CopyCommandAction
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.DONATION_PROMPT_TOAST_ID
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.NavigateAction
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.KeyUnavailableScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.asColor
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.components.asTooltipMessage
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.TrayBadgeState
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ErrorRed
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.HealthyGreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.Heart
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ThemeConfig
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.WGTunnelTheme
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.WarningAmber
import com.zaneschepke.wireguardautotunnel.desktop.util.TrayHost
import com.zaneschepke.wireguardautotunnel.desktop.util.gpuSummary
import com.zaneschepke.wireguardautotunnel.desktop.util.isTilingWindowManager
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppViewModel
import dev.nucleusframework.application.NucleusWindow
import dev.nucleusframework.application.SingleInstanceRestoreEffect
import dev.nucleusframework.application.nucleusApplication
import dev.nucleusframework.autolaunch.AutoLaunch
import dev.nucleusframework.autolaunch.AutoLaunchConfig
import dev.nucleusframework.autolaunch.AutoLaunchResult
import dev.nucleusframework.core.runtime.Platform
import dev.nucleusframework.core.runtime.SingleInstanceManager
import dev.nucleusframework.darkmodedetector.isSystemInDarkMode
import dev.nucleusframework.energymanager.EnergyManager
import dev.nucleusframework.tray.Tray
import dev.nucleusframework.tray.utils.isMenuBarInDarkMode
import dev.nucleusframework.window.material.MaterialDecoratedWindow
import dev.nucleusframework.window.material.MaterialTitleBar
import dev.nucleusframework.window.newFullscreenControls
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.nio.file.Paths
import javax.crypto.SecretKey
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.KoinApplication
import org.koin.compose.getKoin
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.koinConfiguration
import org.orbitmvi.orbit.compose.collectAsState

private val DEFAULT_WINDOW_SIZE = DpSize(900.dp, 650.dp)

// The session never changes while the app runs
private val isTilingSession by lazy { isTilingWindowManager() }

private data class InitialWindowState(
    val size: DpSize,
    val position: WindowPosition,
    val placement: WindowPlacement,
)

private fun loadInitialWindowState(): InitialWindowState {
    val default =
        InitialWindowState(
            DEFAULT_WINDOW_SIZE,
            WindowPosition.PlatformDefault,
            WindowPlacement.Floating,
        )
    (val width, val height, val x, val y, val isMaximized) =
        runCatching { runBlocking { PropertiesClientCacheRepository().getWindowBounds() } }
            .getOrNull() ?: return default
    val savedRect = Rectangle(x.toInt(), y.toInt(), width.toInt(), height.toInt())
    // If the saved position doesn't land on any currently connected screen, fallback to default
    val onScreen = runCatching {
        GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any {
            it.defaultConfiguration.bounds.intersects(savedRect)
        }
    }
        .getOrDefault(true)
    if (!onScreen) return default
    return InitialWindowState(
        size = DpSize(width.dp, height.dp),
        position = WindowPosition(x.dp, y.dp),
        placement = if (isMaximized) WindowPlacement.Maximized else WindowPlacement.Floating,
    )
}

fun main(args: Array<String>) {
    // A beta build keeps its own data, lock and daemon socket.
    AppVariant.useBuiltIn(BuildConfig.VARIANT)
    Logger.setLogWriters(CommonWriter())
    AppVariant.applyProcessDefaults()
    Logger.setLogWriters(platformLogWriter())
    Logger.setTag("App")
    BackendLog.setMinLevel(
        if (AppVariant.current == AppVariant.DEBUG) LogLevel.Debug else LogLevel.Info,
    )
    Logger.i { "App variant=${AppVariant.current.id} packaged=${AppVariant.isPackaged()}" }

    // Allow variants of the app to run as single instance
    SingleInstanceManager.configuration =
        SingleInstanceManager.Configuration(
            lockFilesDir = Paths.get(FilePathsHelper.getDatabaseDir().path),
            lockIdentifier = AppVariant.current.lockIdentifier,
        )

    AutoLaunchConfig.backgroundReason = "Resume tunnels and auto-tunnel after login"
    AutoLaunch.preload()

    val wasStartedAtLogin = AutoLaunch.wasStartedAtLogin(args)

    nucleusApplication(
        args = args,
        dockIconFollowsWindows = true,
        enableSingleInstance = true,
    ) {
        // App level so the tray and login restore keep running while the window is hidden
        KoinApplication(
            configuration =
                koinConfiguration(
                    declaration = {
                        val appVersionLabel =
                            "${BuildConfig.APP_VERSION} (${AppVariant.current.id})"
                        modules(databaseModule, serviceModule(appVersionLabel), viewModelModule)
                    },
                ),
        ) {
            var nucleusWindowRef: NucleusWindow? by remember { mutableStateOf(null) }
            // A login-triggered launch should come up quietly in the tray
            var isMainWindowVisible by remember { mutableStateOf(!wasStartedAtLogin) }

            var themeConfig by remember { mutableStateOf(ThemeConfig()) }

            (val size1 = size, val position1 = position, val placement) =
                remember { loadInitialWindowState() }
            val windowState =
                rememberWindowState(
                    size = size1,
                    position = position1,
                    placement = placement,
                )

            fun bringToFront() {
                val win = nucleusWindowRef ?: return
                win.setMinimized(false)
                win.show()
                win.toFront()
                win.requestFocus()
            }

            fun handleWindowIntent(intent: WindowIntent) {
                when (intent) {
                    WindowIntent.SHOW -> {
                        isMainWindowVisible = true
                        windowState.isMinimized = false
                        bringToFront()
                    }

                    WindowIntent.HIDE -> {
                        isMainWindowVisible = false
                    }

                    WindowIntent.TOGGLE -> {
                        if (isMainWindowVisible) {
                            handleWindowIntent(WindowIntent.HIDE)
                        } else {
                            handleWindowIntent(WindowIntent.SHOW)
                        }
                    }
                }
            }

            SingleInstanceRestoreEffect { handleWindowIntent(WindowIntent.SHOW) }

            val windowScope = rememberCoroutineScope()

            // Without a tray there is no way back to a hidden window, so close quits instead.
            // Tunnels keep running in the daemon.
            fun closeWindow() {
                // Shutdown, logoff, installers and Cmd+Q also land here, and hiding would veto them
                if (isQuitting) {
                    exitApplication()
                    return
                }
                windowScope.launch {
                    if (withContext(Dispatchers.IO) { TrayHost.isAvailable() }) {
                        handleWindowIntent(WindowIntent.HIDE)
                    } else {
                        exitApplication()
                    }
                }
            }

            if (wasStartedAtLogin) {
                // The tray host can start after us at login, so give it time before falling
                // back to a minimized window.
                LaunchedEffect(Unit) {
                    repeat(10) {
                        if (withContext(Dispatchers.IO) { TrayHost.isAvailable() })
                            return@LaunchedEffect
                        delay(2_000L.milliseconds)
                    }
                    if (!isMainWindowVisible) {
                        windowState.isMinimized = true
                        isMainWindowVisible = true
                    }
                }
            }

            if (wasStartedAtLogin) {
                val settingsRepository = koinInject<GeneralSettingRepository>()
                val clientCacheRepository = koinInject<ClientCacheRepository>()
                val tunnelRepository = koinInject<TunnelRepository>()
                val tunnelCoordinator = koinInject<TunnelCoordinator>()
                val autoTunnelRepository = koinInject<AutoTunnelSettingsRepository>()
                LaunchedEffect(Unit) {
                    (val isAutoTunnelEnabled, val startOnBoot) = autoTunnelRepository.get()
                    if (startOnBoot) {
                        if (!isAutoTunnelEnabled) {
                            Logger.i { "Enabling auto-tunnel at login (startOnBoot)" }
                            autoTunnelRepository.updateAutoTunnelEnabled(true)
                        }
                        return@LaunchedEffect
                    }

                    if (!settingsRepository.flow.first().restoreTunnelOnBoot) return@LaunchedEffect
                    val id = clientCacheRepository.getLastStartedTunnelId()
                    val config = id?.let { tunnelRepository.getById(it) }
                    if (config == null) {
                        Logger.i { "Nothing to restore at login (no cached tunnel)" }
                        return@LaunchedEffect
                    }
                    Logger.i { "Restoring tunnel ${config.name} at login" }
                    tunnelCoordinator.startTunnel(config).onFailure {
                        Logger.e(it) { "Failed to restore tunnel at login" }
                    }
                }
            }

            // Read at app level as the window content doesn't run while the app starts in the tray
            val displaySettingsRepository = koinInject<DisplaySettingsRepository>()
            val trayIconAppearance by remember {
                displaySettingsRepository.flow.map { it.trayIconAppearance }
            }
                .collectAsState(TrayIconAppearance.AUTOMATIC)
            val titleBarMode by remember { displaySettingsRepository.flow.map { it.titleBar } }
                .collectAsState(TitleBarMode.AUTOMATIC)
            val showTitleBar =
                Platform.Current != Platform.Linux ||
                    when (titleBarMode) {
                        TitleBarMode.AUTOMATIC -> !isTilingSession
                        TitleBarMode.SHOW -> true
                        TitleBarMode.HIDE -> false
                    }

            val daemonService = koinInject<DaemonService>()
            val backendService = koinInject<BackendService>()
            val trayStatus by remember {
                combine(daemonService.alive, backendService.statusFlow()) {
                    alive,
                    (val killSwitchEnabled, val activeTunnels) ->
                    if (alive) activeTunnels to killSwitchEnabled
                    else emptyList<TunnelStatus>() to false
                }
            }
                .collectAsState(emptyList<TunnelStatus>() to false)
            val [trayTunnelStatuses, trayKillSwitchOn] = trayStatus
            val appIcon = painterResource(Res.drawable.appicon)
            // "WG Tunnel Beta" for beta, in the tray tooltip as well as the window.
            val appName = stringResource(Res.string.app_name) + AppVariant.current.displaySuffix
            val trayOpenLabel = stringResource(Res.string.tray_open)
            val trayMinimizeLabel = stringResource(Res.string.tray_minimize_to_tray)
            val trayExitLabel = stringResource(Res.string.tray_exit)
            val trayKillSwitchOnLabel = stringResource(Res.string.kill_switch_on)
            val trayTunnelStatus =
                trayTunnelStatuses.firstOrNull { it.state == TunnelState.FAILING }
                    ?: trayTunnelStatuses.firstOrNull {
                        it.state == TunnelState.RESOLVING_DNS ||
                            it.state == TunnelState.STOPPING ||
                            it.state == TunnelState.STARTING
                    }
                    ?: trayTunnelStatuses.firstOrNull { it.state == TunnelState.HEALTHY }
            val trayTunnelTooltip = trayTunnelStatus?.state?.asTooltipMessage()
            val trayBadgeState =
                when {
                    trayKillSwitchOn && trayTunnelStatus == null ->
                        TrayBadgeState(ErrorRed, trayKillSwitchOnLabel)
                    trayTunnelStatus == null -> null
                    else ->
                        TrayBadgeState(
                            trayTunnelStatus.state.asColor(),
                            trayTunnelTooltip.orEmpty(),
                        )
                }

            // Tray renders iconContent offscreen and only re-renders when its inputs change
            val currentTrayBadgeState by rememberUpdatedState(trayBadgeState)
            // The macOS menu bar follows the wallpaper, so it can be dark in light mode
            val isTrayBarDark =
                if (Platform.Current == Platform.MacOS) isMenuBarInDarkMode()
                else isSystemInDarkMode()
            Tray(
                iconContent = {
                    val useLightIcon =
                        when (trayIconAppearance) {
                            TrayIconAppearance.AUTOMATIC -> isTrayBarDark
                            TrayIconAppearance.LIGHT -> true
                            TrayIconAppearance.DARK -> false
                        }
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(Res.drawable.titleicon),
                            contentDescription = appName,
                            modifier = Modifier.fillMaxSize(),
                            colorFilter =
                                ColorFilter.tint(if (useLightIcon) Color.White else Color.Black),
                        )

                        currentTrayBadgeState?.let { (val iconColor, val description) ->
                            Icon(
                                imageVector = Icons.Filled.Circle,
                                contentDescription = description,
                                modifier = Modifier.size(40.dp).align(Alignment.TopEnd),
                                tint = iconColor,
                            )
                        }
                    }
                },
                tooltip = appName,
                primaryAction = { handleWindowIntent(WindowIntent.SHOW) },
            ) {
                Item(label = trayOpenLabel) { handleWindowIntent(WindowIntent.SHOW) }
                Item(label = trayMinimizeLabel) { handleWindowIntent(WindowIntent.HIDE) }
                Item(label = trayExitLabel) { exitApplication() }
            }

            WGTunnelTheme(themeConfig) {
                MaterialDecoratedWindow(
                    visible = isMainWindowVisible,
                    onCloseRequest = ::closeWindow,
                    title = appName,
                    resizable = true,
                    icon = appIcon,
                    state = windowState,
                    minimumSize = DpSize(640.dp, 480.dp),
                    nativePopupLayers = false,
                    nativeContextMenu = true,
                ) {
                    DisposableEffect(nucleusWindow) {
                        nucleusWindowRef = nucleusWindow
                        onDispose { nucleusWindowRef = null }
                    }

                    val density = LocalDensity.current
                    LaunchedEffect(density.density) {
                        Logger.i {
                            "Tao window density=${density.density} fontScale=${density.fontScale}"
                        }
                    }
                    LaunchedEffect(Unit) {
                        val gpu = withContext(Dispatchers.IO) { gpuSummary }
                        Logger.i { gpu.replace("\n", " ") }
                    }

                    val isWindowFocused by nucleusWindow.focusFlow.collectAsState()

                    LaunchedEffect(
                        windowState.isMinimized,
                        isMainWindowVisible,
                        isWindowFocused,
                    ) {
                        when {
                            !isMainWindowVisible || windowState.isMinimized -> {
                                EnergyManager.disableLightEfficiencyMode()
                                EnergyManager.enableEfficiencyMode()
                            }

                            !isWindowFocused -> {
                                EnergyManager.disableEfficiencyMode()
                                EnergyManager.enableLightEfficiencyMode()
                            }

                            else -> {
                                EnergyManager.disableEfficiencyMode()
                                EnergyManager.disableLightEfficiencyMode()
                            }
                        }
                    }

                    val toaster = rememberToasterState()

                    // Without the key every tunnel read fails, so hold the app back until it can
                    // be read rather than showing an empty, broken tunnel list.
                    val koin = getKoin()
                    var keyCheck by remember { mutableStateOf(0) }
                    var keyAvailable by remember { mutableStateOf<Boolean?>(null) }
                    LaunchedEffect(keyCheck) {
                        keyAvailable =
                            withContext(Dispatchers.IO) {
                                runCatching { koin.get<SecretKey>() }
                                    .onFailure { Logger.e(it) { "Database key unavailable" } }
                                    .isSuccess
                            }
                    }
                    val viewModel: AppViewModel = koinViewModel()
                    val uiState by viewModel.collectAsState()
                    val autoLaunchFailedLabel = stringResource(Res.string.autolaunch_update_failed)

                    // Persist window bounds so the app reopens where the user left it
                    val windowCacheRepository = koinInject<ClientCacheRepository>()
                    var lastFloatingSize by remember { mutableStateOf(windowState.size) }
                    var lastFloatingPosition by remember { mutableStateOf(windowState.position) }

                    LaunchedEffect(windowState.placement, windowState.size, windowState.position) {
                        if (windowState.placement == WindowPlacement.Floating) {
                            lastFloatingSize = windowState.size
                            lastFloatingPosition = windowState.position
                        }
                    }

                    LaunchedEffect(lastFloatingSize, lastFloatingPosition, windowState.placement) {
                        val size = lastFloatingSize
                        val position = lastFloatingPosition
                        if (!size.width.isSpecified || !size.height.isSpecified)
                            return@LaunchedEffect
                        if (position !is WindowPosition.Absolute) return@LaunchedEffect
                        // Debounce so dragging/resizing doesn't hit disk on every pixel.
                        delay(500.milliseconds)
                        windowCacheRepository.updateWindowBounds(
                            WindowBounds(
                                width = size.width.value,
                                height = size.height.value,
                                x = position.x.value,
                                y = position.y.value,
                                isMaximized = windowState.placement == WindowPlacement.Maximized,
                            ),
                        )
                    }

                    LaunchedEffect(uiState.themeConfig) { themeConfig = uiState.themeConfig }

                    // Keeps the OS registration in sync with the saved preference - not just at
                    // startup, since toggling the setting should take effect immediately.
                    LaunchedEffect(uiState.isLoaded, uiState.launchAtLogin) {
                        if (!uiState.isLoaded) return@LaunchedEffect
                        val result =
                            withContext(Dispatchers.IO) {
                                if (uiState.launchAtLogin) AutoLaunch.enable()
                                else AutoLaunch.disable()
                            }
                        if (result != AutoLaunchResult.OK && result != AutoLaunchResult.UNCHANGED) {
                            Logger.w { "AutoLaunch sync returned $result" }
                            toaster.show(Toast(autoLaunchFailedLabel, type = ToastType.Warning))
                        }
                    }

                    if (showTitleBar) {
                        MaterialTitleBar(modifier = Modifier.newFullscreenControls()) { _ ->
                            Row(
                                modifier =
                                    Modifier.align(Alignment.Start).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.titleicon),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    colorFilter =
                                        ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                                )
                                Text(
                                    text = appName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Surface(
                        modifier =
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Column {
                            when (keyAvailable) {
                                true -> App(uiState, viewModel, toaster)
                                false ->
                                    KeyUnavailableScreen(
                                        onRetry = {
                                            keyAvailable = null
                                            keyCheck++
                                        },
                                        onExit = ::exitApplication,
                                        onStartFresh = {
                                            keyAvailable = null
                                            windowScope.launch {
                                                keyAvailable =
                                                    withContext(Dispatchers.IO) {
                                                        runCatching {
                                                            koin.get<EncryptedDataReset>().clear()
                                                            koin.get<SecretKey>()
                                                            koin
                                                                .get<TunnelRepository>()
                                                                .ensureGlobalConfigExists()
                                                        }
                                                            .onFailure {
                                                                Logger.e(it) {
                                                                    "Start fresh failed"
                                                                }
                                                            }
                                                            .isSuccess
                                                    }
                                            }
                                        },
                                    )
                                null -> Unit
                            }
                            Toaster(
                                state = toaster,
                                richColors = true,
                                elevation = 1.dp,
                                shadowAmbientColor =
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                shadowSpotColor =
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                border = { BorderStroke(0.dp, Color.Transparent) },
                                background = {
                                    SolidColor(
                                        MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                                    )
                                },
                                iconSlot = { toast ->
                                    val [icon, color] =
                                        if (toast.id == DONATION_PROMPT_TOAST_ID) {
                                            Icons.Outlined.FavoriteBorder to Heart
                                        } else
                                            when (toast.type) {
                                                ToastType.Success ->
                                                    Icons.Outlined.CheckCircleOutline to
                                                        HealthyGreen
                                                ToastType.Error ->
                                                    Icons.Outlined.ErrorOutline to ErrorRed
                                                ToastType.Warning ->
                                                    Icons.Outlined.WarningAmber to WarningAmber
                                                ToastType.Normal,
                                                ToastType.Info ->
                                                    Icons.Outlined.Info to
                                                        MaterialTheme.colorScheme.onSurface
                                            }
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                },
                                messageSlot = { toast ->
                                    when (val message = toast.message) {
                                        is CommandToastMessage ->
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    message.description,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    message.command,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    modifier =
                                                        Modifier.background(
                                                                MaterialTheme.colorScheme
                                                                    .surfaceColorAtElevation(6.dp),
                                                                RoundedCornerShape(6.dp),
                                                            )
                                                            .padding(
                                                                horizontal = 8.dp,
                                                                vertical = 4.dp,
                                                            ),
                                                )
                                            }
                                        else -> ToasterDefaults.messageSlot(toast)
                                    }
                                },
                                actionSlot = { toast ->
                                    // The library's own absolute-positioned closeButton slot
                                    // overlaps this row on desktop and never receives clicks, so
                                    // the dismiss X lives here instead, as a normal Row sibling.
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        when (val action = toast.action) {
                                            is CopyCommandAction ->
                                                IconButton(
                                                    onClick = {
                                                        action.onClick(toast)
                                                        toaster.dismiss(toast.id)
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.ContentCopy,
                                                        contentDescription =
                                                            action.contentDescription,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            is NavigateAction ->
                                                IconButton(
                                                    onClick = {
                                                        action.onClick()
                                                        toaster.dismiss(toast.id)
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.InstallDesktop,
                                                        contentDescription =
                                                            action.contentDescription,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            is TextToastAction ->
                                                TextButton(
                                                    onClick = { action.onClick(toast) },
                                                    colors =
                                                        ButtonDefaults.textButtonColors(
                                                            contentColor =
                                                                MaterialTheme.colorScheme.primary,
                                                        ),
                                                    modifier = Modifier.fillMaxWidth(.25f),
                                                    contentPadding =
                                                        PaddingValues(horizontal = 12.dp),
                                                ) {
                                                    Text(
                                                        text = action.text,
                                                        fontWeight = FontWeight.Medium,
                                                        softWrap = true,
                                                        maxLines = 5,
                                                    )
                                                }
                                            else -> ToasterDefaults.actionSlot(toast)
                                        }
                                        IconButton(onClick = { toaster.dismiss(toast.id) }) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription =
                                                    stringResource(Res.string.dismiss),
                                                tint = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                },
                                contentColor = { MaterialTheme.colorScheme.onSurface },
                                shape = { RoundedCornerShape(16.dp) },
                                containerPadding = PaddingValues(48.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
