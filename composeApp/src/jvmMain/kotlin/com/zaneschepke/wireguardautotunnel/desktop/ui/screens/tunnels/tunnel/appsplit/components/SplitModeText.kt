package com.zaneschepke.wireguardautotunnel.desktop.ui.screens.tunnels.tunnel.appsplit.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.VpnLock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.Res
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_all_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_all_label
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_exclude_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_exclude_label
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_include_desc
import com.zaneschepke.wireguardautotunnel.composeapp.generated.resources.split_tunnel_include_label
import org.jetbrains.compose.resources.StringResource

fun AppSplitRules.Mode.icon(): ImageVector =
    when (this) {
        AppSplitRules.Mode.OFF -> Icons.Outlined.VpnLock
        AppSplitRules.Mode.INCLUDE -> Icons.AutoMirrored.Outlined.CallSplit
        AppSplitRules.Mode.EXCLUDE -> Icons.AutoMirrored.Outlined.AltRoute
    }

fun AppSplitRules.Mode.label(): StringResource =
    when (this) {
        AppSplitRules.Mode.OFF -> Res.string.split_tunnel_all_label
        AppSplitRules.Mode.INCLUDE -> Res.string.split_tunnel_include_label
        AppSplitRules.Mode.EXCLUDE -> Res.string.split_tunnel_exclude_label
    }

fun AppSplitRules.Mode.description(): StringResource =
    when (this) {
        AppSplitRules.Mode.OFF -> Res.string.split_tunnel_all_desc
        AppSplitRules.Mode.INCLUDE -> Res.string.split_tunnel_include_desc
        AppSplitRules.Mode.EXCLUDE -> Res.string.split_tunnel_exclude_desc
    }
