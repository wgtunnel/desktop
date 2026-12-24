package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.failover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.wgtunnel.backend.autotunnel.FailoverTiming
import com.wgtunnel.backend.autotunnel.UnreachableAction
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.*
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.LocalNavController
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.OptionPickerMenu
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.menu.PickerOption
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scaffold.NestedSettingsScaffold
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollableColumn
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.navigation.Route
import com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker.TunnelPickerKind
import com.zaneschepke.wireguardautotunnel.desktop.ui.state.TunnelUiState
import com.zaneschepke.wireguardautotunnel.desktop.viewmodel.TunnelViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

private enum class FallbackMenu {
    Behavior,
    Timing,
    Target,
}

@Composable
fun FailoverScreen(viewModel: TunnelViewModel) {
    val uiState by viewModel.collectAsState()
    val navController = LocalNavController.current
    var menu by remember { mutableStateOf<FallbackMenu?>(null) }

    NestedSettingsScaffold(title = stringResource(Res.string.tunnel_fallback)) { padding ->
        if (!uiState.isLoaded) return@NestedSettingsScaffold
        val tunnel = uiState.currentConfig
        val action = tunnel.onUnreachable
        val others = uiState.userTunnels.filter { it.id != tunnel.id }
        val group = uiState.groups.firstOrNull { it.id == tunnel.fallbackGroupId }
        val close = { menu = null }

        ScrollableColumn(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top),
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            MenuRow(
                icon = action.icon(),
                title = stringResource(Res.string.fallback_behavior),
                value = action.label(),
                inactiveReason = uiState.fallbackInactiveReason()?.let { stringResource(it) },
                onClick = { menu = FallbackMenu.Behavior },
            ) {
                OptionPickerMenu(
                    expanded = menu == FallbackMenu.Behavior,
                    onDismiss = close,
                    title = stringResource(Res.string.fallback_behavior),
                    description = stringResource(Res.string.fallback_behavior_desc),
                    options =
                        UnreachableAction.entries.map {
                            PickerOption(
                                leadingIcon = it.icon(),
                                label = it.label(),
                                description = it.description(),
                                selected = it == action,
                                enabled =
                                    it != UnreachableAction.Stop || !uiState.killSwitchEnabled,
                                inactiveReason =
                                    uiState.fallbackInactiveReason(it)?.let { reason ->
                                        stringResource(reason)
                                    },
                                onClick = {
                                    close()
                                    viewModel.onUnreachableAction(it)
                                },
                            )
                        },
                )
            }
            if (action != UnreachableAction.KeepRetrying) {
                MenuRow(
                    icon = Icons.Outlined.Timer,
                    title = stringResource(Res.string.fallback_when),
                    value = tunnel.failoverTiming.label(),
                    onClick = { menu = FallbackMenu.Timing },
                ) {
                    OptionPickerMenu(
                        expanded = menu == FallbackMenu.Timing,
                        onDismiss = close,
                        title = stringResource(Res.string.fallback_when),
                        description = stringResource(Res.string.fallback_when_desc),
                        options =
                            FailoverTiming.entries.map {
                                PickerOption(
                                    leadingIcon = it.icon(),
                                    label = it.label(),
                                    description = it.description(),
                                    selected = it == tunnel.failoverTiming,
                                    onClick = {
                                        close()
                                        viewModel.onFailoverTiming(it)
                                    },
                                )
                            },
                    )
                }
            }
            if (action == UnreachableAction.FallBack) {
                if (others.isEmpty()) {
                    SurfaceRow(title = stringResource(Res.string.fallback_add_another))
                    return@ScrollableColumn
                }
                MenuRow(
                    icon = Icons.Outlined.SwapHoriz,
                    title = stringResource(Res.string.fallback_to),
                    value =
                        group?.let { stringResource(Res.string.fallback_group, it.name) }
                            ?: stringResource(Res.string.fallback_chosen_tunnels),
                    onClick = { menu = FallbackMenu.Target },
                ) {
                    OptionPickerMenu(
                        expanded = menu == FallbackMenu.Target,
                        onDismiss = close,
                        title = stringResource(Res.string.fallback_to),
                        description = stringResource(Res.string.fallback_to_desc),
                        options =
                            buildList {
                                add(
                                    PickerOption(
                                        leadingIcon = Icons.Outlined.FormatListNumbered,
                                        label = stringResource(Res.string.fallback_chosen_tunnels),
                                        description =
                                            stringResource(Res.string.fallback_chosen_tunnels_desc),
                                        selected = tunnel.fallbackGroupId == null,
                                        onClick = {
                                            close()
                                            viewModel.onFallbackGroup(null)
                                        },
                                    ),
                                )
                                uiState.groups.forEach { (val id, val name) ->
                                    add(
                                        PickerOption(
                                            leadingIcon = Icons.Outlined.Folder,
                                            label =
                                                stringResource(
                                                    Res.string.fallback_group,
                                                    name,
                                                ),
                                            description =
                                                stringResource(Res.string.fallback_group_desc),
                                            selected = id == tunnel.fallbackGroupId,
                                            onClick = {
                                                close()
                                                viewModel.onFallbackGroup(id)
                                            },
                                        ),
                                    )
                                }
                                if (uiState.groups.isEmpty()) {
                                    add(
                                        PickerOption(
                                            leadingIcon = Icons.Outlined.Folder,
                                            label = stringResource(Res.string.fallback_any_group),
                                            description =
                                                stringResource(Res.string.fallback_group_desc),
                                            enabled = false,
                                            inactiveReason =
                                                stringResource(Res.string.fallback_no_groups),
                                            onClick = {},
                                        ),
                                    )
                                }
                            },
                    )
                }
                if (group == null) {
                    MenuRow(
                        icon = Icons.Outlined.FormatListNumbered,
                        title = stringResource(Res.string.fallback_tunnels),
                        value = chosenSummary(uiState, tunnel),
                        navigates = true,
                        onClick = {
                            navController.push(
                                Route.TunnelPicker(TunnelPickerKind.FALLBACKS, tunnel.id),
                            )
                        },
                    )
                }
            }
        }
    }
}

/** Why this tunnel's fallback setting, or [action] if given, wouldn't apply right now. */
fun TunnelUiState.fallbackInactiveReason(
    action: UnreachableAction = currentConfig.onUnreachable,
): StringResource? =
    when {
        action == UnreachableAction.KeepRetrying ->
            Res.string.not_applied_seamless_recovery_off.takeUnless { isSeamlessRecoveryEnabled }
        !isAutoTunnelEnabled -> Res.string.not_applied_auto_tunnel_off
        !isFallbackEnabled -> Res.string.not_applied_fallback_off
        action == UnreachableAction.Stop && killSwitchEnabled ->
            Res.string.unreachable_stop_kill_switch
        else -> null
    }

@Composable
fun unreachableSummary(uiState: TunnelUiState): String {
    val tunnel = uiState.currentConfig
    return when (tunnel.onUnreachable) {
        UnreachableAction.KeepRetrying -> stringResource(Res.string.unreachable_keep_retrying)
        UnreachableAction.Stop -> stringResource(Res.string.unreachable_stop)
        UnreachableAction.FallBack -> {
            val group = uiState.groups.firstOrNull { it.id == tunnel.fallbackGroupId }
            val target =
                if (group != null) stringResource(Res.string.fallback_group, group.name)
                else tunnel.resolveFallbacks(uiState.userTunnels).joinToString { it.name }
            if (target.isEmpty()) stringResource(Res.string.fallback_summary_none)
            else stringResource(Res.string.fallback_summary, target)
        }
    }
}

@Composable
private fun chosenSummary(uiState: TunnelUiState, tunnel: TunnelConfig): String {
    val names = tunnel.resolveFallbacks(uiState.userTunnels).joinToString { it.name }
    return names.ifEmpty { stringResource(Res.string.fallback_tunnels_none) }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    inactiveReason: String? = null,
    navigates: Boolean = false,
    menu: @Composable () -> Unit = {},
) {
    Box {
        SurfaceRow(
            leading = { Icon(icon, contentDescription = null) },
            title = title,
            description = { DescriptionText(value) },
            inactiveReason = inactiveReason,
            trailing = { modifier ->
                // Both in an IconButton, so the chevron lines up with the dropdown arrows
                IconButton(onClick = onClick, modifier = modifier) {
                    if (navigates) {
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.ExpandMore,
                            contentDescription = stringResource(Res.string.select),
                        )
                    }
                }
            },
            onClick = onClick,
        )
        menu()
    }
}

private fun UnreachableAction.icon(): ImageVector =
    when (this) {
        UnreachableAction.KeepRetrying -> Icons.Outlined.Autorenew
        UnreachableAction.FallBack -> Icons.Outlined.SwapHoriz
        UnreachableAction.Stop -> Icons.Outlined.StopCircle
    }

@Composable
private fun UnreachableAction.label(): String =
    stringResource(
        when (this) {
            UnreachableAction.KeepRetrying -> Res.string.unreachable_keep_retrying
            UnreachableAction.FallBack -> Res.string.unreachable_fall_back
            UnreachableAction.Stop -> Res.string.unreachable_stop
        },
    )

@Composable
private fun UnreachableAction.description(): String =
    stringResource(
        when (this) {
            UnreachableAction.KeepRetrying -> Res.string.unreachable_keep_retrying_desc
            UnreachableAction.FallBack -> Res.string.unreachable_fall_back_desc
            UnreachableAction.Stop -> Res.string.unreachable_stop_desc
        },
    )

private fun FailoverTiming.icon(): ImageVector =
    when (this) {
        FailoverTiming.AfterRecovery -> Icons.Outlined.Healing
        FailoverTiming.RightAway -> Icons.Outlined.Bolt
    }

@Composable
private fun FailoverTiming.label(): String =
    stringResource(
        when (this) {
            FailoverTiming.AfterRecovery -> Res.string.failover_after_recovery
            FailoverTiming.RightAway -> Res.string.failover_right_away
        },
    )

@Composable
private fun FailoverTiming.description(): String =
    stringResource(
        when (this) {
            FailoverTiming.AfterRecovery -> Res.string.failover_after_recovery_desc
            FailoverTiming.RightAway -> Res.string.failover_right_away_desc
        },
    )
