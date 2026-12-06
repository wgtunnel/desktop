package com.zaneschepke.wireguardautotunnel.client.data.mapper

import com.zaneschepke.wireguardautotunnel.client.data.entity.DisplaySettings as DisplayEntity
import com.zaneschepke.wireguardautotunnel.client.data.entity.GeneralSettings as GeneralEntity
import com.zaneschepke.wireguardautotunnel.client.data.model.AccentStyle
import com.zaneschepke.wireguardautotunnel.client.data.model.Theme
import com.zaneschepke.wireguardautotunnel.client.data.model.TrayIconAppearance
import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.DisplaySettings
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings

fun GeneralEntity.toDomain(): GeneralSettings =
    GeneralSettings(
        id = id,
        tunnelMode = TunnelMode.fromValue(tunnelMode),
        restoreTunnelOnBoot = restoreTunnelOnBoot,
        launchAtLogin = launchAtLogin,
        isGlobalAmneziaEnabled = isGlobalAmneziaEnabled,
        packetTtl = packetTtl,
        lastNotifiedUpdateVersion = lastNotifiedUpdateVersion,
    )

fun DisplayEntity.toDomain(): DisplaySettings =
    DisplaySettings(
        id = id,
        theme = runCatching { Theme.valueOf(theme.uppercase()) }.getOrDefault(Theme.DEFAULT),
        locale = locale,
        useSystemColors = useSystemColors,
        customSeedColor = customSeedColor,
        accentStyle =
            runCatching { AccentStyle.valueOf(accentStyle.uppercase()) }
                .getOrDefault(AccentStyle.TONAL_SPOT),
        trayIconAppearance =
            runCatching { TrayIconAppearance.valueOf(trayIconAppearance.uppercase()) }
                .getOrDefault(TrayIconAppearance.AUTOMATIC),
        showStatus = showStatus,
        showUptime = showUptime,
        showPeerDetails = showPeerDetails,
        showEndpoint = showEndpoint,
        showProxy = showProxy,
        showRestoreCount = showRestoreCount,
        alreadyDonated = alreadyDonated,
    )
