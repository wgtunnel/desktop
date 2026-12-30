package com.zaneschepke.wireguardautotunnel.client.domain.repository

import com.zaneschepke.wireguardautotunnel.client.domain.enums.TunnelMode
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import com.zaneschepke.wireguardautotunnel.client.domain.model.GeneralSettings
import kotlinx.coroutines.flow.Flow

interface GeneralSettingRepository {
    val flow: Flow<GeneralSettings>

    suspend fun get(): GeneralSettings

    suspend fun updateRestoreTunnelOnBoot(enabled: Boolean)

    suspend fun updateLaunchAtLogin(enabled: Boolean)

    suspend fun updateTunnelMode(mode: TunnelMode)

    suspend fun updateGlobalAmneziaEnabled(enabled: Boolean)

    suspend fun updateGlobalSplitTunnelEnabled(enabled: Boolean)

    suspend fun updateBlockedApps(apps: List<AppIdentity>)

    suspend fun updateLastNotifiedUpdateVersion(version: String?)

    suspend fun updatePacketTtl(ttl: Int?)
}
