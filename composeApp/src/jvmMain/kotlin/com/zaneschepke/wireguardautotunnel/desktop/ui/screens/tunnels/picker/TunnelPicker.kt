package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.picker

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelGroup
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.clear
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.no_tunnels_match
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.search
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.selected
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.button.SurfaceRow
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.label.GroupLabel
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.ScrollbarThickness
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.scroll.appScrollbarStyle
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.text.DescriptionText
import com.zaneschepke.wireguardautotunnel.desktop.ui.common.textbox.ConfigurationTextBox
import org.jetbrains.compose.resources.stringResource

data class PickerTopRow(
    val title: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
    val description: String? = null,
)

private sealed interface PickerItem {
    val key: String

    data class Header(val group: TunnelGroup) : PickerItem {
        override val key = "group-${group.id}"
    }

    data class Tunnel(val tunnel: TunnelConfig, val indented: Boolean) : PickerItem {
        override val key = "tunnel-${tunnel.id}"
    }
}

@Composable
fun TunnelPicker(
    tunnels: List<TunnelConfig>,
    groups: List<TunnelGroup>,
    onPick: (TunnelConfig) -> Unit,
    modifier: Modifier = Modifier,
    isSelected: (TunnelConfig) -> Boolean = { false },
    enabled: (TunnelConfig) -> Boolean = { true },
    icon: ImageVector = Icons.Outlined.Dns,
    topRow: PickerTopRow? = null,
    header: (@Composable () -> Unit)? = null,
    description: @Composable (TunnelConfig) -> String? = { null },
    trailing: (@Composable (TunnelConfig) -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()

    val items: List<PickerItem> =
        remember(tunnels, groups, query) {
            if (searching) {
                tunnels
                    .filter { it.name.contains(query.trim(), ignoreCase = true) }
                    .map { PickerItem.Tunnel(it, indented = false) }
            } else {
                val groupsById = groups.associateBy { it.id }
                buildList {
                    var currentGroup: Long? = null
                    tunnels.forEach { tunnel ->
                        val group = tunnel.groupId?.let(groupsById::get)
                        if (group != null && group.id != currentGroup) add(PickerItem.Header(group))
                        currentGroup = group?.id
                        add(PickerItem.Tunnel(tunnel, indented = group != null))
                    }
                }
            }
        }

    Column(modifier = modifier.fillMaxSize()) {
        ConfigurationTextBox(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
            value = query,
            onValueChange = { query = it },
            label = stringResource(Res.string.search),
            hint = stringResource(Res.string.search),
            trailing = {
                if (searching) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, stringResource(Res.string.clear))
                    }
                } else {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                }
            },
        )
        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().padding(end = ScrollbarThickness),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (header != null) item(key = "header") { header() }
                if (topRow != null && !searching) {
                    item(key = "top") {
                        SurfaceRow(
                            leading = { Icon(topRow.icon, contentDescription = null) },
                            title = topRow.title,
                            description = topRow.description?.let { { DescriptionText(it) } },
                            selected = topRow.selected,
                            trailing = if (topRow.selected) { _ -> SelectedIcon() } else null,
                            onClick = topRow.onClick,
                        )
                    }
                }
                if (searching && items.isEmpty()) {
                    item(key = "empty") {
                        DescriptionText(
                            stringResource(Res.string.no_tunnels_match),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                items(items, key = { it.key }) { item ->
                    when (item) {
                        is PickerItem.Header ->
                            GroupLabel(
                                item.group.name,
                                Modifier.padding(horizontal = 16.dp).padding(top = 8.dp),
                            )
                        is PickerItem.Tunnel -> {
                            val tunnel = item.tunnel
                            val selected = isSelected(tunnel)
                            val text = description(tunnel)
                            SurfaceRow(
                                modifier =
                                    if (item.indented) Modifier.padding(start = 16.dp)
                                    else Modifier,
                                leading = { Icon(icon, contentDescription = null) },
                                title = tunnel.name,
                                description = text?.let { { DescriptionText(it) } },
                                enabled = enabled(tunnel),
                                selected = selected,
                                trailing =
                                    when {
                                        trailing != null -> { _ ->
                                            trailing(tunnel)
                                        }
                                        selected -> { _ ->
                                            SelectedIcon()
                                        }
                                        else -> null
                                    },
                                onClick = { onPick(tunnel) },
                            )
                        }
                    }
                }
            }
            VerticalScrollbar(
                adapter = rememberScrollbarAdapter(listState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                style = appScrollbarStyle(),
            )
        }
    }
}

@Composable
private fun SelectedIcon() {
    Icon(
        Icons.Outlined.Check,
        contentDescription = stringResource(Res.string.selected),
        tint = MaterialTheme.colorScheme.primary,
    )
}
