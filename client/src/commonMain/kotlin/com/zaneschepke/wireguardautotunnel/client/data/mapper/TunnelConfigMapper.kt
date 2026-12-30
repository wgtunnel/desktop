package com.zaneschepke.wireguardautotunnel.client.data.mapper

import com.wgtunnel.backend.autotunnel.FailoverTiming
import com.wgtunnel.backend.autotunnel.UnreachableAction
import com.zaneschepke.wireguardautotunnel.client.data.entity.TunnelConfig as Entity
import com.zaneschepke.wireguardautotunnel.client.data.model.EncryptedField
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppSplitRules
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig as Domain

fun Entity.toDomain(): Domain =
    Domain(
        id = id,
        name = name,
        quickConfig = quickConfig.value,
        isPrimaryTunnel = isPrimaryTunnel,
        position = position,
        preferIpv6 = preferIpv6,
        ipv6RestoreEnabled = ipv6RestoreEnabled,
        isDdnsTunnel = isDdnsTunnel,
        tunnelNetworks = tunnelNetworks,
        isEthernetTunnel = isEthernetTunnel,
        tunnelBssids = tunnelBssids,
        groupId = groupId,
        entryTunnelId = entryTunnelId,
        onUnreachable =
            UnreachableAction.entries.getOrElse(onUnreachable) { UnreachableAction.KeepRetrying },
        failoverTiming =
            FailoverTiming.entries.getOrElse(failoverTiming) { FailoverTiming.AfterRecovery },
        fallbackTunnelIds = fallbackTunnelIds.split(',').mapNotNull { it.trim().toLongOrNull() },
        fallbackGroupId = fallbackGroupId,
        appSplit = appSplitFromColumns(appSplitMode, appSplitApps),
    )

fun Domain.toEntity(): Entity =
    Entity(
        id = id,
        name = name,
        quickConfig = EncryptedField(quickConfig),
        isPrimaryTunnel = isPrimaryTunnel,
        position = position,
        preferIpv6 = preferIpv6,
        ipv6RestoreEnabled = ipv6RestoreEnabled,
        isDdnsTunnel = isDdnsTunnel,
        tunnelNetworks = tunnelNetworks,
        isEthernetTunnel = isEthernetTunnel,
        tunnelBssids = tunnelBssids,
        groupId = groupId,
        entryTunnelId = entryTunnelId,
        onUnreachable = onUnreachable.ordinal,
        failoverTiming = failoverTiming.ordinal,
        fallbackTunnelIds = fallbackTunnelIds.joinToString(","),
        fallbackGroupId = fallbackGroupId,
        appSplitMode = appSplit.mode.ordinal,
        appSplitApps = appSplit.apps,
    )

private fun appSplitFromColumns(mode: Int, apps: List<AppIdentity>): AppSplitRules =
    AppSplitRules(
        mode = AppSplitRules.Mode.entries.getOrElse(mode) { AppSplitRules.Mode.OFF },
        apps = apps,
    )
