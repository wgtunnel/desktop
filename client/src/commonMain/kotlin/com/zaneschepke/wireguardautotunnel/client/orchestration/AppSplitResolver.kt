package com.zaneschepke.wireguardautotunnel.client.orchestration

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppMatchDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto

object AppSplitResolver {

    fun resolve(
        tunnel: TunnelConfig,
        global: TunnelConfig?,
        general: GeneralSettings,
    ): AppSplitDto? {
        if (general.selectableTunnelMode != TunnelMode.VPN) return null
        val rules =
            if (general.isGlobalSplitTunnelEnabled) global?.appSplit ?: AppSplitRules.Off
            else tunnel.appSplit
        return rules.toDto(block = general.blockedApps)
    }

    fun AppSplitRules.toDto(block: List<AppIdentity> = emptyList()): AppSplitDto? {
        val dtoMode =
            when (mode) {
                AppSplitRules.Mode.INCLUDE -> AppSplitDto.Mode.INCLUDE
                AppSplitRules.Mode.EXCLUDE -> AppSplitDto.Mode.EXCLUDE
                AppSplitRules.Mode.OFF -> null
            }?.takeIf { isActive }
        if (dtoMode == null && block.isEmpty()) return null
        return AppSplitDto(
            mode = dtoMode,
            apps =
                if (dtoMode == null) emptyList()
                else apps.map { (val kind, val value) -> AppMatchDto(kind, value) },
            block = block.distinct().map { (val kind, val value) -> AppMatchDto(kind, value) },
        )
    }
}
