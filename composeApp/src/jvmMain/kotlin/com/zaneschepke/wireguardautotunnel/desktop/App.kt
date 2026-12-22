package com.zaneschepke.wireguardautotunnel.desktop

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.dokar.sonner.TextToastAction
import com.dokar.sonner.Toast
import com.dokar.sonner.ToasterState
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.auto_tunnel_active
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.collapse_rail
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.connecting_to_daemon
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.daemon_connected
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.expand_rail
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.kill_switch_on
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.syncing_with_daemon
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalToaster
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.StatusLed
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.NavigateAction
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.toast.showToast
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.tooltip.CustomTooltip
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Tab
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.functions.rememberNavBackStack
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.functions.rememberNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.AutoTunnelScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.wifi.WifiSettingsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.autotunnel.wifi.rules.WifiRulesScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.SettingsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.advanced.AdvancedScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.amnezia.GlobalAmneziaScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.AppearanceScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.details.TunnelDetailsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.display.DisplayScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.appearance.language.LanguageScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.dns.DnsSettingsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.logs.LogsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.monitoring.MonitoringScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.proxy.ProxySettingsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.settings.startup.StartupScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.support.SupportScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.support.donate.DonateScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.support.donate.crypto.AddressesScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.support.license.LicenseScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.TunnelsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker.TunnelPickerScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.ConfigScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.TunnelSettingsScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.failover.FailoverScreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.sideeffects.AppSideEffect
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.AppUiState
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.DaemonConnectionStatus
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.ErrorRed
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.HealthyGreen
import com.zaneschepke.wireguardautotunnel.desktop.ui.theme.WarningAmber
import com.zaneschepke.wireguardautotunnel.desktop.update.AppUpdater
import com.zaneschepke.wireguardautotunnel.desktop.update.UpdateState
import com.zaneschepke.wireguardautotunnel.desktop.util.asTitleString
import com.zaneschepke.wireguardautotunnel.desktop.util.toClipEntry
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.AppViewModel
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import io.github.sudarshanmhasrup.localina.api.LocalinaApp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.compose.collectSideEffect

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun App(uiState: AppUiState, viewModel: AppViewModel, toaster: ToasterState) {
    val backStack = rememberNavBackStack(listOf<NavKey>(Route.Tunnels))
    val currentRoute by remember { derivedStateOf { backStack.lastOrNull() as? Route } }
    var previousRoute by remember { mutableStateOf<Route?>(null) }
    val currentTab by remember { derivedStateOf { Tab.fromRoute(currentRoute ?: Route.Tunnels) } }
    val navController =
        rememberNavController(
            backStack,
            onExitApp = {},
            onChange = { previousKey -> previousRoute = previousKey as? Route },
        )

    val railState = rememberWideNavigationRailState(WideNavigationRailValue.Collapsed)
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val appUpdater = koinInject<AppUpdater>()
    val updateState by appUpdater.state.collectAsState()

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is AppSideEffect.Toast -> toaster.showToast(sideEffect)
            is AppSideEffect.Navigate -> navController.push(sideEffect.route)
            is AppSideEffect.ActionableToast ->
                toaster.showToast(sideEffect) {
                    scope.launch { clipboard.setClipEntry(it.toClipEntry()) }
                }
            is AppSideEffect.NavigableToast ->
                toaster.show(
                    Toast(
                        message = sideEffect.message,
                        id = sideEffect.id,
                        action = NavigateAction(sideEffect.actionLabel, sideEffect.onAction),
                        type = sideEffect.type,
                        duration = sideEffect.duration,
                    ),
                )
            is AppSideEffect.TextActionToast ->
                toaster.show(
                    Toast(
                        message = sideEffect.message,
                        id = sideEffect.id,
                        action =
                            TextToastAction(sideEffect.actionLabel) { toast ->
                                sideEffect.onAction()
                                toaster.dismiss(toast.id)
                            },
                        type = sideEffect.type,
                        duration = sideEffect.duration,
                    ),
                )
            is AppSideEffect.DismissToast -> toaster.dismiss(sideEffect.id)
        }
    }

    val headerDescription =
        if (railState.targetValue == WideNavigationRailValue.Expanded) {
            stringResource(Res.string.collapse_rail)
        } else {
            stringResource(Res.string.expand_rail)
        }

    if (!uiState.isLoaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LocalinaApp {
        CompositionLocalProvider(
            LocalNavController provides navController,
            LocalToaster provides toaster,
        ) {
            Column(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            ) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    WideNavigationRail(
                        modifier = Modifier.padding(start = 8.dp),
                        state = railState,
                        header = {
                            Column(
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.padding(bottom = 16.dp),
                            ) {
                                CustomTooltip(text = headerDescription) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                if (
                                                    railState.targetValue ==
                                                        WideNavigationRailValue.Expanded
                                                )
                                                    railState.collapse()
                                                else railState.expand()
                                            }
                                        },
                                        modifier =
                                            Modifier.padding(start = 24.dp).semantics {
                                                stateDescription =
                                                    if (
                                                        railState.currentValue ==
                                                            WideNavigationRailValue.Expanded
                                                    )
                                                        "Expanded"
                                                    else "Collapsed"
                                            },
                                    ) {
                                        if (
                                            railState.targetValue ==
                                                WideNavigationRailValue.Expanded
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.MenuOpen,
                                                headerDescription,
                                            )
                                        } else {
                                            Icon(Icons.Filled.Menu, headerDescription)
                                        }
                                    }
                                }
                            }
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Tab.entries.forEach { tab ->
                                WideNavigationRailItem(
                                    railExpanded =
                                        railState.targetValue == WideNavigationRailValue.Expanded,
                                    selected = currentTab == tab,
                                    onClick = { navController.popUpTo(tab.startRoute) },
                                    icon = {
                                        if (
                                            tab == Tab.SUPPORT &&
                                                updateState !is UpdateState.Idle &&
                                                updateState !is UpdateState.Checking
                                        ) {
                                            BadgedBox(badge = { Badge() }) {
                                                Icon(tab.activeIcon, null)
                                            }
                                        } else {
                                            Icon(tab.activeIcon, null)
                                        }
                                    },
                                    label = {
                                        Text(
                                            stringResource(tab.titleRes),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(88.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                    Scaffold(
                        containerColor = Color.Transparent,
                        // Mouse back button, only when there is a screen to go back to
                        modifier =
                            Modifier.pointerInput(navController) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        if (event.isBackButtonPress && navController.canPop) {
                                            navController.pop()
                                        }
                                    }
                                }
                            },
                    ) {
                        NavDisplay(
                            backStack = backStack,
                            onBack = { navController.pop() },
                            transitionSpec = {
                                val initialIndex = previousRoute?.let(Tab::fromRoute)?.index ?: 0
                                val targetIndex = currentRoute?.let(Tab::fromRoute)?.index ?: 0

                                if (initialIndex != targetIndex) {
                                    val isMovingDown = targetIndex > initialIndex
                                    (fadeIn(tween(200)) +
                                        slideInVertically(tween(200)) {
                                            if (isMovingDown) 30 else -30
                                        }) togetherWith (fadeOut(tween(150)))
                                } else {
                                    (fadeIn(tween(200)) +
                                        scaleIn(
                                            initialScale = 0.95f,
                                            animationSpec = tween(200),
                                        )) togetherWith fadeOut(tween(150))
                                }
                            },
                            popTransitionSpec = {
                                (fadeIn(tween(200)) +
                                    scaleIn(
                                        initialScale = 1.05f,
                                        animationSpec = tween(200),
                                    )) togetherWith
                                    (fadeOut(tween(150)) +
                                        scaleOut(
                                            targetScale = 0.95f,
                                            animationSpec = tween(150),
                                        ))
                            },
                            predictivePopTransitionSpec = {
                                (fadeIn(tween(200)) +
                                    scaleIn(
                                        initialScale = 1.05f,
                                        animationSpec = tween(200),
                                    )) togetherWith
                                    (fadeOut(tween(150)) +
                                        scaleOut(
                                            targetScale = 0.95f,
                                            animationSpec = tween(150),
                                        ))
                            },
                            entryDecorators =
                                listOf(
                                    rememberSaveableStateHolderNavEntryDecorator(),
                                    rememberViewModelStoreNavEntryDecorator(),
                                ),
                            entryProvider =
                                entryProvider {
                                    currentTab.startRoute
                                    entry<Route.Tunnels> { TunnelsScreen() }
                                    entry<Route.Tunnel> {
                                        val viewModel: TunnelViewModel =
                                            koinViewModel(parameters = { parametersOf(it.id) })
                                        TunnelSettingsScreen(viewModel)
                                    }
                                    entry<Route.Config> {
                                        val viewModel: TunnelViewModel =
                                            koinViewModel(parameters = { parametersOf(it.id) })
                                        ConfigScreen(viewModel, live = false)
                                    }
                                    entry<Route.LiveConfig> {
                                        val viewModel: TunnelViewModel =
                                            koinViewModel(parameters = { parametersOf(it.id) })
                                        ConfigScreen(viewModel, live = true)
                                    }
                                    entry<Route.Failover> {
                                        val viewModel: TunnelViewModel =
                                            koinViewModel(parameters = { parametersOf(it.id) })
                                        FailoverScreen(viewModel)
                                    }
                                    entry<Route.TunnelPicker> { (val kind, val id) ->
                                        TunnelPickerScreen(kind, id)
                                    }
                                    entry<Route.WifiRules> { WifiRulesScreen(it.id) }
                                    entry<Route.Settings> { SettingsScreen() }
                                    entry<Route.Logs> { LogsScreen() }
                                    entry<Route.Dns> { DnsSettingsScreen() }
                                    entry<Route.Advanced> { AdvancedScreen() }
                                    entry<Route.GlobalAmnezia> { GlobalAmneziaScreen() }
                                    entry<Route.ProxySettings> { ProxySettingsScreen() }
                                    entry<Route.Startup> { StartupScreen() }
                                    entry<Route.MonitoringAndRecovery> { MonitoringScreen() }
                                    entry<Route.AutoTunnel> { AutoTunnelScreen() }
                                    entry<Route.WifiPreferences> { WifiSettingsScreen() }
                                    entry<Route.Support> { SupportScreen() }
                                    entry<Route.License> { LicenseScreen() }
                                    entry<Route.Donate> { DonateScreen(viewModel) }
                                    entry<Route.Addresses> { AddressesScreen() }
                                    entry<Route.Appearance> { AppearanceScreen() }
                                    entry<Route.Display> { DisplayScreen(viewModel) }
                                    entry<Route.TunnelDetails> { TunnelDetailsScreen() }
                                    entry<Route.Language> { LanguageScreen(viewModel) }
                                },
                        )
                    }
                }
                StatusFooter(uiState = uiState)
            }
        }
    }
}

@Composable
private fun StatusFooter(uiState: AppUiState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tunnelModeText = uiState.tunnelMode.asTitleString()
        CustomTooltip(text = tunnelModeText) {
            Icon(
                if (uiState.tunnelMode == TunnelMode.VPN) Icons.Outlined.VpnKey
                else Icons.Outlined.Router,
                contentDescription = tunnelModeText,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp),
            )
        }
        if (uiState.killSwitchOn) {
            val killSwitchOnText = stringResource(Res.string.kill_switch_on)
            CustomTooltip(text = killSwitchOnText) {
                Icon(
                    Icons.Filled.Lock,
                    killSwitchOnText,
                    tint = ErrorRed,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (uiState.autoTunnelEnabled) {
            val autoTunnelActiveText = stringResource(Res.string.auto_tunnel_active)
            CustomTooltip(text = autoTunnelActiveText) {
                Icon(
                    Icons.Filled.Bolt,
                    autoTunnelActiveText,
                    tint = HealthyGreen,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        CustomTooltip(
            text =
                stringResource(
                    when (uiState.daemonStatus) {
                        DaemonConnectionStatus.CONNECTED -> Res.string.daemon_connected
                        DaemonConnectionStatus.SYNCING -> Res.string.syncing_with_daemon
                        DaemonConnectionStatus.DISCONNECTED -> Res.string.connecting_to_daemon
                    },
                ),
        ) {
            StatusLed(
                color =
                    when (uiState.daemonStatus) {
                        DaemonConnectionStatus.CONNECTED -> HealthyGreen
                        DaemonConnectionStatus.SYNCING -> WarningAmber
                        DaemonConnectionStatus.DISCONNECTED -> ErrorRed
                    },
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
private val PointerEvent.isBackButtonPress: Boolean
    get() = type == PointerEventType.Press && button == PointerButton.Back
